#!/usr/bin/env bash
# Funções compartilhadas pelos scripts da ponte SSH (rodam no PC).
# Não execute diretamente: os outros scripts carregam este arquivo com "source".
#
# Variáveis de ambiente:
#   PJ_IP        IP do projetor na rede local (obrigatório para conectar). Ex.: 192.168.0.50
#   PJ_SSH_PORT  Porta do sshd do Termux (padrão: 8022)
#   PJ_USER      Usuário do Termux (padrão: o salvo por achar-usuario.sh)

set -uo pipefail

PASTA_PC="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PASTA_CHAVE="$PASTA_PC/chave"
CHAVE="$PASTA_CHAVE/projetor_ssh"
ARQ_USUARIO="$PASTA_CHAVE/usuario.txt"
PORTA_SSH="${PJ_SSH_PORT:-8022}"

erro() { echo "ERRO: $*" >&2; exit 1; }

exigir_ip() {
  [ -n "${PJ_IP:-}" ] || erro "defina o IP do projetor. Ex.: PJ_IP=192.168.0.50 bash $0"
}

exigir_chave() {
  [ -f "$CHAVE" ] || erro "chave não encontrada. Rode antes: bash acesso/pc/criar-chave.sh"
}

usuario_termux() {
  if [ -n "${PJ_USER:-}" ]; then
    echo "$PJ_USER"
  elif [ -f "$ARQ_USUARIO" ]; then
    cat "$ARQ_USUARIO"
  else
    erro "usuário do Termux desconhecido. Rode: PJ_IP=<ip> bash acesso/pc/achar-usuario.sh"
  fi
}

# Conecta com a chave, sem senha e sem perguntas. Uso: ssh_projetor <usuario> <comando...>
ssh_projetor() {
  local usuario="$1"
  shift
  ssh -i "$CHAVE" -p "$PORTA_SSH" \
    -o StrictHostKeyChecking=accept-new -o ConnectTimeout=6 \
    -o IdentitiesOnly=yes -o PreferredAuthentications=publickey -o BatchMode=yes \
    "$usuario@$PJ_IP" "$@"
}
