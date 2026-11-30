package app.leve.launcher;

import java.util.Locale;

/** Números no formato brasileiro (vírgula decimal). */
final class Formatador {
    private static final Locale PT_BR = new Locale("pt", "BR");
    private static final double MB = 1024.0 * 1024;
    private static final double GB = MB * 1024;

    private Formatador() {
    }

    static String tamanho(long bytes) {
        if (bytes >= GB) {
            return String.format(PT_BR, "%.1f GB", bytes / GB);
        }
        return String.format(PT_BR, "%.0f MB", bytes / MB);
    }

    static String temperatura(float celsius) {
        return String.format(PT_BR, "%.0f °C", celsius);
    }
}
