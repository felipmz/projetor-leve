package app.leve.launcher;

import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;

import java.text.Collator;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Lista os apps que podem ser abertos, com banner de TV quando o app tem um. */
final class AppRepositorio {
    private static final int FLAGS_ABRIR =
            Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED;

    private final PackageManager pm;
    private final String proprioPacote;

    AppRepositorio(PackageManager pm, String proprioPacote) {
        this.pm = pm;
        this.proprioPacote = proprioPacote;
    }

    /** Leva algumas centenas de ms: chamar fora da thread principal. */
    List<AppInfo> carregar() {
        Set<String> launchers = pacotesDeTelaInicial();
        Map<String, AppInfo> apps = new LinkedHashMap<>();
        adicionar(apps, Intent.CATEGORY_LEANBACK_LAUNCHER, launchers);
        adicionar(apps, Intent.CATEGORY_LAUNCHER, launchers);
        List<AppInfo> lista = new ArrayList<>(apps.values());
        Collator collator = Collator.getInstance();
        lista.sort((a, b) -> collator.compare(a.nome, b.nome));
        return lista;
    }

    private void adicionar(Map<String, AppInfo> apps, String categoria, Set<String> ignorar) {
        Intent consulta = new Intent(Intent.ACTION_MAIN).addCategory(categoria);
        for (ResolveInfo ri : pm.queryIntentActivities(consulta, 0)) {
            ActivityInfo activity = ri.activityInfo;
            String pacote = activity.packageName;
            if (apps.containsKey(pacote) || ignorar.contains(pacote)) {
                continue;
            }
            Intent abrir = new Intent(Intent.ACTION_MAIN)
                    .addCategory(categoria)
                    .setClassName(pacote, activity.name)
                    .addFlags(FLAGS_ABRIR);
            Drawable banner = banner(activity);
            Drawable icone = ri.loadIcon(pm);
            int cor = banner == null ? Cores.predominante(icone) : 0;
            apps.put(pacote, new AppInfo(pacote, ri.loadLabel(pm).toString(),
                    banner, icone, cor, corMarcante(banner, icone, cor), abrir));
        }
    }

    /**
     * Banner de TV do app, ou null se não tiver ou vier inválido: aí a launcher gera um
     * (cor + ícone + nome), então nenhum app aparece como um bloco quebrado.
     */
    private Drawable banner(ActivityInfo activity) {
        try {
            Drawable banner = activity.loadBanner(pm);
            if (banner == null) {
                banner = activity.applicationInfo.loadBanner(pm);
            }
            boolean valido = banner != null && banner.getIntrinsicWidth() > 0 && banner.getIntrinsicHeight() > 0;
            return valido ? banner : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Do banner, se houver; senão do ícone. Se a imagem não puder ser lida, fica a cor do banner gerado. */
    private static int corMarcante(Drawable banner, Drawable icone, int corGerada) {
        try {
            return Cores.marcante(banner != null ? banner : icone, corGerada != 0 ? corGerada : Cores.predominante(icone));
        } catch (RuntimeException e) {
            return corGerada;
        }
    }

    /** Outras telas iniciais (e esta) não aparecem como apps. */
    private Set<String> pacotesDeTelaInicial() {
        Set<String> pacotes = new HashSet<>();
        pacotes.add(proprioPacote);
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        for (ResolveInfo ri : pm.queryIntentActivities(home, 0)) {
            pacotes.add(ri.activityInfo.packageName);
        }
        return pacotes;
    }
}
