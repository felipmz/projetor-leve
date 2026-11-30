package app.leve.launcher;

import android.app.Activity;
import android.app.Dialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.ResultReceiver;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Tela inicial: saudação, abas, trailers e prateleira de apps. */
public final class MainActivity extends Activity {
    private static final int LARGURA_BANNER_DP = 144;
    private static final int ALTURA_BANNER_DP = 81;
    private static final int ESPACO_DP = 12;
    private static final int ALTURA_TRAILER_DP = 150;
    private static final int LARGURA_TRAILER_DP = 267;
    private static final String PACOTE_YOUTUBE = "com.google.android.youtube.tv";
    /** Margem do ícone padrão em relação ao círculo (13 dp em 52 dp, como no estilo BotaoRedondo). */
    private static final float PROPORCAO_MARGEM_ICONE = 0.25f;
    /** Teclado: até 10 tentativas, a cada 0,3 s (cobre o teclado iniciando do zero). */
    private static final int TENTATIVAS_TECLADO = 10;
    private static final long INTERVALO_TECLADO_MS = 300;
    private static final int ESPACO_TEMA_DP = 8;

    private static final int ABA_INICIO = 0;
    private static final int ABA_APPS = 1;
    private static final int ABA_RECENTES = 2;

    /** O que a grade da aba Apps está mostrando. */
    private static final int GRADE_TODOS = 0;
    private static final int GRADE_FAVORITOS = 1;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService fundo = Executors.newSingleThreadExecutor();
    /** Só para os trailers: internet lenta não atrasa os apps. */
    private final ExecutorService rede = Executors.newSingleThreadExecutor();

    private Preferencias preferencias;
    private Recentes recentes;
    private AppRepositorio repositorio;
    private FotoPerfil fotoPerfil;
    private Trailers trailers;

    private List<AppInfo> apps = Collections.emptyList();
    private Map<String, AppInfo> appsPorPacote = Collections.emptyMap();
    private int abaAtual = ABA_INICIO;
    private int modoGrade = GRADE_TODOS;
    private boolean primeiraCarga = true;

    private TextView saudacao;
    private ImageView botaoPerfil;
    private TextView abaInicio;
    private TextView abaApps;
    private TextView abaRecentes;
    private View conteudoInicio;
    private View conteudoApps;
    private EditText busca;
    private GridView gradeApps;
    private GridView gradeRecentes;
    /** Só no tema Cinema; null nos outros. */
    private LuzAmbiente luz;
    private HorizontalScrollView rolagemTrailers;
    private LinearLayout listaTrailers;
    private HorizontalScrollView rolagemPrateleira;
    private LinearLayout prateleira;
    private GradeAdapter adapterApps;
    private GradeAdapter adapterRecentes;

    private final BroadcastReceiver pacotesMudaram = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            carregarApps();
        }
    };

    @Override
    protected void onCreate(Bundle estado) {
        Tema.aplicar(this);
        super.onCreate(estado);
        setContentView(R.layout.activity_main);
        preferencias = new Preferencias(this);
        recentes = new Recentes(this, preferencias);
        repositorio = new AppRepositorio(getPackageManager(), getPackageName());
        fotoPerfil = new FotoPerfil(this);
        trailers = new Trailers(this);
        ligarViews();
        configurarAcoes();
        ligarLuzAmbiente();
        registrarMudancasDePacotes();
        mostrarAba(ABA_INICIO);
        carregarApps();
        mostrarTrailersGuardados();
    }

    @Override
    protected void onResume() {
        super.onResume();
        mostrarSaudacao();
        mostrarFotoEm(botaoPerfil);
        atualizarRecentes();
        atualizarTrailers();
        if (luz != null) {
            luz.retomar();
        }
    }

    @Override
    protected void onPause() {
        if (luz != null) {
            luz.pausar();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        unregisterReceiver(pacotesMudaram);
        fundo.shutdownNow();
        rede.shutdownNow();
        super.onDestroy();
    }

    /** Voltar leva para o Início; a tela inicial nunca se fecha. */
    @Override
    public void onBackPressed() {
        if (abaAtual != ABA_INICIO) {
            mostrarAba(ABA_INICIO);
            abaInicio.requestFocus();
        }
    }

    private void ligarViews() {
        saudacao = findViewById(R.id.saudacao);
        botaoPerfil = findViewById(R.id.botao_perfil);
        abaInicio = findViewById(R.id.aba_inicio);
        abaApps = findViewById(R.id.aba_apps);
        abaRecentes = findViewById(R.id.aba_recentes);
        conteudoInicio = findViewById(R.id.conteudo_inicio);
        conteudoApps = findViewById(R.id.conteudo_apps);
        busca = findViewById(R.id.busca);
        gradeApps = findViewById(R.id.grade_apps);
        gradeRecentes = findViewById(R.id.grade_recentes);
        rolagemTrailers = findViewById(R.id.rolagem_trailers);
        listaTrailers = findViewById(R.id.lista_trailers);
        prateleira = findViewById(R.id.prateleira);
        rolagemPrateleira = (HorizontalScrollView) prateleira.getParent();
        adapterApps = new GradeAdapter(this);
        adapterRecentes = new GradeAdapter(this);
        gradeApps.setAdapter(adapterApps);
        gradeRecentes.setAdapter(adapterRecentes);
    }

    private void configurarAcoes() {
        abaInicio.setOnClickListener(v -> mostrarAba(ABA_INICIO));
        abaApps.setOnClickListener(v -> mostrarGrade(GRADE_TODOS, false));
        abaRecentes.setOnClickListener(v -> mostrarAba(ABA_RECENTES));
        // ACTION_SETTINGS abre as configurações do fabricante quando ele as registra (caso do projetor).
        findViewById(R.id.botao_config).setOnClickListener(v ->
                Navegacao.abrirConfiguracao(this, Settings.ACTION_SETTINGS));
        findViewById(R.id.botao_busca).setOnClickListener(v -> mostrarGrade(GRADE_TODOS, true));
        botaoPerfil.setOnClickListener(v -> editarPerfil());
        gradeApps.setOnItemClickListener((pai, v, posicao, id) -> tocarNaGrade(adapterApps.app(posicao)));
        gradeRecentes.setOnItemClickListener((pai, v, posicao, id) ->
                abrir(adapterRecentes.app(posicao)));
        busca.setOnEditorActionListener((v, acao, evento) -> {
            esconderTeclado(busca);
            gradeApps.requestFocus();
            return true;
        });
        busca.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int inicio, int qtd, int depois) {
            }

            @Override
            public void onTextChanged(CharSequence s, int inicio, int antes, int qtd) {
            }

            @Override
            public void afterTextChanged(Editable texto) {
                if (modoGrade == GRADE_TODOS) {
                    adapterApps.definir(filtrar(texto.toString()));
                }
            }
        });
    }

    private void registrarMudancasDePacotes() {
        IntentFilter filtro = new IntentFilter();
        filtro.addAction(Intent.ACTION_PACKAGE_ADDED);
        filtro.addAction(Intent.ACTION_PACKAGE_REMOVED);
        filtro.addAction(Intent.ACTION_PACKAGE_CHANGED);
        filtro.addDataScheme("package");
        registerReceiver(pacotesMudaram, filtro);
    }

    private void carregarApps() {
        fundo.execute(() -> {
            List<AppInfo> lista = repositorio.carregar();
            handler.post(() -> aplicarApps(lista));
        });
    }

    private void aplicarApps(List<AppInfo> lista) {
        if (isDestroyed()) {
            return;
        }
        apps = lista;
        Map<String, AppInfo> mapa = new HashMap<>();
        for (AppInfo app : lista) {
            mapa.put(app.pacote, app);
        }
        appsPorPacote = mapa;
        preencherPrateleira();
        atualizarRecentes();
        atualizarGrade();
        if (primeiraCarga && prateleira.getChildCount() > 0) {
            prateleira.getChildAt(0).requestFocus();
            primeiraCarga = false;
        }
    }

    private void mostrarAba(int aba) {
        abaAtual = aba;
        abaInicio.setSelected(aba == ABA_INICIO);
        abaApps.setSelected(aba == ABA_APPS);
        abaRecentes.setSelected(aba == ABA_RECENTES);
        conteudoInicio.setVisibility(aba == ABA_INICIO ? View.VISIBLE : View.GONE);
        conteudoApps.setVisibility(aba == ABA_APPS ? View.VISIBLE : View.GONE);
        gradeRecentes.setVisibility(aba == ABA_RECENTES ? View.VISIBLE : View.GONE);
        if (aba != ABA_APPS) {
            busca.setVisibility(View.GONE);
            busca.setText("");
        }
        if (aba == ABA_RECENTES) {
            gradeRecentes.requestFocus();
        }
    }

    /** Aba Apps em um dos modos: todos (com ou sem busca) ou edição dos favoritos. */
    private void mostrarGrade(int modo, boolean comBusca) {
        modoGrade = modo;
        mostrarAba(ABA_APPS);
        busca.setVisibility(comBusca ? View.VISIBLE : View.GONE);
        atualizarGrade();
        // A grade lembra a última posição; ao entrar, o foco começa sempre no primeiro app.
        gradeApps.setSelection(0);
        if (comBusca) {
            busca.requestFocus();
        } else {
            gradeApps.requestFocus();
        }
    }

    private void atualizarGrade() {
        if (modoGrade == GRADE_FAVORITOS) {
            adapterApps.definir(apps, new HashSet<>(preferencias.favoritos()));
        } else {
            adapterApps.definir(filtrar(busca.getText().toString()));
        }
    }

    /** Na edição de favoritos, OK marca ou desmarca; fora dela, abre o app. */
    private void tocarNaGrade(AppInfo app) {
        if (modoGrade != GRADE_FAVORITOS) {
            abrir(app);
            return;
        }
        if (preferencias.favoritos().contains(app.pacote)) {
            preferencias.removerFavorito(app.pacote);
        } else if (!preferencias.adicionarFavorito(app.pacote)) {
            Aviso.mostrar(this, getString(R.string.limite_favoritos, Preferencias.MAX_FAVORITOS));
            return;
        }
        atualizarGrade();
        preencherPrateleira();
    }

    /** Nome escolhido no perfil; sem ele, o nome do aparelho definido no sistema. */
    private String nomeNaSaudacao() {
        String nome = preferencias.nome();
        return nome.isEmpty() ? nomeDoSistema() : nome;
    }

    private String nomeDoSistema() {
        String nome = Settings.Global.getString(getContentResolver(), Settings.Global.DEVICE_NAME);
        return nome == null ? "" : nome.trim();
    }

    private void mostrarSaudacao() {
        String nome = nomeNaSaudacao();
        saudacao.setText(nome.isEmpty() ? getString(R.string.ola) : getString(R.string.ola_nome, nome));
    }

    private void atualizarRecentes() {
        fundo.execute(() -> {
            List<String> pacotes = recentes.pacotes();
            handler.post(() -> mostrarRecentes(pacotes));
        });
    }

    private void mostrarRecentes(List<String> pacotes) {
        if (isDestroyed()) {
            return;
        }
        adapterRecentes.definir(paraApps(pacotes));
    }

    /** Favoritos primeiro, na ordem em que foram marcados; depois os outros apps. */
    private List<AppInfo> ordemDaPrateleira() {
        List<AppInfo> ordem = paraApps(preferencias.favoritos());
        for (AppInfo app : apps) {
            if (!ordem.contains(app)) {
                ordem.add(app);
            }
        }
        return ordem;
    }

    private void preencherPrateleira() {
        prateleira.removeAllViews();
        int altura = Unidades.dp(this, ALTURA_BANNER_DP);
        for (AppInfo app : ordemDaPrateleira()) {
            TileApp tile = new TileApp(this, altura, true);
            tile.mostrar(app);
            tile.setOnClickListener(v -> abrir(app));
            tile.setOnFocusChangeListener((v, focado) -> {
                if (focado) {
                    centralizar(rolagemPrateleira, v);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    Unidades.dp(this, LARGURA_BANNER_DP), altura);
            lp.setMarginEnd(Unidades.dp(this, ESPACO_DP));
            prateleira.addView(tile, lp);
        }
    }

    /** Tema Cinema: o fundo ganha a cor do app focado, em qualquer lugar da tela (grades inclusive). */
    private void ligarLuzAmbiente() {
        if (!Tema.temLuzAmbiente(this)) {
            return;
        }
        luz = LuzAmbiente.instalar(this);
        getWindow().getDecorView().getViewTreeObserver().addOnGlobalFocusChangeListener((antes, agora) -> {
            if (agora instanceof TileApp && ((TileApp) agora).app() != null) {
                luz.mostrarCor(((TileApp) agora).app().corMarcante);
            }
        });
        RealceNaGrade.ligar(gradeApps, luz);
        RealceNaGrade.ligar(gradeRecentes, luz);
    }

    /** Rola sem animação até o bloco focado ficar inteiro e no centro, nunca cortado na borda. */
    private static void centralizar(HorizontalScrollView rolagem, View tile) {
        int destino = tile.getLeft() - (rolagem.getWidth() - tile.getWidth()) / 2;
        rolagem.scrollTo(Math.max(0, destino), 0);
    }

    /** Mostra logo a última lista guardada, sem esperar a internet. */
    private void mostrarTrailersGuardados() {
        rede.execute(() -> {
            List<Trailers.Trailer> lista = trailers.guardados();
            handler.post(() -> mostrarTrailers(lista));
        });
    }

    /** Baixa a lista de novo só quando a guardada venceu; senão não usa a rede. */
    private void atualizarTrailers() {
        rede.execute(() -> {
            List<Trailers.Trailer> lista = trailers.atualizarSeVencido();
            if (lista != null) {
                handler.post(() -> mostrarTrailers(lista));
            }
        });
    }

    private void mostrarTrailers(List<Trailers.Trailer> lista) {
        // Não refaz a fileira com o dono navegando nela; a lista nova entra na próxima vez.
        if (isDestroyed() || lista.isEmpty() || listaTrailers.hasFocus()) {
            return;
        }
        listaTrailers.removeAllViews();
        List<TileTrailer> tiles = new ArrayList<>();
        for (Trailers.Trailer trailer : lista) {
            TileTrailer tile = new TileTrailer(this, trailer);
            tile.setOnClickListener(v -> abrirTrailer(trailer));
            tile.setOnFocusChangeListener((v, focado) -> {
                if (focado) {
                    centralizar(rolagemTrailers, v);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    Unidades.dp(this, LARGURA_TRAILER_DP), Unidades.dp(this, ALTURA_TRAILER_DP));
            lp.setMarginEnd(Unidades.dp(this, ESPACO_DP));
            listaTrailers.addView(tile, lp);
            tiles.add(tile);
        }
        carregarCapas(lista, tiles);
    }

    private void carregarCapas(List<Trailers.Trailer> lista, List<TileTrailer> tiles) {
        rede.execute(() -> {
            for (int i = 0; i < lista.size(); i++) {
                Bitmap capa = trailers.capa(lista.get(i));
                TileTrailer tile = tiles.get(i);
                if (capa != null) {
                    handler.post(() -> tile.mostrarCapa(capa));
                }
            }
        });
    }

    /** Abre no YouTube do aparelho; sem ele, em qualquer app que abra o endereço. */
    private void abrirTrailer(Trailers.Trailer trailer) {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(trailer.endereco()));
        if (!Navegacao.abrir(this, new Intent(intent).setPackage(PACOTE_YOUTUBE))
                && !Navegacao.abrir(this, intent)) {
            Aviso.mostrar(this, getString(R.string.trailer_nao_abriu));
        }
    }

    /**
     * Perfil: foto (trocar ou remover) e nome. O nome não tem botão Salvar, porque com o
     * teclado aberto o controle não alcança botões; o Enter do teclado salva.
     */
    private void editarPerfil() {
        Dialog dialogo = new Dialog(this);
        dialogo.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialogo.setContentView(R.layout.dialogo_perfil);
        dialogo.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        // O foco começa nos botões da foto: o teclado só abre se o dono entrar no campo do nome.
        dialogo.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        configurarFotoNoPerfil(dialogo);
        configurarNomeNoPerfil(dialogo);
        configurarTemaNoPerfil(dialogo);
        configurarTelaInicialNoPerfil(dialogo);
        dialogo.findViewById(R.id.botao_favoritos).setOnClickListener(v -> {
            dialogo.dismiss();
            mostrarGrade(GRADE_FAVORITOS, false);
        });
        dialogo.findViewById(R.id.botao_sistema_interno).setOnClickListener(v -> {
            dialogo.dismiss();
            Navegacao.abrir(this, new Intent(this, OtimizacaoActivity.class));
        });
        dialogo.findViewById(R.id.botao_acoes_sistema).setOnClickListener(v -> {
            dialogo.dismiss();
            mostrarAcoesDoSistema();
        });
        dialogo.show();
    }

    private void configurarFotoNoPerfil(Dialog dialogo) {
        ImageView fotoAtual = dialogo.findViewById(R.id.foto_atual);
        View trocar = dialogo.findViewById(R.id.botao_trocar_foto);
        View remover = dialogo.findViewById(R.id.botao_remover_foto);
        mostrarFotoEm(fotoAtual);
        remover.setVisibility(fotoPerfil.existe() ? View.VISIBLE : View.GONE);
        trocar.setOnClickListener(v -> {
            dialogo.dismiss();
            Navegacao.abrir(this, new Intent(this, EscolherFotoActivity.class));
        });
        remover.setOnClickListener(v -> {
            fotoPerfil.remover();
            mostrarFotoEm(fotoAtual);
            mostrarFotoEm(botaoPerfil);
            remover.setVisibility(View.GONE);
            trocar.requestFocus();
        });
        trocar.requestFocus();
    }

    private void configurarNomeNoPerfil(Dialog dialogo) {
        View moldura = dialogo.findViewById(R.id.moldura_nome);
        CampoTexto campo = dialogo.findViewById(R.id.campo_nome);
        campo.setText(preferencias.nome());
        // Campo vazio volta a usar o nome do aparelho, que aparece como dica.
        if (!nomeDoSistema().isEmpty()) {
            campo.setHint(nomeDoSistema());
        }
        campo.setShowSoftInputOnFocus(false);
        // O clique (OK) acontece ao soltar a tecla: o teclado abre sem receber um "soltar"
        // sem "apertar", que trava o teclado deste aparelho.
        moldura.setOnClickListener(v -> comecarDigitacao(campo));
        campo.aoVoltar(() -> terminarDigitacao(moldura, campo));
        campo.setOnEditorActionListener((v, acao, evento) -> {
            boolean enter = acao == EditorInfo.IME_ACTION_DONE || acao == EditorInfo.IME_NULL;
            if (enter) {
                preferencias.salvarNome(campo.getText().toString());
                mostrarSaudacao();
                terminarDigitacao(moldura, campo);
                dialogo.dismiss();
            }
            return enter;
        });
    }

    /** Liga o campo ao teclado só agora; antes disso o foco fica na moldura. */
    private void comecarDigitacao(EditText campo) {
        campo.setFocusable(true);
        campo.setFocusableInTouchMode(true);
        campo.requestFocus();
        campo.setCursorVisible(true);
        campo.setSelection(campo.length());
        // Acorda o teclado: depois de reiniciar ele pode ainda não estar ligado a esta tela.
        getSystemService(InputMethodManager.class).restartInput(campo);
        mostrarTeclado(campo, TENTATIVAS_TECLADO);
    }

    /**
     * Pede o teclado e confere se abriu; se não (teclado ainda iniciando), tenta de novo em
     * instantes, enquanto o campo estiver em digitação.
     */
    private void mostrarTeclado(EditText campo, int tentativas) {
        Runnable tentarDeNovo = () -> {
            if (tentativas > 1 && campo.isCursorVisible()) {
                handler.postDelayed(() -> mostrarTeclado(campo, tentativas - 1), INTERVALO_TECLADO_MS);
            }
        };
        boolean pedidoAceito = getSystemService(InputMethodManager.class).showSoftInput(campo, 0,
                new ResultReceiver(handler) {
                    @Override
                    protected void onReceiveResult(int resultado, Bundle dados) {
                        boolean aberto = resultado == InputMethodManager.RESULT_SHOWN
                                || resultado == InputMethodManager.RESULT_UNCHANGED_SHOWN;
                        if (!aberto) {
                            tentarDeNovo.run();
                        }
                    }
                });
        if (!pedidoAceito) {
            tentarDeNovo.run();
        }
    }

    /** Fecha o teclado, desliga o campo (o teclado não recebe mais teclas) e volta à moldura. */
    private void terminarDigitacao(View moldura, EditText campo) {
        esconderTeclado(campo);
        campo.setCursorVisible(false);
        campo.setFocusable(false);
        moldura.requestFocus();
    }

    /** Um botão por tema, no estilo das abas; o atual aparece marcado. */
    private void configurarTemaNoPerfil(Dialog dialogo) {
        LinearLayout lista = dialogo.findViewById(R.id.lista_temas);
        Tema atual = preferencias.tema();
        for (Tema tema : Tema.values()) {
            TextView opcao = new TextView(this, null, 0, R.style.Aba);
            opcao.setText(tema.nome);
            opcao.setSelected(tema == atual);
            opcao.setOnClickListener(v -> trocarTema(dialogo, tema));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Unidades.dp(this, ESPACO_TEMA_DP));
            lista.addView(opcao, lp);
        }
    }

    /**
     * Chave da tela inicial: mostra o estado real do sistema. A troca roda em segundo plano
     * (ADB); ao voltar para a original, ela já abre, e a Leve fica como app.
     */
    private void configurarTelaInicialNoPerfil(Dialog dialogo) {
        Switch chave = dialogo.findViewById(R.id.chave_tela_inicial);
        TelaInicial telaInicial = new TelaInicial(getPackageManager(), getPackageName(), preferencias,
                new AdbLocal(getFilesDir()));
        chave.setChecked(telaInicial.ehPadrao());
        ouvirChaveDaTelaInicial(dialogo, chave, telaInicial);
    }

    private void ouvirChaveDaTelaInicial(Dialog dialogo, Switch chave, TelaInicial telaInicial) {
        chave.setOnCheckedChangeListener((botao, ligada) -> {
            chave.setEnabled(false);
            fundo.execute(() -> {
                AdbLocal.Status status = ligada ? telaInicial.usarLeve() : telaInicial.restaurarOriginal();
                boolean ehPadrao = telaInicial.ehPadrao();
                runOnUiThread(() -> {
                    chave.setEnabled(true);
                    if (ehPadrao == ligada) {
                        trocouTelaInicial(dialogo, ligada);
                    } else {
                        Aviso.mostrar(this, getString(motivoDaFalhaNoAdb(status, R.string.tela_inicial_nao_trocou)));
                        // Volta a chave ao estado real sem disparar outra troca.
                        chave.setOnCheckedChangeListener(null);
                        chave.setChecked(ehPadrao);
                        ouvirChaveDaTelaInicial(dialogo, chave, telaInicial);
                    }
                });
            });
        });
    }

    private void trocouTelaInicial(Dialog dialogo, boolean leve) {
        Aviso.mostrar(this, getString(leve ? R.string.leve_eh_tela_inicial : R.string.tela_original_de_volta));
        if (!leve) {
            dialogo.dismiss();
            startActivity(TelaInicial.intencaoHome().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }
    }

    /** Mensagem para o ADB local que não executou; {@code padrao} quando o motivo é outro. */
    private static int motivoDaFalhaNoAdb(AdbLocal.Status status, int padrao) {
        if (status == AdbLocal.Status.NAO_AUTORIZADO) {
            return R.string.permita_depuracao;
        }
        if (status == AdbLocal.Status.SEM_ADB) {
            return R.string.sem_depuracao_rede;
        }
        return padrao;
    }

    /**
     * Reiniciar, desligar ou cancelar, em botões redondos; o foco começa em Cancelar. Um app
     * comum não pode desligar o aparelho, então a ordem vai pelo ADB local, com o reinício
     * direto do sistema ({@code reboot}): grava os dados no disco e reinicia sem esperar cada
     * serviço do Android encerrar. O desligamento completo ({@code svc power}) travou este
     * projetor esperando algum serviço do fabricante. Desligar = espera, como o botão de energia
     * do controle: o desligamento total ({@code reboot -p}) não deixa o controle ligar de novo.
     */
    private void mostrarAcoesDoSistema() {
        Dialog dialogo = new Dialog(this);
        dialogo.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialogo.setContentView(R.layout.dialogo_acoes_sistema);
        dialogo.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        dialogo.findViewById(R.id.botao_reiniciar).setOnClickListener(v ->
                executarAcaoDoSistema(dialogo, "reboot", R.string.reiniciando));
        dialogo.findViewById(R.id.botao_desligar).setOnClickListener(v ->
                executarAcaoDoSistema(dialogo, "input keyevent KEYCODE_SLEEP", R.string.desligando));
        View cancelar = dialogo.findViewById(R.id.botao_cancelar);
        cancelar.setOnClickListener(v -> dialogo.dismiss());
        cancelar.requestFocus();
        dialogo.show();
    }

    private void executarAcaoDoSistema(Dialog dialogo, String comando, int aviso) {
        dialogo.dismiss();
        Aviso.mostrar(this, getString(aviso));
        fundo.execute(() -> {
            AdbLocal.Status status = new AdbLocal(getFilesDir()).executar(comando);
            if (status != AdbLocal.Status.OK) {
                runOnUiThread(() -> Aviso.mostrar(this,
                        getString(motivoDaFalhaNoAdb(status, R.string.acao_nao_executou))));
            }
        });
    }

    /** A tela é recriada para redesenhar tudo com as cores do novo tema. */
    private void trocarTema(Dialog dialogo, Tema tema) {
        dialogo.dismiss();
        if (tema != preferencias.tema()) {
            preferencias.salvarTema(tema);
            recreate();
        }
    }

    /** Foto de perfil no círculo; sem foto, o ícone padrão. */
    private void mostrarFotoEm(ImageView alvo) {
        Bitmap foto = fotoPerfil.carregar();
        alvo.setClipToOutline(true);
        if (foto == null) {
            int margem = Math.round(alvo.getLayoutParams().width * PROPORCAO_MARGEM_ICONE);
            alvo.setPadding(margem, margem, margem, margem);
            alvo.setScaleType(ImageView.ScaleType.FIT_CENTER);
            alvo.setImageResource(R.drawable.ic_perfil);
        } else {
            alvo.setPadding(0, 0, 0, 0);
            alvo.setScaleType(ImageView.ScaleType.CENTER_CROP);
            alvo.setImageBitmap(foto);
        }
    }

    private void esconderTeclado(View campo) {
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(campo.getWindowToken(), 0);
    }

    private void abrir(AppInfo app) {
        if (app == null) {
            return;
        }
        if (Navegacao.abrir(this, app.abrir)) {
            preferencias.registrarAbertura(app.pacote);
        } else {
            Aviso.mostrar(this, getString(R.string.app_nao_abriu, app.nome));
        }
    }

    private List<AppInfo> filtrar(String termo) {
        String procurado = termo.trim().toLowerCase(Locale.ROOT);
        if (procurado.isEmpty()) {
            return apps;
        }
        List<AppInfo> encontrados = new ArrayList<>();
        for (AppInfo app : apps) {
            if (app.nome.toLowerCase(Locale.ROOT).contains(procurado)) {
                encontrados.add(app);
            }
        }
        return encontrados;
    }

    private List<AppInfo> paraApps(List<String> pacotes) {
        List<AppInfo> lista = new ArrayList<>();
        for (String pacote : pacotes) {
            AppInfo app = appsPorPacote.get(pacote);
            if (app != null) {
                lista.add(app);
            }
        }
        return lista;
    }
}
