#!/usr/bin/env bash
# Roda comandos no projetor pela ponte SSH do Termux.
# Uso:
#   PJ_IP=<ip> bash acesso/pc/ssh.sh                     testa a conexão
#   PJ_IP=<ip> bash acesso/pc/ssh.sh 'comando'           roda um comando
#   PJ_IP=<ip> bash acesso/pc/ssh.sh -f script.sh        roda um script local inteiro
source "$(dirname "$0")/comum.sh"

TESTE='echo CONECTOU; id; getprop ro.board.platform; getprop ro.build.version.release; getprop ro.build.type'

exigir_ip
exigir_chave
usuario="$(usuario_termux)" || exit 1

if [ "${1:-}" = "-f" ]; then
  script="${2:-}"
  [ -r "$script" ] || erro "script não encontrado: $script"
  ssh_projetor "$usuario" 'sh -s' <"$script"
else
  ssh_projetor "$usuario" "${1:-$TESTE}"
fi
