package app.leve.launcher;

import android.content.Context;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.widget.EditText;

/**
 * Caixa de texto que avisa quando o Voltar é apertado com o teclado aberto. O Voltar é
 * capturado antes do teclado (que normalmente só se fecharia e deixaria o campo preso em
 * modo de digitação), para a tela voltar à seleção.
 */
public final class CampoTexto extends EditText {
    private Runnable aoVoltar;

    public CampoTexto(Context context, AttributeSet atributos) {
        super(context, atributos);
    }

    void aoVoltar(Runnable acao) {
        aoVoltar = acao;
    }

    @Override
    public boolean onKeyPreIme(int tecla, KeyEvent evento) {
        if (tecla == KeyEvent.KEYCODE_BACK && aoVoltar != null) {
            if (evento.getAction() == KeyEvent.ACTION_UP) {
                aoVoltar.run();
            }
            return true;
        }
        return super.onKeyPreIme(tecla, evento);
    }
}
