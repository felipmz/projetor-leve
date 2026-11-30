package app.leve.launcher;

import android.util.Base64;

import java.io.File;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;

/**
 * Chave RSA com que a launcher se identifica ao ADB do aparelho. Criada uma vez e guardada na
 * pasta privada da launcher; o dono autoriza essa chave uma vez no projetor.
 */
final class ChaveAdb {
    private static final String ARQUIVO_PRIVADA = "adb_chave_privada";
    private static final String ARQUIVO_PUBLICA = "adb_chave_publica";
    private static final int BITS = 2048;
    private static final int PALAVRAS = BITS / 32;
    /** Cabeçalho DigestInfo do SHA-1: o ADB confere a assinatura do token como se fosse um hash SHA-1. */
    private static final byte[] PREFIXO_SHA1 = {0x30, 0x21, 0x30, 0x09, 0x06, 0x05, 0x2b, 0x0e, 0x03,
            0x02, 0x1a, 0x05, 0x00, 0x04, 0x14};

    private final PrivateKey privada;
    private final RSAPublicKey publica;

    private ChaveAdb(PrivateKey privada, RSAPublicKey publica) {
        this.privada = privada;
        this.publica = publica;
    }

    static ChaveAdb carregarOuCriar(File pasta) throws IOException, GeneralSecurityException {
        File arquivoPrivada = new File(pasta, ARQUIVO_PRIVADA);
        File arquivoPublica = new File(pasta, ARQUIVO_PUBLICA);
        KeyFactory fabrica = KeyFactory.getInstance("RSA");
        if (arquivoPrivada.exists() && arquivoPublica.exists()) {
            return new ChaveAdb(
                    fabrica.generatePrivate(new PKCS8EncodedKeySpec(Files.readAllBytes(arquivoPrivada.toPath()))),
                    (RSAPublicKey) fabrica.generatePublic(
                            new X509EncodedKeySpec(Files.readAllBytes(arquivoPublica.toPath()))));
        }
        KeyPairGenerator gerador = KeyPairGenerator.getInstance("RSA");
        gerador.initialize(BITS);
        KeyPair par = gerador.generateKeyPair();
        Files.write(arquivoPrivada.toPath(), par.getPrivate().getEncoded());
        Files.write(arquivoPublica.toPath(), par.getPublic().getEncoded());
        return new ChaveAdb(par.getPrivate(), (RSAPublicKey) par.getPublic());
    }

    /** Assina o token que o ADB manda no início da conexão. */
    byte[] assinar(byte[] token) throws GeneralSecurityException {
        Signature assinatura = Signature.getInstance("NONEwithRSA");
        assinatura.initSign(privada);
        assinatura.update(PREFIXO_SHA1);
        assinatura.update(token);
        return assinatura.sign();
    }

    /** Chave pública no formato que o ADB do Android espera (o mesmo do adbkey.pub do PC). */
    byte[] publicaNoFormatoAdb(String nome) {
        BigInteger modulo = publica.getModulus();
        BigInteger base32 = BigInteger.ONE.shiftLeft(32);
        BigInteger n0inv = modulo.mod(base32).modInverse(base32).negate().mod(base32);
        BigInteger rr = BigInteger.ONE.shiftLeft(BITS * 2).mod(modulo);
        ByteBuffer dados = ByteBuffer.allocate(4 + 4 + PALAVRAS * 4 * 2 + 4).order(ByteOrder.LITTLE_ENDIAN);
        dados.putInt(PALAVRAS);
        dados.putInt(n0inv.intValue());
        colocarPalavras(dados, modulo);
        colocarPalavras(dados, rr);
        dados.putInt(publica.getPublicExponent().intValue());
        String texto = Base64.encodeToString(dados.array(), Base64.NO_WRAP) + " " + nome + "\0";
        return texto.getBytes(StandardCharsets.US_ASCII);
    }

    private static void colocarPalavras(ByteBuffer destino, BigInteger valor) {
        for (int i = 0; i < PALAVRAS; i++) {
            destino.putInt(valor.shiftRight(32 * i).intValue());
        }
    }
}
