package app.leve.launcher;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

import java.util.HashMap;
import java.util.Map;

/**
 * Halo de neon em volta de um bloco (tema Cinema). O formato do halo (desfocado, só por fora do
 * bloco) é desenhado uma vez por tamanho de bloco e guardado como máscara; a cada foco só muda
 * a cor da tinta. Assim o desfoque, que é caro, nunca roda ao navegar.
 */
final class Neon {
    private static final Map<Long, Bitmap> MOLDES = new HashMap<>();
    /**
     * O desfoque vai além do raio pedido; com folga só do tamanho do halo, a borda da imagem
     * cortava o brilho e aparecia um retângulo em volta do bloco. Com o dobro ele some antes.
     */
    private static final int FOLGA_POR_HALO = 2;

    private Neon() {
    }

    /** Quanto a máscara passa do bloco em cada lado; é o deslocamento para desenhá-la. */
    static int margem(int halo) {
        return FOLGA_POR_HALO * halo;
    }

    /** Máscara do halo para um bloco largura x altura, com {@code halo} px de brilho para cada lado. */
    static Bitmap molde(int largura, int altura, float raioCanto, int halo) {
        long chave = ((long) largura << 32) | altura;
        Bitmap molde = MOLDES.get(chave);
        if (molde == null) {
            molde = desenhar(largura, altura, raioCanto, halo);
            MOLDES.put(chave, molde);
        }
        return molde;
    }

    private static Bitmap desenhar(int largura, int altura, float raioCanto, int halo) {
        int margem = margem(halo);
        Bitmap imagem = Bitmap.createBitmap(largura + 2 * margem, altura + 2 * margem, Bitmap.Config.ARGB_8888);
        Paint pincel = new Paint(Paint.ANTI_ALIAS_FLAG);
        pincel.setMaskFilter(new BlurMaskFilter(halo, BlurMaskFilter.Blur.OUTER));
        new Canvas(imagem).drawRoundRect(new RectF(margem, margem, margem + largura, margem + altura),
                raioCanto, raioCanto, pincel);
        Bitmap mascara = imagem.extractAlpha();
        imagem.recycle();
        return mascara;
    }
}
