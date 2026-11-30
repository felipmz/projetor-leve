package app.leve.launcher;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Grade de apps. Em modo seleção, os apps não marcados aparecem escurecidos. */
final class GradeAdapter extends BaseAdapter {
    private static final int LARGURA_DP = 112;
    private static final int ALTURA_DP = 63;

    private final Context context;
    private final List<AppInfo> itens = new ArrayList<>();
    /** Pacotes marcados; null fora do modo seleção. */
    private Set<String> marcados;

    GradeAdapter(Context context) {
        this.context = context;
    }

    void definir(List<AppInfo> novos) {
        definir(novos, null);
    }

    void definir(List<AppInfo> novos, Set<String> marcados) {
        itens.clear();
        itens.addAll(novos);
        this.marcados = marcados;
        notifyDataSetChanged();
    }

    AppInfo app(int posicao) {
        return itens.get(posicao);
    }

    @Override
    public int getCount() {
        return itens.size();
    }

    @Override
    public Object getItem(int posicao) {
        return app(posicao);
    }

    @Override
    public long getItemId(int posicao) {
        return posicao;
    }

    @Override
    public View getView(int posicao, View reaproveitar, ViewGroup pai) {
        TileApp tile;
        if (reaproveitar instanceof TileApp) {
            tile = (TileApp) reaproveitar;
        } else {
            int altura = Unidades.dp(context, ALTURA_DP);
            tile = new TileApp(context, altura, false);
            tile.setLayoutParams(new AbsListView.LayoutParams(Unidades.dp(context, LARGURA_DP), altura));
        }
        AppInfo app = app(posicao);
        tile.mostrar(app);
        tile.escurecer(marcados != null && !marcados.contains(app.pacote));
        // Bloco reaproveitado: só fica realçado se for o selecionado da grade com foco.
        AdapterView<?> grade = (AdapterView<?>) pai;
        tile.realcar(pai.hasFocus() && grade.getSelectedItemPosition() == posicao);
        return tile;
    }
}
