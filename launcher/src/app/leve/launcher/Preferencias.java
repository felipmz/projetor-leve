package app.leve.launcher;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Nome do usuário, favoritos e apps abertos pela launcher, salvos no aparelho. */
final class Preferencias {
    private static final String ARQUIVO = "preferencias";
    private static final String NOME = "nome";
    private static final String FAVORITOS = "favoritos";
    private static final String ABERTOS = "abertos";
    private static final String ULTIMA_OTIMIZACAO = "ultima_otimizacao";
    private static final String TEMA = "tema";
    private static final String TELA_INICIAL_ORIGINAL = "tela_inicial_original";
    private static final String SEPARADOR = ",";
    private static final int MAX_ABERTOS = 12;
    static final int MAX_FAVORITOS = 4;

    private final SharedPreferences sp;

    Preferencias(Context context) {
        sp = context.getSharedPreferences(ARQUIVO, Context.MODE_PRIVATE);
    }

    String nome() {
        return sp.getString(NOME, "");
    }

    void salvarNome(String nome) {
        sp.edit().putString(NOME, nome.trim()).apply();
    }

    List<String> favoritos() {
        return lista(FAVORITOS);
    }

    /** Devolve false quando já há {@link #MAX_FAVORITOS} favoritos. */
    boolean adicionarFavorito(String pacote) {
        List<String> favoritos = favoritos();
        if (favoritos.contains(pacote)) {
            return true;
        }
        if (favoritos.size() >= MAX_FAVORITOS) {
            return false;
        }
        favoritos.add(pacote);
        salvar(FAVORITOS, favoritos);
        return true;
    }

    void removerFavorito(String pacote) {
        List<String> favoritos = favoritos();
        if (favoritos.remove(pacote)) {
            salvar(FAVORITOS, favoritos);
        }
    }

    List<String> abertosRecentemente() {
        return lista(ABERTOS);
    }

    void registrarAbertura(String pacote) {
        List<String> abertos = abertosRecentemente();
        abertos.remove(pacote);
        abertos.add(0, pacote);
        salvar(ABERTOS, abertos.subList(0, Math.min(abertos.size(), MAX_ABERTOS)));
    }

    Tema tema() {
        String salvo = sp.getString(TEMA, Tema.CLARO.name());
        for (Tema tema : Tema.values()) {
            if (tema.name().equals(salvo)) {
                return tema;
            }
        }
        return Tema.CLARO;
    }

    void salvarTema(Tema tema) {
        sp.edit().putString(TEMA, tema.name()).apply();
    }

    /** Tela inicial de fábrica, anotada quando a Leve assume; null se nunca assumiu. */
    ComponentName telaInicialOriginal() {
        String salva = sp.getString(TELA_INICIAL_ORIGINAL, null);
        return salva == null ? null : ComponentName.unflattenFromString(salva);
    }

    void salvarTelaInicialOriginal(ComponentName tela) {
        sp.edit().putString(TELA_INICIAL_ORIGINAL, tela.flattenToString()).apply();
    }

    /** Momento da última otimização, em {@code SystemClock.elapsedRealtime()}. */
    long ultimaOtimizacao() {
        return sp.getLong(ULTIMA_OTIMIZACAO, 0);
    }

    void registrarOtimizacao(long momento) {
        sp.edit().putLong(ULTIMA_OTIMIZACAO, momento).apply();
    }

    private List<String> lista(String chave) {
        String valor = sp.getString(chave, "");
        if (valor.isEmpty()) {
            return new ArrayList<>();
        }
        return new ArrayList<>(Arrays.asList(valor.split(SEPARADOR)));
    }

    private void salvar(String chave, List<String> itens) {
        sp.edit().putString(chave, TextUtils.join(SEPARADOR, itens)).apply();
    }
}
