package app.leve.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;

/** Cores calculadas: as de um ícone ou banner (amostra pequena) e as do tema atual. */
final class Cores {
    private static final int AMOSTRA_PX = 12;
    private static final int ALFA_MINIMO = 128;
    private static final float ESCURECER = 0.85f;
    private static final double LIMITE_CLARO = 0.6;
    private static final int COR_PADRAO = Color.rgb(74, 69, 86);
    private static final int FAIXAS_DE_MATIZ = 12;
    /** Abaixo disso (saturação x brilho) o pixel é cinza, branco ou preto e não conta como cor. */
    private static final float VIVACIDADE_MINIMA = 0.2f;
    /** Com menos que isso de pixels vivos, a imagem é neutra (ex.: banner branco com logo pequeno). */
    private static final float FRACAO_VIVA_MINIMA = 0.3f;

    private Cores() {
    }

    /** Média do ícone, escurecida: fundo do banner gerado para apps sem banner. */
    static int predominante(Drawable icone) {
        int media = media(amostrar(icone));
        if (media == Color.TRANSPARENT) {
            return COR_PADRAO;
        }
        return Color.rgb(escurecer(Color.red(media)), escurecer(Color.green(media)), escurecer(Color.blue(media)));
    }

    /** Média dos pixels opacos; TRANSPARENT se não houver nenhum. */
    private static int media(int[] pixels) {
        long r = 0;
        long g = 0;
        long b = 0;
        int contados = 0;
        for (int pixel : pixels) {
            if (Color.alpha(pixel) >= ALFA_MINIMO) {
                r += Color.red(pixel);
                g += Color.green(pixel);
                b += Color.blue(pixel);
                contados++;
            }
        }
        if (contados == 0) {
            return Color.TRANSPARENT;
        }
        return Color.rgb((int) (r / contados), (int) (g / contados), (int) (b / contados));
    }

    /**
     * Cor que a imagem passa: a faixa de matiz com mais pixels vivos quando a imagem é colorida;
     * se ela é quase toda branca, cinza ou preta, a cor média dela (um app branco dá luz branca,
     * e não a cor do logo pequeno). Sem nenhum pixel opaco, devolve {@code padrao}.
     */
    static int marcante(Drawable imagem, int padrao) {
        int[] pixels = amostrar(imagem);
        float[] peso = new float[FAIXAS_DE_MATIZ];
        long[][] soma = new long[FAIXAS_DE_MATIZ][3];
        int[] contagem = new int[FAIXAS_DE_MATIZ];
        float[] hsv = new float[3];
        int opacos = 0;
        int vivos = 0;
        for (int pixel : pixels) {
            if (Color.alpha(pixel) < ALFA_MINIMO) {
                continue;
            }
            opacos++;
            Color.colorToHSV(pixel, hsv);
            float vivacidade = hsv[1] * hsv[2];
            if (vivacidade < VIVACIDADE_MINIMA) {
                continue;
            }
            vivos++;
            int faixa = (int) (hsv[0] / 360f * FAIXAS_DE_MATIZ) % FAIXAS_DE_MATIZ;
            peso[faixa] += vivacidade;
            soma[faixa][0] += Color.red(pixel);
            soma[faixa][1] += Color.green(pixel);
            soma[faixa][2] += Color.blue(pixel);
            contagem[faixa]++;
        }
        if (opacos == 0) {
            return padrao;
        }
        if (vivos < opacos * FRACAO_VIVA_MINIMA) {
            return media(pixels);
        }
        int melhor = -1;
        for (int i = 0; i < FAIXAS_DE_MATIZ; i++) {
            if (contagem[i] > 0 && (melhor < 0 || peso[i] > peso[melhor])) {
                melhor = i;
            }
        }
        if (melhor < 0) {
            return padrao;
        }
        int n = contagem[melhor];
        return Color.rgb((int) (soma[melhor][0] / n), (int) (soma[melhor][1] / n), (int) (soma[melhor][2] / n));
    }

    /** Cor que o tema atual define para o atributo (ex.: R.attr.cor_slot). */
    static int doTema(Context context, int atributo) {
        TypedValue valor = new TypedValue();
        context.getTheme().resolveAttribute(atributo, valor, true);
        return valor.data;
    }

    static boolean clara(int cor) {
        double luminancia = (0.299 * Color.red(cor) + 0.587 * Color.green(cor)
                + 0.114 * Color.blue(cor)) / 255;
        return luminancia > LIMITE_CLARO;
    }

    /** Desenha a imagem em 12x12 px e devolve os pixels. */
    private static int[] amostrar(Drawable imagem) {
        Bitmap amostra = Bitmap.createBitmap(AMOSTRA_PX, AMOSTRA_PX, Bitmap.Config.ARGB_8888);
        Drawable copia = imagem.getConstantState() != null
                ? imagem.getConstantState().newDrawable().mutate() : imagem;
        copia.setBounds(0, 0, AMOSTRA_PX, AMOSTRA_PX);
        copia.draw(new Canvas(amostra));
        int[] pixels = new int[AMOSTRA_PX * AMOSTRA_PX];
        amostra.getPixels(pixels, 0, AMOSTRA_PX, 0, 0, AMOSTRA_PX, AMOSTRA_PX);
        amostra.recycle();
        return pixels;
    }

    private static int escurecer(long canal) {
        return Math.round(canal * ESCURECER);
    }
}
