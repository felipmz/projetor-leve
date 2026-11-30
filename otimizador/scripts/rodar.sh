#!/usr/bin/env bash
# Roda um script da pasta no-projetor/ dentro do projetor, como root.
# Uso: PJ_IP=<ip> bash scripts/rodar.sh <script> [argumentos...]
# Ex.: PJ_IP=<ip> bash scripts/rodar.sh animacoes.sh 0
source "$(dirname "$0")/comum.sh"

nome="${1:-}"
[ -n "$nome" ] || erro "uso: bash scripts/rodar.sh <script> [argumentos...]"
shift

script="$RAIZ/scripts/no-projetor/$nome"
[ -r "$script" ] || erro "script não encontrado: scripts/no-projetor/$nome"

conectar_root
pj_shell sh -s "$@" <"$script"
