#!/usr/bin/env bash
# Testa a conexão ADB pela rede e se dá para virar root. Não altera o projetor.
# Uso: PJ_IP=<ip> bash scripts/conectar.sh
source "$(dirname "$0")/comum.sh"

conectar_root
echo "Conectado como root em $ALVO"
echo "Modelo:  $(pj_shell getprop ro.product.model)"
echo "Chip:    $(pj_shell getprop ro.board.platform)"
echo "Android: $(pj_shell getprop ro.build.version.release)"
echo "Build:   $(pj_shell getprop ro.build.type)"
