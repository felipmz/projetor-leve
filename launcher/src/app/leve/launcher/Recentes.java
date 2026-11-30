package app.leve.launcher;

import android.app.AppOpsManager;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Process;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Apps usados por último. Com o acesso de uso liberado (scripts/instalar.sh faz isso),
 * vem do histórico do Android; sem ele, só do que foi aberto pela launcher.
 */
final class Recentes {
    private static final long JANELA_MS = 7L * 24 * 60 * 60 * 1000;

    private final Context context;
    private final Preferencias preferencias;

    Recentes(Context context, Preferencias preferencias) {
        this.context = context;
        this.preferencias = preferencias;
    }

    List<String> pacotes() {
        if (temAcessoDeUso()) {
            List<String> historico = historicoDoSistema();
            if (!historico.isEmpty()) {
                return historico;
            }
        }
        return preferencias.abertosRecentemente();
    }

    private List<String> historicoDoSistema() {
        UsageStatsManager usm = context.getSystemService(UsageStatsManager.class);
        long agora = System.currentTimeMillis();
        Map<String, UsageStats> uso = usm.queryAndAggregateUsageStats(agora - JANELA_MS, agora);
        List<UsageStats> usados = new ArrayList<>();
        for (UsageStats stats : uso.values()) {
            if (stats.getTotalTimeInForeground() > 0) {
                usados.add(stats);
            }
        }
        usados.sort((a, b) -> Long.compare(b.getLastTimeUsed(), a.getLastTimeUsed()));
        List<String> pacotes = new ArrayList<>();
        for (UsageStats stats : usados) {
            if (abrivel(stats.getPackageName())) {
                pacotes.add(stats.getPackageName());
            }
        }
        return pacotes;
    }

    /**
     * Só apps com ícone, nunca a própria Leve: logo após reiniciar o histórico do sistema tem
     * só processos do sistema, e sem este filtro a lista de recentes ficava vazia.
     */
    private boolean abrivel(String pacote) {
        PackageManager pm = context.getPackageManager();
        return !pacote.equals(context.getPackageName())
                && (pm.getLaunchIntentForPackage(pacote) != null
                || pm.getLeanbackLaunchIntentForPackage(pacote) != null);
    }

    private boolean temAcessoDeUso() {
        AppOpsManager ops = context.getSystemService(AppOpsManager.class);
        int modo = ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(), context.getPackageName());
        return modo == AppOpsManager.MODE_ALLOWED;
    }
}
