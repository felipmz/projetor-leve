#!/usr/bin/env bash
# Compila e assina o APK só com o Android SDK (sem Gradle).
# Uso: bash build.sh            (SDK em $ANDROID_HOME ou ~/Android/Sdk)
# Saída: build/leve-launcher.apk
set -euo pipefail

SDK="${ANDROID_HOME:-$HOME/Android/Sdk}"
PLATAFORMA="${PLATAFORMA:-android-32}"
BUILD_TOOLS="${BUILD_TOOLS:-35.0.0}"
VERSAO_CODIGO="${VERSAO_CODIGO:-2}"
VERSAO_NOME="${VERSAO_NOME:-1.0.0}"

RAIZ="$(cd "$(dirname "$0")" && pwd)"
SAIDA="$RAIZ/build"
CHAVE="${CHAVE:-$RAIZ/chave-debug.keystore}"
FERRAMENTAS="$SDK/build-tools/$BUILD_TOOLS"
ANDROID_JAR="$SDK/platforms/$PLATAFORMA/android.jar"

falhar() { echo "Erro: $*" >&2; exit 1; }

[ -f "$ANDROID_JAR" ] || falhar "plataforma não encontrada em $ANDROID_JAR"
[ -x "$FERRAMENTAS/aapt2" ] || falhar "build-tools não encontrado em $FERRAMENTAS"

rm -rf "$SAIDA"
mkdir -p "$SAIDA/gen" "$SAIDA/classes"

echo "1/5 Recursos"
"$FERRAMENTAS/aapt2" compile --dir "$RAIZ/res" -o "$SAIDA/res.zip"
"$FERRAMENTAS/aapt2" link -I "$ANDROID_JAR" \
    --manifest "$RAIZ/AndroidManifest.xml" \
    --min-sdk-version 32 --target-sdk-version 32 \
    --version-code "$VERSAO_CODIGO" --version-name "$VERSAO_NOME" \
    --java "$SAIDA/gen" -o "$SAIDA/sem-codigo.apk" "$SAIDA/res.zip"

echo "2/5 Java"
find "$RAIZ/src" "$SAIDA/gen" -name '*.java' > "$SAIDA/fontes.txt"
javac --release 8 -Xlint:-options -encoding UTF-8 \
    -classpath "$ANDROID_JAR" -d "$SAIDA/classes" @"$SAIDA/fontes.txt"

echo "3/5 Dex"
find "$SAIDA/classes" -name '*.class' > "$SAIDA/classes.txt"
"$FERRAMENTAS/d8" --release --min-api 32 --lib "$ANDROID_JAR" \
    --output "$SAIDA" @"$SAIDA/classes.txt"

echo "4/5 Empacotar"
cp "$SAIDA/sem-codigo.apk" "$SAIDA/sem-assinatura.apk"
(cd "$SAIDA" && zip -q sem-assinatura.apk classes.dex)
"$FERRAMENTAS/zipalign" -f 4 "$SAIDA/sem-assinatura.apk" "$SAIDA/alinhado.apk"

echo "5/5 Assinar"
if [ ! -f "$CHAVE" ]; then
    keytool -genkeypair -keystore "$CHAVE" -storepass android -keypass android \
        -alias debug -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Debug" >/dev/null
fi
"$FERRAMENTAS/apksigner" sign --ks "$CHAVE" --ks-pass pass:android \
    --out "$SAIDA/leve-launcher.apk" "$SAIDA/alinhado.apk"

echo "Pronto: $SAIDA/leve-launcher.apk ($(du -h "$SAIDA/leve-launcher.apk" | cut -f1))"
