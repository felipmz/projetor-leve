package app.leve.launcher;

import android.view.View;
import android.widget.AdapterView;
import android.widget.GridView;

/**
 * Tema Cinema nas grades (abas Apps e Recentes): o foco fica na grade, não no bloco, então o
 * app selecionado ganha o realce e a luz de fundo por aqui. Só um bloco realçado por vez.
 */
final class RealceNaGrade implements AdapterView.OnItemSelectedListener, View.OnFocusChangeListener {
    private final GridView grade;
    private final LuzAmbiente luz;
    private TileApp realcado;

    private RealceNaGrade(GridView grade, LuzAmbiente luz) {
        this.grade = grade;
        this.luz = luz;
    }

    static void ligar(GridView grade, LuzAmbiente luz) {
        RealceNaGrade realce = new RealceNaGrade(grade, luz);
        grade.setOnItemSelectedListener(realce);
        grade.setOnFocusChangeListener(realce);
    }

    @Override
    public void onItemSelected(AdapterView<?> pai, View item, int posicao, long id) {
        mostrar(grade.hasFocus() ? item : null);
    }

    @Override
    public void onNothingSelected(AdapterView<?> pai) {
        mostrar(null);
    }

    @Override
    public void onFocusChange(View v, boolean focada) {
        mostrar(focada ? grade.getSelectedView() : null);
    }

    private void mostrar(View item) {
        TileApp novo = item instanceof TileApp ? (TileApp) item : null;
        if (realcado != null && realcado != novo) {
            realcado.realcar(false);
        }
        realcado = novo;
        if (novo != null) {
            novo.realcar(true);
            if (novo.app() != null) {
                luz.mostrarCor(novo.app().corMarcante);
            }
        }
    }
}
