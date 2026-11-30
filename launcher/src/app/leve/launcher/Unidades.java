package app.leve.launcher;

import android.content.Context;

final class Unidades {
    private Unidades() {
    }

    static int dp(Context context, float valor) {
        return Math.round(valor * context.getResources().getDisplayMetrics().density);
    }
}
