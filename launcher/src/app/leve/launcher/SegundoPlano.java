package app.leve.launcher;

import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Apps abertos que não estão na tela, lidos da lista de processos do Android
 * ({@code dumpsys activity lru}): os com tela em segundo plano ("Activities") e os que rodam
 * só um serviço, sem tela ("Other", ex.: QuickShare religado sozinho). Precisa da permissão
 * DUMP, liberada por scripts/instalar.sh. Só entram apps que o usuário abre (com ícone),
 * nunca processos permanentes do sistema, telas iniciais ou o teclado.
 */
final class SegundoPlano {
    private static final String[] COMANDO = {"dumpsys", "activity", "lru"};
    private static final String INICIO_SECAO = "Activities:";
    /** Processo permanente do sistema: nunca entra. */
    private static final String PERMANENTE = "PER";
    /**
     * Na tela: estado de processo TOP (app aberto) ou prioridade "vis" (ainda visível atrás
     * de outra janela). "fg" sozinho não conta: app com serviço fixo (ex.: espelhamento)
     * aparece como "fg" mesmo sem estar na tela.
     */
    private static final String ESTADO_TOP = "TOP";
    private static final String PRIORIDADE_VISIVEL = "vis";

    /** Pacotes em segundo plano; null quando a lista não pôde ser lida. */
    static final class Leitura {
        final List<String> pacotes;

        Leitura(List<String> pacotes) {
            this.pacotes = pacotes;
        }

        boolean disponivel() {
            return pacotes != null;
        }
    }

    private final PackageManager pm;
    private final String proprioPacote;

    SegundoPlano(PackageManager pm, String proprioPacote) {
        this.pm = pm;
        this.proprioPacote = proprioPacote;
    }

    /** Executa um comando externo: chamar fora da thread principal. */
    Leitura ler() {
        List<String> linhas = executar();
        if (linhas == null) {
            return new Leitura(null);
        }
        Set<String> telasIniciais = telasIniciais();
        Set<String> pacotes = new LinkedHashSet<>();
        boolean naSecao = false;
        for (String linha : linhas) {
            String texto = linha.trim();
            if (texto.equals(INICIO_SECAO)) {
                naSecao = true;
            } else if (naSecao) {
                String pacote = pacoteEmSegundoPlano(texto);
                if (pacote != null && !telasIniciais.contains(pacote) && abrivel(pacote)) {
                    pacotes.add(pacote);
                }
            }
        }
        return new Leitura(new ArrayList<>(pacotes));
    }

    String nome(String pacote) {
        try {
            ApplicationInfo info = pm.getApplicationInfo(pacote, 0);
            return pm.getApplicationLabel(info).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return pacote;
        }
    }

    /**
     * Linha no formato "#15: cch CRE ---- 9140:com.exemplo/1000 act:recents" (ou "fg +50 FGS ...");
     * na lista "Other" o número vem com espaço: "# 6: prcp FGS ---N 3262:com.exemplo/1000".
     */
    private String pacoteEmSegundoPlano(String linha) {
        String[] partes = linha.replaceFirst("^#\\s+", "#").split("\\s+");
        if (partes.length < 5 || !partes[0].startsWith("#") || naTela(partes)
                || Arrays.asList(partes).contains(PERMANENTE)) {
            return null;
        }
        for (String parte : partes) {
            int doisPontos = parte.indexOf(':');
            int barra = parte.indexOf('/');
            if (doisPontos > 0 && barra > doisPontos && Character.isDigit(parte.charAt(0))) {
                String processo = parte.substring(doisPontos + 1, barra);
                int subprocesso = processo.indexOf(':');
                String pacote = subprocesso > 0 ? processo.substring(0, subprocesso) : processo;
                return pacote.equals(proprioPacote) ? null : pacote;
            }
        }
        return null;
    }

    private static boolean naTela(String[] partes) {
        return partes[1].equals(PRIORIDADE_VISIVEL) || Arrays.asList(partes).contains(ESTADO_TOP);
    }

    private boolean abrivel(String pacote) {
        return pm.getLaunchIntentForPackage(pacote) != null
                || pm.getLeanbackLaunchIntentForPackage(pacote) != null;
    }

    private Set<String> telasIniciais() {
        Set<String> pacotes = new HashSet<>();
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        for (ResolveInfo ri : pm.queryIntentActivities(home, 0)) {
            pacotes.add(ri.activityInfo.packageName);
        }
        return pacotes;
    }

    /** Devolve null se o comando falhar ou o Android negar o acesso. */
    private static List<String> executar() {
        Process processo = null;
        try {
            processo = new ProcessBuilder(COMANDO).redirectErrorStream(true).start();
            List<String> linhas = new ArrayList<>();
            try (BufferedReader leitor = new BufferedReader(
                    new InputStreamReader(processo.getInputStream()))) {
                String linha;
                while ((linha = leitor.readLine()) != null) {
                    if (linha.contains("Permission Denial")) {
                        return null;
                    }
                    linhas.add(linha);
                }
            }
            return processo.waitFor() == 0 ? linhas : null;
        } catch (IOException e) {
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } finally {
            if (processo != null) {
                processo.destroy();
            }
        }
    }
}
