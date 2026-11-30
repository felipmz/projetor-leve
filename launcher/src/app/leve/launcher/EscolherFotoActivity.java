package app.leve.launcher;

import android.Manifest;
import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.widget.GridView;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Grade com as fotos do aparelho e de pendrives conectados (o projetor não tem seletor de
 * arquivos). OK numa foto vira a foto de perfil e volta para a tela inicial.
 */
public final class EscolherFotoActivity extends Activity {
    private static final int MINIATURA_DP = 96;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService fundo = Executors.newSingleThreadExecutor();
    private boolean salvando;

    @Override
    protected void onCreate(Bundle estado) {
        Tema.aplicar(this);
        super.onCreate(estado);
        if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            Aviso.mostrar(this, getString(R.string.sem_acesso_fotos));
            finish();
            return;
        }
        setContentView(R.layout.activity_escolher_foto);
        fundo.execute(() -> {
            List<Uri> fotos = listarFotos(getContentResolver());
            handler.post(() -> mostrar(fotos));
        });
    }

    @Override
    protected void onDestroy() {
        fundo.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(0, 0);
    }

    private void mostrar(List<Uri> fotos) {
        if (isDestroyed()) {
            return;
        }
        if (fotos.isEmpty()) {
            Aviso.mostrar(this, getString(R.string.nenhuma_foto));
            finish();
            return;
        }
        GridView grade = findViewById(R.id.grade_fotos);
        FotosAdapter adapter = new FotosAdapter(this, fotos, fundo, Unidades.dp(this, MINIATURA_DP));
        grade.setAdapter(adapter);
        grade.setOnItemClickListener((pai, v, posicao, id) -> usar(adapter.foto(posicao)));
        grade.requestFocus();
    }

    private void usar(Uri foto) {
        if (salvando) {
            return;
        }
        salvando = true;
        FotoPerfil fotoPerfil = new FotoPerfil(this);
        fundo.execute(() -> {
            boolean salvou = salvar(fotoPerfil, foto);
            handler.post(() -> {
                salvando = false;
                if (salvou) {
                    finish();
                } else {
                    Aviso.mostrar(this, getString(R.string.foto_nao_abriu));
                }
            });
        });
    }

    private static boolean salvar(FotoPerfil fotoPerfil, Uri foto) {
        try {
            fotoPerfil.salvar(foto);
            return true;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    /** Todas as imagens indexadas pelo Android, inclusive as de pendrives; mais novas primeiro. */
    private static List<Uri> listarFotos(ContentResolver resolver) {
        Uri colecao = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL);
        List<Uri> fotos = new ArrayList<>();
        try (Cursor cursor = resolver.query(colecao, new String[] {MediaStore.Images.Media._ID},
                null, null, MediaStore.Images.Media.DATE_MODIFIED + " DESC")) {
            if (cursor == null) {
                return fotos;
            }
            while (cursor.moveToNext()) {
                fotos.add(ContentUris.withAppendedId(colecao, cursor.getLong(0)));
            }
        }
        return fotos;
    }
}
