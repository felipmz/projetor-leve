package app.leve.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * Uma única foto de perfil, guardada já no tamanho do botão (alguns KB). Trocar substitui a
 * anterior; remover apaga e o botão volta ao ícone padrão.
 */
final class FotoPerfil {
    private static final String ARQUIVO = "foto_perfil.jpg";
    private static final String TEMPORARIO = "foto_perfil.tmp";
    private static final int QUALIDADE_JPEG = 90;
    /** Maior lugar onde a foto aparece (círculo da janela de perfil): 120 px neste projetor. */
    private static final int LADO_DP = 80;

    private final Context context;
    private final int ladoPx;

    FotoPerfil(Context context) {
        this.context = context;
        this.ladoPx = Unidades.dp(context, LADO_DP);
    }

    /** A foto guardada, ou null se não houver. */
    Bitmap carregar() {
        File arquivo = arquivo();
        return arquivo.exists() ? BitmapFactory.decodeFile(arquivo.getPath()) : null;
    }

    boolean existe() {
        return arquivo().exists();
    }

    /** Corta o centro da imagem em quadrado e reduz ao tamanho do botão. Chamar fora da thread principal. */
    void salvar(Uri origem) throws IOException {
        Bitmap quadrado = quadradoNoTamanho(decodificarReduzida(origem));
        File temporario = new File(context.getFilesDir(), TEMPORARIO);
        try (FileOutputStream saida = new FileOutputStream(temporario)) {
            quadrado.compress(Bitmap.CompressFormat.JPEG, QUALIDADE_JPEG, saida);
        }
        // Renomear substitui a foto anterior de uma vez: nunca fica mais de uma guardada.
        if (!temporario.renameTo(arquivo())) {
            temporario.delete();
            throw new IOException("Não foi possível guardar a foto");
        }
    }

    void remover() {
        arquivo().delete();
    }

    /** Decodifica já reduzida: uma foto grande do pendrive não ocupa a RAM inteira. */
    private Bitmap decodificarReduzida(Uri origem) throws IOException {
        ImageDecoder.Source fonte = ImageDecoder.createSource(context.getContentResolver(), origem);
        return ImageDecoder.decodeBitmap(fonte, (decoder, info, fonteInfo) -> {
            int menorLado = Math.min(info.getSize().getWidth(), info.getSize().getHeight());
            decoder.setTargetSampleSize(Math.max(1, menorLado / ladoPx));
            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
        });
    }

    private Bitmap quadradoNoTamanho(Bitmap imagem) {
        int lado = Math.min(imagem.getWidth(), imagem.getHeight());
        Bitmap recorte = Bitmap.createBitmap(imagem, (imagem.getWidth() - lado) / 2,
                (imagem.getHeight() - lado) / 2, lado, lado);
        return Bitmap.createScaledBitmap(recorte, ladoPx, ladoPx, true);
    }

    private File arquivo() {
        return new File(context.getFilesDir(), ARQUIVO);
    }
}
