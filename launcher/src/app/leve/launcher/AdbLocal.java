package app.leve.launcher;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;

/**
 * Cliente mínimo do protocolo ADB para rodar um comando no shell do próprio aparelho
 * (127.0.0.1). Serve para o que apps comuns não podem fazer, como forçar a parada de um app.
 */
final class AdbLocal {
    enum Status { OK, SEM_ADB, NAO_AUTORIZADO }

    private static final String ENDERECO = "127.0.0.1";
    private static final int PORTA = 5555;
    private static final String NOME_DA_CHAVE = "launcher-leve";

    private static final int CNXN = 0x4e584e43;
    private static final int AUTH = 0x48545541;
    private static final int OPEN = 0x4e45504f;
    private static final int OKAY = 0x59414b4f;
    private static final int CLSE = 0x45534c43;
    private static final int WRTE = 0x45545257;
    private static final int VERSAO = 0x01000001;
    private static final int MAX_DADOS = 256 * 1024;
    private static final int AUTH_ASSINATURA = 2;
    private static final int AUTH_CHAVE_PUBLICA = 3;
    private static final int ID_LOCAL = 1;
    private static final int TAMANHO_CABECALHO = 24;

    private static final int TEMPO_CONEXAO_MS = 2_000;
    private static final int TEMPO_LEITURA_MS = 10_000;
    /** Tempo para o dono confirmar "Permitir depuração?" no projetor na primeira vez. */
    private static final int TEMPO_AUTORIZACAO_MS = 60_000;

    private static final class Mensagem {
        final int comando;
        final int arg0;
        final byte[] dados;

        Mensagem(int comando, int arg0, byte[] dados) {
            this.comando = comando;
            this.arg0 = arg0;
            this.dados = dados;
        }
    }

    private final File pastaDaChave;

    AdbLocal(File pastaDaChave) {
        this.pastaDaChave = pastaDaChave;
    }

    /** Roda o comando e espera ele terminar. Bloqueia: chamar fora da thread principal. */
    Status executar(String comando) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(ENDERECO, PORTA), TEMPO_CONEXAO_MS);
            socket.setSoTimeout(TEMPO_LEITURA_MS);
            DataInputStream entrada = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            OutputStream saida = socket.getOutputStream();
            if (!conectar(socket, entrada, saida)) {
                return Status.NAO_AUTORIZADO;
            }
            rodarNoShell(entrada, saida, comando);
            return Status.OK;
        } catch (ConnectException e) {
            return Status.SEM_ADB;
        } catch (SocketTimeoutException e) {
            return Status.NAO_AUTORIZADO;
        } catch (IOException | GeneralSecurityException e) {
            return Status.SEM_ADB;
        }
    }

    private boolean conectar(Socket socket, DataInputStream entrada, OutputStream saida)
            throws IOException, GeneralSecurityException {
        enviar(saida, CNXN, VERSAO, MAX_DADOS, "host::\0".getBytes(StandardCharsets.US_ASCII));
        Mensagem resposta = ler(entrada);
        if (resposta.comando == CNXN) {
            return true;
        }
        ChaveAdb chave = ChaveAdb.carregarOuCriar(pastaDaChave);
        enviar(saida, AUTH, AUTH_ASSINATURA, 0, chave.assinar(resposta.dados));
        resposta = ler(entrada);
        if (resposta.comando == CNXN) {
            return true;
        }
        // Chave ainda não autorizada: o projetor mostra "Permitir depuração?" e espera o dono.
        enviar(saida, AUTH, AUTH_CHAVE_PUBLICA, 0, chave.publicaNoFormatoAdb(NOME_DA_CHAVE));
        socket.setSoTimeout(TEMPO_AUTORIZACAO_MS);
        resposta = ler(entrada);
        socket.setSoTimeout(TEMPO_LEITURA_MS);
        return resposta.comando == CNXN;
    }

    private static void rodarNoShell(DataInputStream entrada, OutputStream saida, String comando)
            throws IOException {
        enviar(saida, OPEN, ID_LOCAL, 0, ("shell:" + comando + "\0").getBytes(StandardCharsets.UTF_8));
        while (true) {
            Mensagem mensagem = ler(entrada);
            if (mensagem.comando == WRTE) {
                enviar(saida, OKAY, ID_LOCAL, mensagem.arg0, new byte[0]);
            } else if (mensagem.comando == CLSE) {
                enviar(saida, CLSE, ID_LOCAL, mensagem.arg0, new byte[0]);
                return;
            }
        }
    }

    private static void enviar(OutputStream saida, int comando, int arg0, int arg1, byte[] dados)
            throws IOException {
        ByteBuffer mensagem = ByteBuffer.allocate(TAMANHO_CABECALHO + dados.length)
                .order(ByteOrder.LITTLE_ENDIAN);
        mensagem.putInt(comando).putInt(arg0).putInt(arg1).putInt(dados.length)
                .putInt(somaDosBytes(dados)).putInt(~comando).put(dados);
        saida.write(mensagem.array());
        saida.flush();
    }

    private static Mensagem ler(DataInputStream entrada) throws IOException {
        byte[] cabecalho = new byte[TAMANHO_CABECALHO];
        entrada.readFully(cabecalho);
        ByteBuffer campos = ByteBuffer.wrap(cabecalho).order(ByteOrder.LITTLE_ENDIAN);
        int comando = campos.getInt();
        int arg0 = campos.getInt();
        campos.getInt();
        int tamanho = campos.getInt();
        if (tamanho < 0 || tamanho > MAX_DADOS) {
            throw new IOException("Mensagem ADB inválida");
        }
        byte[] dados = new byte[tamanho];
        entrada.readFully(dados);
        return new Mensagem(comando, arg0, dados);
    }

    private static int somaDosBytes(byte[] dados) {
        int soma = 0;
        for (byte b : dados) {
            soma += b & 0xff;
        }
        return soma;
    }
}
