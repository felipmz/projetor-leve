package app.leve.launcher;

import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

/**
 * Qual app abre ao ligar o projetor e no botão Home: a Leve ou a tela original de fábrica.
 * Um app comum não pode trocar isso sozinho; a troca é feita pelo ADB do próprio aparelho
 * ({@code cmd package set-home-activity}). Antes de assumir, a Leve anota qual era a
 * original, para voltar exatamente para ela.
 */
final class TelaInicial {
    /** Inclui a tela original mesmo desativada (o dono pode tê-la desativado para economizar). */
    private static final int INCLUIR_DESATIVADAS = PackageManager.MATCH_DISABLED_COMPONENTS;
    /** Tela inicial de emergência do Android, nunca escolhida como "original". */
    private static final String RESERVA = "Fallback";

    private final PackageManager pm;
    private final String proprioPacote;
    private final Preferencias preferencias;
    private final AdbLocal adb;

    TelaInicial(PackageManager pm, String proprioPacote, Preferencias preferencias, AdbLocal adb) {
        this.pm = pm;
        this.proprioPacote = proprioPacote;
        this.preferencias = preferencias;
        this.adb = adb;
    }

    /** Se a Leve é hoje a tela inicial padrão do sistema. */
    boolean ehPadrao() {
        ActivityInfo padrao = padraoAtual();
        return padrao != null && padrao.packageName.equals(proprioPacote);
    }

    /** Torna a Leve a tela inicial. Bloqueia (ADB): chamar fora da thread principal. */
    AdbLocal.Status usarLeve() {
        ActivityInfo atual = padraoAtual();
        if (atual != null && !atual.packageName.equals(proprioPacote) && !atual.name.contains(RESERVA)) {
            preferencias.salvarTelaInicialOriginal(new ComponentName(atual.packageName, atual.name));
        }
        return definir(new ComponentName(proprioPacote, MainActivity.class.getName()));
    }

    /**
     * Volta a tela original de fábrica, reativando-a antes se estiver desativada. Bloqueia (ADB):
     * chamar fora da thread principal.
     */
    AdbLocal.Status restaurarOriginal() {
        ComponentName original = original();
        if (original == null) {
            return AdbLocal.Status.SEM_ADB;
        }
        return adb.executar("pm enable " + original.getPackageName() + "; " + comandoDefinir(original));
    }

    private AdbLocal.Status definir(ComponentName tela) {
        return adb.executar(comandoDefinir(tela));
    }

    private static String comandoDefinir(ComponentName tela) {
        return "cmd package set-home-activity " + tela.flattenToShortString();
    }

    /** A anotada ao assumir; se não houver, outra tela inicial instalada que não seja a de emergência. */
    private ComponentName original() {
        ComponentName anotada = preferencias.telaInicialOriginal();
        if (anotada != null && existe(anotada)) {
            return anotada;
        }
        for (ResolveInfo ri : pm.queryIntentActivities(intencaoHome(), INCLUIR_DESATIVADAS)) {
            ActivityInfo a = ri.activityInfo;
            if (!a.packageName.equals(proprioPacote) && !a.name.contains(RESERVA)) {
                return new ComponentName(a.packageName, a.name);
            }
        }
        return null;
    }

    private boolean existe(ComponentName tela) {
        try {
            pm.getActivityInfo(tela, INCLUIR_DESATIVADAS);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /** null quando não há padrão definido (o Android perguntaria qual usar). */
    private ActivityInfo padraoAtual() {
        ResolveInfo ri = pm.resolveActivity(intencaoHome(), PackageManager.MATCH_DEFAULT_ONLY);
        if (ri == null || ri.activityInfo == null || "android".equals(ri.activityInfo.packageName)) {
            return null;
        }
        return ri.activityInfo;
    }

    static Intent intencaoHome() {
        return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
    }
}
