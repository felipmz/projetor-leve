package app.leve.launcher;

import android.app.Activity;
import android.app.ActivityManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.TextUtils;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Diagnóstico com dados reais e um único botão: fechar os apps em segundo plano. */
public final class OtimizacaoActivity extends Activity {
    private static final long INTERVALO_MEMORIA_MS = 15_000;
    private static final long INTERVALO_TEMPERATURA_MS = 30_000;
    private static final float LIMITE_QUENTE = 70f;
    private static final float LIMITE_CRITICO = 85f;
    private static final long INTERVALO_MINIMO_MS = 60_000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService fundo = Executors.newSingleThreadExecutor();

    private SistemaInfo sistema;
    private Preferencias preferencias;
    private SegundoPlano segundoPlano;
    private Otimizador otimizador;
    private boolean otimizando;

    private TextView ramPercentual;
    private TextView ramDetalhe;
    private ProgressBar ramBarra;
    private TextView armazenamentoPercentual;
    private TextView armazenamentoDetalhe;
    private ProgressBar armazenamentoBarra;
    private TextView temperaturaValor;
    private TextView temperaturaStatus;
    private TextView segundoPlanoValor;
    private TextView listaSegundoPlano;
    private TextView botaoOtimizar;

    private final Runnable atualizarMemoria = new Runnable() {
        @Override
        public void run() {
            mostrarMemoria();
            handler.postDelayed(this, INTERVALO_MEMORIA_MS);
        }
    };

    private final Runnable atualizarTemperatura = new Runnable() {
        @Override
        public void run() {
            mostrarTemperatura();
            handler.postDelayed(this, INTERVALO_TEMPERATURA_MS);
        }
    };

    @Override
    protected void onCreate(Bundle estado) {
        Tema.aplicar(this);
        super.onCreate(estado);
        setContentView(R.layout.activity_otimizacao);
        ActivityManager am = getSystemService(ActivityManager.class);
        sistema = new SistemaInfo(am);
        preferencias = new Preferencias(this);
        segundoPlano = new SegundoPlano(getPackageManager(), getPackageName());
        otimizador = new Otimizador(am, segundoPlano, new AdbLocal(getFilesDir()));
        ligarViews();
        findViewById(R.id.botao_voltar).setOnClickListener(v -> finish());
        botaoOtimizar.setOnClickListener(v -> otimizar());
        mostrarAparelho();
        botaoOtimizar.requestFocus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        mostrarArmazenamento();
        atualizarSegundoPlano();
        handler.post(atualizarMemoria);
        handler.post(atualizarTemperatura);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(atualizarMemoria);
        handler.removeCallbacks(atualizarTemperatura);
        super.onPause();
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

    private void ligarViews() {
        ramPercentual = findViewById(R.id.ram_percentual);
        ramDetalhe = findViewById(R.id.ram_detalhe);
        ramBarra = findViewById(R.id.ram_barra);
        armazenamentoPercentual = findViewById(R.id.armazenamento_percentual);
        armazenamentoDetalhe = findViewById(R.id.armazenamento_detalhe);
        armazenamentoBarra = findViewById(R.id.armazenamento_barra);
        temperaturaValor = findViewById(R.id.temperatura_valor);
        temperaturaStatus = findViewById(R.id.temperatura_status);
        segundoPlanoValor = findViewById(R.id.segundo_plano_valor);
        listaSegundoPlano = findViewById(R.id.lista_segundo_plano);
        botaoOtimizar = findViewById(R.id.botao_otimizar);
    }

    private void mostrarAparelho() {
        String nome = Settings.Global.getString(getContentResolver(), Settings.Global.DEVICE_NAME);
        ((TextView) findViewById(R.id.aparelho_nome)).setText(
                nome == null || nome.isEmpty() ? Build.MODEL : nome);
        ((TextView) findViewById(R.id.aparelho_detalhes)).setText(getString(R.string.detalhes_aparelho,
                Build.VERSION.RELEASE,
                Formatador.tamanho(sistema.memoria().total),
                Formatador.tamanho(sistema.armazenamento().total)));
    }

    private void mostrarMemoria() {
        SistemaInfo.Uso ram = sistema.memoria();
        ramPercentual.setText(getString(R.string.percentual, ram.percentual()));
        ramDetalhe.setText(getString(R.string.uso_de_total,
                Formatador.tamanho(ram.usado), Formatador.tamanho(ram.total)));
        Barras.mostrar(ramBarra, ram.percentual(), R.drawable.barra_verde);
    }

    private void mostrarArmazenamento() {
        SistemaInfo.Uso disco = sistema.armazenamento();
        armazenamentoPercentual.setText(getString(R.string.percentual, disco.percentual()));
        armazenamentoDetalhe.setText(getString(R.string.uso_de_total,
                Formatador.tamanho(disco.usado), Formatador.tamanho(disco.total)));
        Barras.mostrar(armazenamentoBarra, disco.percentual(), R.drawable.barra_azul);
    }

    private void mostrarTemperatura() {
        SistemaInfo.Temperatura t = sistema.temperatura();
        if (t == null) {
            temperaturaValor.setText(R.string.indisponivel);
            temperaturaStatus.setText("");
            return;
        }
        temperaturaValor.setText(Formatador.temperatura(t.celsius));
        int status;
        int cor;
        if (t.celsius >= LIMITE_CRITICO) {
            status = R.string.temp_critica;
            cor = R.color.vermelho;
        } else if (t.celsius >= LIMITE_QUENTE) {
            status = R.string.temp_quente;
            cor = R.color.laranja;
        } else {
            status = R.string.temp_normal;
            cor = R.color.verde;
        }
        temperaturaStatus.setText(getString(status) + " • " + t.sensor);
        temperaturaStatus.setTextColor(getColor(cor));
    }

    private void atualizarSegundoPlano() {
        fundo.execute(() -> {
            SegundoPlano.Leitura leitura = segundoPlano.ler();
            List<String> nomes = new ArrayList<>();
            if (leitura.disponivel()) {
                for (String pacote : leitura.pacotes) {
                    nomes.add(segundoPlano.nome(pacote));
                }
            }
            handler.post(() -> mostrarSegundoPlano(leitura.disponivel(), nomes));
        });
    }

    private void mostrarSegundoPlano(boolean disponivel, List<String> nomes) {
        if (isDestroyed()) {
            return;
        }
        if (!disponivel) {
            segundoPlanoValor.setText(R.string.indisponivel);
            listaSegundoPlano.setText("");
            Aviso.mostrar(this, getString(R.string.sem_acesso_segundo_plano));
            return;
        }
        segundoPlanoValor.setText(String.valueOf(nomes.size()));
        listaSegundoPlano.setText(TextUtils.join("\n", nomes));
    }

    /**
     * No máximo uma vez por minuto. O botão não é desabilitado: isso tiraria o foco do
     * controle remoto dele.
     */
    private void otimizar() {
        if (otimizando) {
            return;
        }
        long agora = SystemClock.elapsedRealtime();
        long passou = agora - preferencias.ultimaOtimizacao();
        // passou < 0 quando o aparelho reiniciou desde a última vez.
        if (passou >= 0 && passou < INTERVALO_MINIMO_MS) {
            long segundos = (INTERVALO_MINIMO_MS - passou + 999) / 1000;
            Aviso.mostrar(this, getString(R.string.aguarde_otimizar, (int) segundos));
            return;
        }
        preferencias.registrarOtimizacao(agora);
        otimizando = true;
        botaoOtimizar.setText(R.string.otimizando);
        fundo.execute(() -> {
            Otimizador.Resultado r = otimizador.fecharAppsEmSegundoPlano();
            handler.post(() -> mostrarResultado(r));
        });
    }

    private void mostrarResultado(Otimizador.Resultado r) {
        if (isDestroyed()) {
            return;
        }
        otimizando = false;
        botaoOtimizar.setText(R.string.otimizar_agora);
        if (!r.disponivel) {
            Aviso.mostrar(this, getString(R.string.sem_acesso_segundo_plano));
        } else if (r.encontrados == 0) {
            Aviso.mostrar(this, getString(R.string.nada_para_limpar));
        } else if (r.restantes == 0) {
            Aviso.mostrar(this, getString(R.string.launcher_otimizada));
        } else if (r.adb == AdbLocal.Status.NAO_AUTORIZADO) {
            Aviso.mostrar(this, getString(R.string.permita_depuracao));
        } else if (r.adb == AdbLocal.Status.SEM_ADB) {
            Aviso.mostrar(this, getString(R.string.sem_depuracao_rede));
        } else {
            Aviso.mostrar(this, getString(R.string.alguns_nao_fecharam));
        }
        mostrarMemoria();
        atualizarSegundoPlano();
    }
}
