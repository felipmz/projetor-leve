package app.leve.launcher;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.provider.Settings;

/** Abre telas de outros apps sem animação, com as Configurações como plano B. */
final class Navegacao {
    private Navegacao() {
    }

    static boolean abrir(Activity origem, Intent intent) {
        try {
            origem.startActivity(intent);
            origem.overridePendingTransition(0, 0);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }

    static void abrirConfiguracao(Activity origem, String acao) {
        if (!abrir(origem, new Intent(acao))) {
            abrir(origem, new Intent(Settings.ACTION_SETTINGS));
        }
    }
}
