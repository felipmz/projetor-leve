package app.leve.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.Layout;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

/**
 * Bloco retangular de um app. Usa o banner de TV do app; quem não tem banner ganha um
 * gerado, com a cor do ícone e o nome dentro do próprio retângulo.
 */
final class TileApp extends FrameLayout {
    private static final float RAIO_DP = 12;
    private static final float PROPORCAO_ICONE = 0.5f;
    private static final float PROPORCAO_TEXTO = 0.15f;
    private static final float PROPORCAO_MARGEM = 0.14f;
    private static final int MAX_LINHAS = 2;
    /** Todos os blocos são 16:9; a largura sai da altura. */
    private static final float PROPORCAO_LARGURA = 16f / 9f;
    /** Realce do app focado (tema Cinema): um pouco maior e com neon na cor dele, sem animação. */
    private static final float ESCALA_REALCE = 1.06f;
    private static final float HALO_DP = 14;
    /** Fica por cima dos vizinhos, para o neon não ser coberto por eles. */
    private static final float SOBREPOR_Z = 1f;

    private final int alturaPx;
    private final ImageView banner;
    private final TextView gerado;
    private final View escurecido;
    private final GradientDrawable fundo = new GradientDrawable();
    /** Tema com realce (Cinema). */
    private final boolean comRealce;
    private final float raioPx;
    private final int haloPx;
    private final Paint tintaNeon = new Paint(Paint.FILTER_BITMAP_FLAG);
    private boolean neonAceso;
    private AppInfo app;

    TileApp(Context context, int alturaPx, boolean focavel) {
        super(context);
        this.alturaPx = alturaPx;
        raioPx = Unidades.dp(context, RAIO_DP);
        haloPx = Unidades.dp(context, HALO_DP);
        fundo.setCornerRadius(raioPx);
        setBackground(fundo);
        comRealce = Tema.temLuzAmbiente(context);
        if (focavel) {
            setFocusable(true);
            setClickable(true);
            setForeground(context.getDrawable(R.drawable.foco_tile));
        }
        if (!focavel && comRealce) {
            // Na grade o anel é do próprio bloco (estado "selecionado"), para crescer junto no realce.
            setForeground(context.getDrawable(R.drawable.foco_tile));
        }
        banner = new ImageView(context);
        banner.setScaleType(ImageView.ScaleType.CENTER_CROP);
        addView(banner, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        gerado = new TextView(context);
        int margem = Math.round(alturaPx * PROPORCAO_MARGEM);
        gerado.setPadding(margem, 0, margem, 0);
        gerado.setCompoundDrawablePadding(margem);
        gerado.setTextSize(TypedValue.COMPLEX_UNIT_PX, alturaPx * PROPORCAO_TEXTO);
        gerado.setMaxLines(MAX_LINHAS);
        gerado.setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE);
        gerado.setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE);
        gerado.setEllipsize(TextUtils.TruncateAt.END);
        gerado.getPaint().setFakeBoldText(true);
        addView(gerado, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        escurecido = new View(context);
        escurecido.setBackgroundColor(context.getColor(R.color.desmarcado));
        escurecido.setVisibility(View.GONE);
        addView(escurecido, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        arredondarCantos();
    }

    /**
     * Fora do Cinema o bloco inteiro recorta os cantos. No Cinema o neon é desenhado fora do
     * bloco, então quem recorta são as camadas de dentro, e o bloco não projeta sombra.
     */
    private void arredondarCantos() {
        if (!comRealce) {
            setClipToOutline(true);
            return;
        }
        ViewOutlineProvider cantos = new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline contorno) {
                contorno.setRoundRect(0, 0, v.getWidth(), v.getHeight(), raioPx);
            }
        };
        for (View camada : new View[] {banner, escurecido}) {
            camada.setOutlineProvider(cantos);
            camada.setClipToOutline(true);
        }
        setOutlineProvider(null);
    }

    @Override
    public void draw(Canvas canvas) {
        if (neonAceso && getWidth() > 0) {
            int margem = Neon.margem(haloPx);
            canvas.drawBitmap(Neon.molde(getWidth(), getHeight(), raioPx, haloPx), -margem, -margem, tintaNeon);
        }
        super.draw(canvas);
    }

    /** Em listas de marcar e desmarcar: o que não está marcado aparece escurecido. */
    void escurecer(boolean desmarcado) {
        escurecido.setVisibility(desmarcado ? View.VISIBLE : View.GONE);
    }

    /** App mostrado no bloco. */
    AppInfo app() {
        return app;
    }

    @Override
    protected void onFocusChanged(boolean focado, int direcao, Rect anterior) {
        super.onFocusChanged(focado, direcao, anterior);
        realcar(focado);
    }

    /** Realce do app escolhido (só no tema Cinema): maior, com neon na cor dele e o anel. */
    void realcar(boolean ativo) {
        if (!comRealce) {
            return;
        }
        float escala = ativo ? ESCALA_REALCE : 1f;
        setScaleX(escala);
        setScaleY(escala);
        neonAceso = ativo && app != null;
        if (neonAceso) {
            tintaNeon.setColor(app.corMarcante);
        }
        setTranslationZ(ativo ? SOBREPOR_Z : 0);
        invalidate();
        if (!isFocusable()) {
            setSelected(ativo);
        }
    }

    void mostrar(AppInfo app) {
        this.app = app;
        setContentDescription(app.nome);
        if (app.banner != null) {
            fundo.setColor(getContext().getColor(R.color.branco));
            banner.setScaleType(ImageView.ScaleType.CENTER_CROP);
            banner.setImageDrawable(app.banner);
            banner.setVisibility(View.VISIBLE);
            gerado.setVisibility(View.GONE);
            return;
        }
        fundo.setColor(app.cor);
        banner.setVisibility(View.GONE);
        gerado.setVisibility(View.VISIBLE);
        gerado.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        gerado.setText(app.nome);
        ajustarTextoSemQuebrarPalavra(app.nome);
        gerado.setTextColor(getContext().getColor(Cores.clara(app.cor) ? R.color.texto : R.color.branco));
        gerado.setCompoundDrawablesRelative(icone(app.icone), null, null, null);
    }

    /** Diminui a letra até a palavra mais longa caber inteira numa linha ao lado do ícone. */
    private void ajustarTextoSemQuebrarPalavra(String nome) {
        float tamanho = alturaPx * PROPORCAO_TEXTO;
        gerado.setTextSize(TypedValue.COMPLEX_UNIT_PX, tamanho);
        float disponivel = alturaPx * PROPORCAO_LARGURA - gerado.getPaddingStart()
                - gerado.getPaddingEnd() - gerado.getCompoundDrawablePadding()
                - alturaPx * PROPORCAO_ICONE;
        float maior = 0;
        for (String palavra : nome.split("\\s+")) {
            maior = Math.max(maior, gerado.getPaint().measureText(palavra));
        }
        if (maior > disponivel && disponivel > 0) {
            gerado.setTextSize(TypedValue.COMPLEX_UNIT_PX, tamanho * disponivel / maior);
        }
    }

    private Drawable icone(Drawable original) {
        Drawable icone = original.getConstantState() != null
                ? original.getConstantState().newDrawable().mutate() : original;
        int tamanho = Math.round(alturaPx * PROPORCAO_ICONE);
        icone.setBounds(0, 0, tamanho, tamanho);
        return icone;
    }
}
