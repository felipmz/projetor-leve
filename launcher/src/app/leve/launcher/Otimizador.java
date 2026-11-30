package app.leve.launcher;

import android.app.ActivityManager;
import android.os.SystemClock;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Fecha os apps que estão em segundo plano: tudo que tem ícone de app e não está na tela,
 * nunca a tela inicial, o teclado ou serviços do sistema (ver SegundoPlano). Primeiro pede
 * ao Android; o que ele protege (app com serviço ativo, app do fabricante) é forçado pelo
 * ADB do próprio aparelho.
 */
final class Otimizador {
    private static final long ESPERA_MS = 800;
    /** Nome de pacote válido: só entra no comando do shell o que passar aqui. */
    private static final Pattern PACOTE = Pattern.compile("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+");

    /** O que a limpeza encontrou, quantos sobraram e como foi o ADB (null se não precisou). */
    static final class Resultado {
        final boolean disponivel;
        final int encontrados;
        final int restantes;
        final AdbLocal.Status adb;

        Resultado(boolean disponivel, int encontrados, int restantes, AdbLocal.Status adb) {
            this.disponivel = disponivel;
            this.encontrados = encontrados;
            this.restantes = restantes;
            this.adb = adb;
        }
    }

    private final ActivityManager am;
    private final SegundoPlano segundoPlano;
    private final AdbLocal adb;

    Otimizador(ActivityManager am, SegundoPlano segundoPlano, AdbLocal adb) {
        this.am = am;
        this.segundoPlano = segundoPlano;
        this.adb = adb;
    }

    /**
     * Bloqueia por alguns segundos (até 1 minuto na primeira vez, enquanto o dono autoriza o
     * ADB no projetor): chamar fora da thread principal.
     */
    Resultado fecharAppsEmSegundoPlano() {
        SegundoPlano.Leitura leitura = segundoPlano.ler();
        if (!leitura.disponivel()) {
            return new Resultado(false, 0, 0, null);
        }
        if (leitura.pacotes.isEmpty()) {
            return new Resultado(true, 0, 0, null);
        }
        for (String pacote : leitura.pacotes) {
            am.killBackgroundProcesses(pacote);
        }
        List<String> restantes = aindaAbertos(leitura.pacotes);
        AdbLocal.Status statusAdb = null;
        if (!restantes.isEmpty()) {
            statusAdb = adb.executar(comandoForcarParada(restantes));
            restantes = aindaAbertos(restantes);
        }
        return new Resultado(true, leitura.pacotes.size(), restantes.size(), statusAdb);
    }

    private static String comandoForcarParada(List<String> pacotes) {
        List<String> comandos = new ArrayList<>();
        for (String pacote : pacotes) {
            if (PACOTE.matcher(pacote).matches()) {
                comandos.add("am force-stop " + pacote);
            }
        }
        return TextUtils.join("; ", comandos);
    }

    /** Dos pacotes, os que continuam em segundo plano depois de uma breve espera. */
    private List<String> aindaAbertos(List<String> pacotes) {
        SystemClock.sleep(ESPERA_MS);
        SegundoPlano.Leitura depois = segundoPlano.ler();
        List<String> abertos = new ArrayList<>();
        if (depois.disponivel()) {
            for (String pacote : pacotes) {
                if (depois.pacotes.contains(pacote)) {
                    abertos.add(pacote);
                }
            }
        }
        return abertos;
    }
}
