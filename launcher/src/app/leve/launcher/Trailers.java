package app.leve.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Xml;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Um trailer por empresa, o mais visto entre os vídeos recentes do canal oficial no YouTube,
 * pelo feed público (sem chave nem login). Empresa sem trailer novo mantém o último. A lista e
 * as capas ficam guardadas no aparelho: a rede só é usada a cada {@link #VALIDADE_MS}, e sem
 * internet aparece a última lista baixada.
 */
final class Trailers {
    /**
     * Um canal por empresa: estúdios de cinema e serviços de streaming no Brasil. O feed traz só
     * os 15 vídeos mais recentes de cada um. Filmes da DC saem pela Warner; Marvel e Star Wars,
     * pela Disney.
     */
    private static final String[] CANAIS = {
            "UC9NXpIA01HVRhYgcEbs80Nw", // Sony Pictures Brasil
            "UCEOVI4AmQE01FDKNFunkV2w", // Warner Bros. Pictures Brasil
            "UCgqD3GdUEfupsdY1kmFLIrw", // Paramount Brasil
            "UCP6nJ-Elnfnpjv6HQRsv1Cw", // Walt Disney Studios BR
            "UC_IRYSp4auq7hKLvziWVH6w", // Pixar
            "UC_976xMxPgzIa290Hqtk-9g", // Walt Disney Animation Studios
            "UCc1l5mTmAv2GC_PXrBpqyKQ", // Netflix Brasil
            "UCuNjvqjTzw9LcD9PVpTVWRA", // Prime Video Brasil
            "UCR7ZwQz60rW9dK59Dirdc8w", // HBO Max Brasil
            "UCApaSzvP6jM9rfs8UbcqD1g", // Disney+ Brasil
            "UCAnCxJ1Weh2pUAKJW0bro0Q", // Paramount+ Brasil
            "UCDiJeuOsv766JDMAlpbSMHg", // Globoplay
    };
    /** Trailers de jogo e afins, que os canais também publicam. */
    private static final String[] FORA = {"dlc", "gameplay", "game", "jogo"};
    private static final String FEED = "https://www.youtube.com/feeds/videos.xml?channel_id=";
    /** Capa de 320x180, a menor do YouTube em 16:9 (~15 KB). */
    private static final String CAPA = "https://i.ytimg.com/vi/%s/mqdefault.jpg";
    private static final String VIDEO = "https://www.youtube.com/watch?v=";
    private static final long VALIDADE_MS = 6L * 60 * 60 * 1000;
    private static final int TEMPO_LIMITE_MS = 8000;
    private static final String PASTA = "trailers";
    private static final String ARQUIVO_LISTA = "lista.json";

    /** Um trailer: canal, id do vídeo, nome do filme, data (ISO 8601, ordena como texto) e visualizações. */
    static final class Trailer {
        final String canal;
        final String id;
        final String filme;
        final String publicado;
        final long visualizacoes;
        final boolean dublado;

        Trailer(String canal, String id, String filme, String publicado, long visualizacoes, boolean dublado) {
            this.canal = canal;
            this.id = id;
            this.filme = filme;
            this.publicado = publicado;
            this.visualizacoes = visualizacoes;
            this.dublado = dublado;
        }

        String endereco() {
            return VIDEO + id;
        }
    }

    private final File pasta;

    Trailers(Context context) {
        pasta = new File(context.getFilesDir(), PASTA);
    }

    /** Lista guardada, sem rede. Vazia na primeira vez. Chamar fora da thread principal. */
    List<Trailer> guardados() {
        try {
            String json = new String(Files.readAllBytes(arquivoLista().toPath()), StandardCharsets.UTF_8);
            return deJson(new JSONArray(json));
        } catch (IOException | JSONException e) {
            return new ArrayList<>();
        }
    }

    /** Se a lista guardada passou da validade, baixa de novo. Devolve null se nada mudou. */
    List<Trailer> atualizarSeVencido() {
        if (System.currentTimeMillis() - arquivoLista().lastModified() < VALIDADE_MS) {
            return null;
        }
        List<Trailer> novos = baixarDosCanais(guardados());
        if (novos.isEmpty()) {
            return null;
        }
        salvar(novos);
        apagarCapasQueSairam(novos);
        return novos;
    }

    /** Capa do trailer, do aparelho ou baixada agora. Null sem internet e sem cópia guardada. */
    Bitmap capa(Trailer trailer) {
        File arquivo = new File(pasta, trailer.id + ".jpg");
        if (!arquivo.exists() && !baixar(String.format(Locale.ROOT, CAPA, trailer.id), arquivo)) {
            return null;
        }
        return BitmapFactory.decodeFile(arquivo.getPath());
    }

    /** O mais visto de cada canal; canal sem trailer novo (ou fora do ar) fica com o anterior. */
    private static List<Trailer> baixarDosCanais(List<Trailer> anteriores) {
        Map<String, Trailer> anteriorPorCanal = new HashMap<>();
        for (Trailer t : anteriores) {
            anteriorPorCanal.put(t.canal, t);
        }
        List<Trailer> escolhidos = new ArrayList<>();
        for (String canal : CANAIS) {
            Trailer escolhido = anteriorPorCanal.get(canal);
            try {
                Trailer maisVisto = maisVisto(lerFeed(canal, abrir(FEED + canal)));
                if (maisVisto != null) {
                    escolhido = maisVisto;
                }
            } catch (IOException | XmlPullParserException e) {
                // Canal fora do ar: fica o anterior, e os outros seguem.
            }
            if (escolhido != null) {
                escolhidos.add(escolhido);
            }
        }
        List<Trailer> lista = umPorFilme(escolhidos);
        lista.sort((a, b) -> b.publicado.compareTo(a.publicado));
        return lista;
    }

    private static Trailer maisVisto(List<Trailer> trailers) {
        Trailer maior = null;
        for (Trailer t : trailers) {
            if (maior == null || t.visualizacoes > maior.visualizacoes) {
                maior = t;
            }
        }
        return maior;
    }

    /** Mesmo filme em dois estúdios (ex.: Disney e Pixar) vira um só; fica o dublado. */
    private static List<Trailer> umPorFilme(List<Trailer> trailers) {
        Map<String, Trailer> porFilme = new LinkedHashMap<>();
        for (Trailer t : trailers) {
            String chave = t.filme.toLowerCase(Locale.ROOT);
            Trailer atual = porFilme.get(chave);
            if (atual == null || (t.dublado && !atual.dublado)) {
                porFilme.put(chave, t);
            }
        }
        return new ArrayList<>(porFilme.values());
    }

    /**
     * Lê as entradas do feed e fica só com os trailers de filme e série. O leitor do Android
     * processa namespaces: "yt:videoId" chega como "videoId" e "media:statistics" como "statistics".
     */
    private static List<Trailer> lerFeed(String canal, InputStream entrada)
            throws IOException, XmlPullParserException {
        List<Trailer> lista = new ArrayList<>();
        try (InputStream in = entrada) {
            XmlPullParser xml = Xml.newPullParser();
            xml.setInput(in, StandardCharsets.UTF_8.name());
            String id = null;
            String titulo = null;
            String publicado = null;
            long visualizacoes = 0;
            for (int evento = xml.getEventType(); evento != XmlPullParser.END_DOCUMENT; evento = xml.next()) {
                if (evento == XmlPullParser.START_TAG) {
                    String tag = xml.getName();
                    if ("entry".equals(tag)) {
                        id = titulo = publicado = null;
                        visualizacoes = 0;
                    } else if ("videoId".equals(tag)) {
                        id = xml.nextText();
                    } else if ("title".equals(tag)) {
                        titulo = xml.nextText();
                    } else if ("published".equals(tag)) {
                        publicado = xml.nextText();
                    } else if ("statistics".equals(tag)) {
                        visualizacoes = numero(xml.getAttributeValue(null, "views"));
                    }
                } else if (evento == XmlPullParser.END_TAG && "entry".equals(xml.getName())
                        && id != null && publicado != null && ehTrailer(titulo)) {
                    lista.add(new Trailer(canal, id, nomeDoFilme(titulo), publicado, visualizacoes,
                            titulo.toLowerCase(Locale.ROOT).contains("dublado")));
                }
            }
        }
        return lista;
    }

    private static boolean ehTrailer(String titulo) {
        if (titulo == null) {
            return false;
        }
        String texto = titulo.toLowerCase(Locale.ROOT);
        if (!texto.contains("trailer")) {
            return false;
        }
        for (String palavra : FORA) {
            if (texto.contains(palavra)) {
                return false;
            }
        }
        return true;
    }

    private static long numero(String texto) {
        try {
            return texto == null ? 0 : Long.parseLong(texto);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** "Duna: Parte Três | Trailer Final Dublado" vira "Duna: Parte Três". */
    private static String nomeDoFilme(String titulo) {
        String nome = titulo.split("\\s+l\\s+Trailer|\\||–", 2)[0].trim();
        return nome.isEmpty() ? titulo.trim() : nome;
    }

    private static InputStream abrir(String endereco) throws IOException {
        HttpURLConnection conexao = (HttpURLConnection) new URL(endereco).openConnection();
        conexao.setConnectTimeout(TEMPO_LIMITE_MS);
        conexao.setReadTimeout(TEMPO_LIMITE_MS);
        int resposta = conexao.getResponseCode();
        if (resposta != HttpURLConnection.HTTP_OK) {
            conexao.disconnect();
            throw new IOException("HTTP " + resposta);
        }
        return conexao.getInputStream();
    }

    /** Baixa para um arquivo temporário e só troca no fim, para nunca guardar capa pela metade. */
    private boolean baixar(String endereco, File destino) {
        File temporario = new File(pasta, destino.getName() + ".tmp");
        try {
            pasta.mkdirs();
            try (InputStream in = abrir(endereco); OutputStream out = new FileOutputStream(temporario)) {
                byte[] bloco = new byte[8192];
                for (int lidos; (lidos = in.read(bloco)) > 0; ) {
                    out.write(bloco, 0, lidos);
                }
            }
            return temporario.renameTo(destino);
        } catch (IOException e) {
            temporario.delete();
            return false;
        }
    }

    private void salvar(List<Trailer> lista) {
        try {
            pasta.mkdirs();
            Files.write(arquivoLista().toPath(), paraJson(lista).toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException | JSONException e) {
            // Sem cópia guardada, a próxima abertura baixa de novo.
        }
    }

    private void apagarCapasQueSairam(List<Trailer> atuais) {
        Set<String> manter = new HashSet<>();
        for (Trailer t : atuais) {
            manter.add(t.id + ".jpg");
        }
        File[] arquivos = pasta.listFiles((dir, nome) -> nome.endsWith(".jpg"));
        if (arquivos == null) {
            return;
        }
        for (File arquivo : arquivos) {
            if (!manter.contains(arquivo.getName())) {
                arquivo.delete();
            }
        }
    }

    private File arquivoLista() {
        return new File(pasta, ARQUIVO_LISTA);
    }

    private static JSONArray paraJson(List<Trailer> lista) throws JSONException {
        JSONArray json = new JSONArray();
        for (Trailer t : lista) {
            json.put(new JSONObject().put("canal", t.canal).put("id", t.id).put("filme", t.filme)
                    .put("publicado", t.publicado).put("visualizacoes", t.visualizacoes)
                    .put("dublado", t.dublado));
        }
        return json;
    }

    private static List<Trailer> deJson(JSONArray json) throws JSONException {
        List<Trailer> lista = new ArrayList<>();
        for (int i = 0; i < json.length(); i++) {
            JSONObject o = json.getJSONObject(i);
            lista.add(new Trailer(o.optString("canal"), o.getString("id"), o.getString("filme"),
                    o.getString("publicado"), o.optLong("visualizacoes"), o.getBoolean("dublado")));
        }
        return lista;
    }
}
