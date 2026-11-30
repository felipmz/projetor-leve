package app.leve.launcher;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;

/**
 * Fundo do tema Cinema: preto, uma luz suave na cor do app focado (como a tela iluminando a
 * sala) e vinheta nas bordas. A cor troca na hora ao mudar o foco. Com o foco parado num app
 * por alguns segundos, a luz começa a girar bem devagar pelas cores, a partir da cor do app.
 * Leve: só 5 redesenhos do fundo por segundo, e nada roda com a launcher fora da tela.
 */
final class LuzAmbiente {
    private static final int ALFA_LUZ = 0x66;
    private static final float CENTRO_X = 0.5f;
    private static final float CENTRO_Y = 0.6f;
    private static final float RAIO_LUZ = 0.7f;
    private static final float RAIO_VINHETA = 1.08f;
    private static final long ESPERA_PARA_GIRAR_MS = 3000;
    private static final long INTERVALO_GIRO_MS = 200;
    /** Graus de matiz por passo: 1,2° a cada 200 ms dá uma volta completa em 1 minuto. */
    private static final float PASSO_MATIZ = 1.2f;
    /** Cores quase cinza giram com um mínimo de saturação, senão o giro não aparece. */
    private static final float SATURACAO_MINIMA = 0.5f;
    private static final float BRILHO_MINIMO = 0.6f;

    private final GradientDrawable luz;
    private final Handler relogio = new Handler(Looper.getMainLooper());
    private final Runnable passoDoGiro = this::girar;
    private final float[] hsv = new float[3];
    private int corDoApp = Color.TRANSPARENT;

    private LuzAmbiente(GradientDrawable luz) {
        this.luz = luz;
    }

    static LuzAmbiente instalar(Activity activity) {
        DisplayMetrics tela = activity.getResources().getDisplayMetrics();
        float largura = Math.max(tela.widthPixels, tela.heightPixels);
        float meiaDiagonal = (float) Math.hypot(tela.widthPixels, tela.heightPixels) / 2;
        GradientDrawable luz = radial(largura * RAIO_LUZ,
                new int[] {Color.TRANSPARENT, Color.TRANSPARENT});
        GradientDrawable vinheta = radial(meiaDiagonal * RAIO_VINHETA, new int[] {Color.TRANSPARENT,
                Color.TRANSPARENT, activity.getColor(R.color.cinema_vinheta)});
        vinheta.setGradientCenter(0.5f, 0.5f);
        Drawable base = new ColorDrawable(Cores.doTema(activity, R.attr.cor_fundo_base));
        activity.getWindow().setBackgroundDrawable(new LayerDrawable(new Drawable[] {base, luz, vinheta}));
        return new LuzAmbiente(luz);
    }

    /** Cor do app focado; reinicia a espera para o giro. */
    void mostrarCor(int cor) {
        corDoApp = cor;
        pintar(cor);
        agendarGiro();
    }

    /** Launcher saiu da tela: para o giro e volta à cor do app. */
    void pausar() {
        relogio.removeCallbacks(passoDoGiro);
        pintar(corDoApp);
    }

    void retomar() {
        agendarGiro();
    }

    private void agendarGiro() {
        relogio.removeCallbacks(passoDoGiro);
        if (corDoApp == Color.TRANSPARENT) {
            return;
        }
        Color.colorToHSV(corDoApp, hsv);
        hsv[1] = Math.max(hsv[1], SATURACAO_MINIMA);
        hsv[2] = Math.max(hsv[2], BRILHO_MINIMO);
        relogio.postDelayed(passoDoGiro, ESPERA_PARA_GIRAR_MS);
    }

    private void girar() {
        hsv[0] = (hsv[0] + PASSO_MATIZ) % 360f;
        pintar(Color.HSVToColor(hsv));
        relogio.postDelayed(passoDoGiro, INTERVALO_GIRO_MS);
    }

    private void pintar(int cor) {
        int comAlfa = Color.argb(ALFA_LUZ, Color.red(cor), Color.green(cor), Color.blue(cor));
        luz.setColors(new int[] {comAlfa, Color.TRANSPARENT});
    }

    private static GradientDrawable radial(float raio, int[] cores) {
        GradientDrawable gradiente = new GradientDrawable();
        gradiente.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        gradiente.setGradientRadius(raio);
        gradiente.setGradientCenter(CENTRO_X, CENTRO_Y);
        gradiente.setColors(cores);
        return gradiente;
    }
}
