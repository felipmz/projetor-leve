package app.leve.launcher;

import android.app.Activity;
import android.content.Context;
import android.util.TypedValue;

/** Temas de cor da launcher. Para criar outro: um estilo em styles.xml e uma entrada aqui. */
enum Tema {
    CLARO(R.style.Tema, R.string.tema_claro),
    ESCURO(R.style.Tema_Escuro, R.string.tema_escuro),
    CINEMA(R.style.Tema_Cinema, R.string.tema_cinema);

    final int estilo;
    final int nome;

    Tema(int estilo, int nome) {
        this.estilo = estilo;
        this.nome = nome;
    }

    /** Aplica o tema escolhido no perfil. Chamar antes de setContentView. */
    static void aplicar(Activity activity) {
        activity.setTheme(new Preferencias(activity).tema().estilo);
    }

    /** Se o tema atual pede luz de fundo na cor do app focado e realce (Cinema). */
    static boolean temLuzAmbiente(Context context) {
        TypedValue valor = new TypedValue();
        return context.getTheme().resolveAttribute(R.attr.luz_ambiente, valor, true) && valor.data != 0;
    }
}
