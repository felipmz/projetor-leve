package app.leve.launcher;

import android.app.ActivityManager;
import android.os.Environment;
import android.os.StatFs;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.Arrays;

/** Lê dados reais do aparelho com APIs do Android e arquivos do /sys. */
final class SistemaInfo {
    private static final File ZONAS_TERMICAS = new File("/sys/class/thermal");
    private static final String[] TIPOS_PREFERIDOS = {"soc", "cpu"};
    private static final String TIPO_IGNORADO = "battery";
    private static final float MILI = 1000f;

    /** Quanto de um recurso está em uso. */
    static final class Uso {
        final long usado;
        final long total;

        Uso(long usado, long total) {
            this.usado = usado;
            this.total = total;
        }

        int percentual() {
            return total == 0 ? 0 : (int) Math.round(usado * 100.0 / total);
        }
    }

    /** Temperatura em °C e o nome do sensor de onde ela veio. */
    static final class Temperatura {
        final float celsius;
        final String sensor;

        Temperatura(float celsius, String sensor) {
            this.celsius = celsius;
            this.sensor = sensor;
        }
    }

    private final ActivityManager am;

    SistemaInfo(ActivityManager am) {
        this.am = am;
    }

    Uso memoria() {
        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(info);
        return new Uso(info.totalMem - info.availMem, info.totalMem);
    }

    Uso armazenamento() {
        StatFs fs = new StatFs(Environment.getDataDirectory().getPath());
        long total = fs.getTotalBytes();
        return new Uso(total - fs.getAvailableBytes(), total);
    }

    /** Devolve null quando nenhum sensor pode ser lido. */
    Temperatura temperatura() {
        File[] zonas = ZONAS_TERMICAS.listFiles((dir, nome) -> nome.startsWith("thermal_zone"));
        if (zonas == null) {
            return null;
        }
        Arrays.sort(zonas);
        for (String preferido : TIPOS_PREFERIDOS) {
            for (File zona : zonas) {
                String tipo = ler(new File(zona, "type"));
                if (tipo != null && tipo.contains(preferido)) {
                    Temperatura t = lerZona(zona, tipo);
                    if (t != null) {
                        return t;
                    }
                }
            }
        }
        for (File zona : zonas) {
            String tipo = ler(new File(zona, "type"));
            if (tipo != null && !tipo.contains(TIPO_IGNORADO)) {
                Temperatura t = lerZona(zona, tipo);
                if (t != null) {
                    return t;
                }
            }
        }
        return null;
    }

    private static Temperatura lerZona(File zona, String tipo) {
        String valor = ler(new File(zona, "temp"));
        if (valor == null) {
            return null;
        }
        try {
            return new Temperatura(Long.parseLong(valor) / MILI, tipo);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String ler(File arquivo) {
        try (BufferedReader leitor = new BufferedReader(new FileReader(arquivo))) {
            String linha = leitor.readLine();
            return linha == null ? null : linha.trim();
        } catch (IOException | SecurityException e) {
            return null;
        }
    }
}
