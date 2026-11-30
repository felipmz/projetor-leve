package app.leve.launcher;

import android.content.Context;
import android.widget.Toast;

/**
 * Única forma de a launcher dar um recado: mensagem rápida que some sozinha. Nenhum resultado
 * ou erro fica escrito na tela; texto fixo só para legendas estáticas.
 */
final class Aviso {
    private Aviso() {
    }

    static void mostrar(Context context, String texto) {
        Toast.makeText(context, texto, Toast.LENGTH_SHORT).show();
    }
}
