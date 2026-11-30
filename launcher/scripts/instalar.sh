#!/usr/bin/env bash
# Instala a launcher no aparelho pela rede e libera o acesso ao histórico de uso
# (apps recentes), a permissão de diagnóstico (apps em segundo plano) e a leitura de fotos (foto de perfil). Não troca a tela inicial; para isso use --home.
# Uso: PJ_IP=<ip> bash scripts/instalar.sh [--home]
set -euo pipefail

PACOTE="app.leve.launcher"
RAIZ="$(cd "$(dirname "$0")/.." && pwd)"
APK="$RAIZ/build/leve-launcher.apk"

[ -n "${PJ_IP:-}" ] || { echo "Defina PJ_IP com o IP do aparelho." >&2; exit 1; }
ALVO="$PJ_IP:${PJ_PORT:-5555}"
[ -f "$APK" ] || bash "$RAIZ/build.sh"

adb connect "$ALVO" >/dev/null
adb -s "$ALVO" install -r "$APK"
adb -s "$ALVO" shell appops set "$PACOTE" GET_USAGE_STATS allow
adb -s "$ALVO" shell pm grant "$PACOTE" android.permission.DUMP
adb -s "$ALVO" shell pm grant "$PACOTE" android.permission.READ_EXTERNAL_STORAGE

if [ "${1:-}" = "--home" ]; then
    echo "Tela inicial atual: $(adb -s "$ALVO" shell cmd package resolve-activity --brief \
        -a android.intent.action.MAIN -c android.intent.category.HOME | tail -1)"
    adb -s "$ALVO" shell cmd package set-home-activity "$PACOTE/.MainActivity"
    echo "Para voltar: adb -s $ALVO shell cmd package set-home-activity <tela inicial anterior>"
fi
