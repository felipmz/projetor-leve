package app.leve.launcher;

import android.content.Intent;
import android.graphics.drawable.Drawable;

/** Um app que pode ser aberto pela launcher. */
final class AppInfo {
    final String pacote;
    final String nome;
    final Drawable banner;
    final Drawable icone;
    /** Cor de fundo do banner gerado, para apps sem banner de TV. */
    final int cor;
    /** Cor mais marcante do app (banner ou ícone): luz de fundo do tema Cinema. */
    final int corMarcante;
    final Intent abrir;

    AppInfo(String pacote, String nome, Drawable banner, Drawable icone, int cor, int corMarcante,
            Intent abrir) {
        this.pacote = pacote;
        this.nome = nome;
        this.banner = banner;
        this.icone = icone;
        this.cor = cor;
        this.corMarcante = corMarcante;
        this.abrir = abrir;
    }
}
