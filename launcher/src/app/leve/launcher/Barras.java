package app.leve.launcher;

import android.widget.ProgressBar;

/** Barras de uso: cor normal abaixo de 80%, vermelha a partir daí. */
final class Barras {
    private static final int LIMITE_ALERTA = 80;

    private Barras() {
    }

    static void mostrar(ProgressBar barra, int percentual, int corNormal) {
        int desenho = percentual >= LIMITE_ALERTA ? R.drawable.barra_vermelha : corNormal;
        if (!Integer.valueOf(desenho).equals(barra.getTag())) {
            barra.setProgressDrawable(barra.getContext().getDrawable(desenho));
            barra.setTag(desenho);
        }
        barra.setProgress(percentual);
    }
}
