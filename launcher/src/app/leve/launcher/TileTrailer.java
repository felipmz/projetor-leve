package app.leve.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

/** Capa 16:9 de um trailer, com o nome do filme sobre uma faixa escura na parte de baixo. */
final class TileTrailer extends FrameLayout {
    private static final float RAIO_DP = 12;
    private static final int TEXTO_SP = 13;
    private static final int MARGEM_TEXTO_DP = 10;
    /** Igual ao realce dos apps no tema Cinema. */
    private static final float ESCALA_REALCE = 1.06f;
    private static final float SOBREPOR_Z = 1f;
    private static final int SOMBRA_TEXTO = 0xCC000000;

    private final ImageView capa;
    private final boolean comRealce;

    TileTrailer(Context context, Trailers.Trailer trailer) {
        super(context);
        comRealce = Tema.temLuzAmbiente(context);
        setFocusable(true);
        setClickable(true);
        setContentDescription(trailer.filme);
        setForeground(context.getDrawable(R.drawable.foco_tile));
        GradientDrawable fundo = new GradientDrawable();
        fundo.setCornerRadius(Unidades.dp(context, RAIO_DP));
        fundo.setColor(Cores.doTema(context, R.attr.cor_slot));
        setBackground(fundo);
        setClipToOutline(true);
        capa = new ImageView(context);
        capa.setScaleType(ImageView.ScaleType.CENTER_CROP);
        addView(capa, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        addView(nome(context, trailer.filme), new LayoutParams(LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
    }

    private static TextView nome(Context context, String filme) {
        TextView nome = new TextView(context);
        int margem = Unidades.dp(context, MARGEM_TEXTO_DP);
        nome.setPadding(margem, margem * 2, margem, margem);
        nome.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
                new int[] {SOMBRA_TEXTO, Color.TRANSPARENT}));
        nome.setTextColor(Color.WHITE);
        nome.setTextSize(TEXTO_SP);
        nome.getPaint().setFakeBoldText(true);
        nome.setMaxLines(1);
        nome.setEllipsize(TextUtils.TruncateAt.END);
        nome.setText(filme);
        return nome;
    }

    void mostrarCapa(Bitmap imagem) {
        capa.setImageBitmap(imagem);
    }

    @Override
    protected void onFocusChanged(boolean focado, int direcao, Rect anterior) {
        super.onFocusChanged(focado, direcao, anterior);
        if (comRealce) {
            float escala = focado ? ESCALA_REALCE : 1f;
            setScaleX(escala);
            setScaleY(escala);
            setTranslationZ(focado ? SOBREPOR_Z : 0);
        }
    }
}
