package app.leve.launcher;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.util.Size;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.ImageView;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;

/** Grade de miniaturas. Cada miniatura é carregada fora da tela principal e guardada em cache. */
final class FotosAdapter extends BaseAdapter {
    private static final int MINIATURAS_EM_CACHE = 48;

    private final Context context;
    private final List<Uri> fotos;
    private final ExecutorService fundo;
    private final int ladoPx;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final LruCache<Uri, Bitmap> cache = new LruCache<>(MINIATURAS_EM_CACHE);

    FotosAdapter(Context context, List<Uri> fotos, ExecutorService fundo, int ladoPx) {
        this.context = context;
        this.fotos = fotos;
        this.fundo = fundo;
        this.ladoPx = ladoPx;
    }

    Uri foto(int posicao) {
        return fotos.get(posicao);
    }

    @Override
    public int getCount() {
        return fotos.size();
    }

    @Override
    public Object getItem(int posicao) {
        return foto(posicao);
    }

    @Override
    public long getItemId(int posicao) {
        return posicao;
    }

    @Override
    public View getView(int posicao, View reaproveitar, ViewGroup pai) {
        ImageView imagem = reaproveitar instanceof ImageView ? (ImageView) reaproveitar : nova();
        Uri foto = foto(posicao);
        imagem.setTag(foto);
        Bitmap pronta = cache.get(foto);
        imagem.setImageBitmap(pronta);
        if (pronta == null) {
            carregar(imagem, foto);
        }
        return imagem;
    }

    private ImageView nova() {
        ImageView imagem = new ImageView(context);
        imagem.setLayoutParams(new AbsListView.LayoutParams(ladoPx, ladoPx));
        imagem.setScaleType(ImageView.ScaleType.CENTER_CROP);
        imagem.setBackgroundResource(R.drawable.slot);
        imagem.setClipToOutline(true);
        return imagem;
    }

    private void carregar(ImageView imagem, Uri foto) {
        ContentResolver resolver = context.getContentResolver();
        fundo.execute(() -> {
            Bitmap miniatura;
            try {
                miniatura = resolver.loadThumbnail(foto, new Size(ladoPx, ladoPx), null);
            } catch (IOException e) {
                return;
            }
            handler.post(() -> {
                cache.put(foto, miniatura);
                // A célula pode ter sido reaproveitada para outra foto enquanto carregava.
                if (foto.equals(imagem.getTag())) {
                    imagem.setImageBitmap(miniatura);
                }
            });
        });
    }
}
