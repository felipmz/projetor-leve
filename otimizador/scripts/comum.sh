#!/usr/bin/env bash
# Funções compartilhadas pelos scripts que rodam no PC.
# Não execute diretamente: os outros scripts carregam este arquivo com "source".
#
# Variáveis de ambiente:
#   PJ_IP          IP do projetor na rede local (obrigatório). Ex.: 192.168.0.50
#   PJ_PORT        Porta do ADB pela rede (padrão: 5555)
#   PJ_BACKUP_DIR  Pasta onde ficam backups e o log de mudanças (padrão: ./backups)

set -uo pipefail

RAIZ="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BACKUP_DIR="${PJ_BACKUP_DIR:-$RAIZ/backups}"

erro() { echo "ERRO: $*" >&2; exit 1; }

exigir_adb() {
  command -v adb >/dev/null 2>&1 || erro "adb não encontrado. Instale o Android platform-tools."
}

exigir_ip() {
  [ -n "${PJ_IP:-}" ] || erro "defina o IP do projetor. Ex.: PJ_IP=192.168.0.50 bash $0"
  ALVO="${PJ_IP}:${PJ_PORT:-5555}"
}

# Conecta pela rede e garante que o adbd está como root.
conectar_root() {
  exigir_adb
  exigir_ip
  adb connect "$ALVO" >/dev/null 2>&1
  if ! adb -s "$ALVO" shell id 2>/dev/null | grep -q 'uid=0'; then
    adb -s "$ALVO" root >/dev/null 2>&1
    sleep 2
    adb connect "$ALVO" >/dev/null 2>&1
    sleep 1
  fi
  adb -s "$ALVO" shell id 2>/dev/null | grep -q 'uid=0' \
    || erro "sem root no ADB. Este método exige build userdebug (veja o README)."
}

pj_shell() { adb -s "$ALVO" shell "$@"; }

registrar() {
  mkdir -p "$BACKUP_DIR"
  echo "$(date '+%F %T')  $*" >>"$BACKUP_DIR/mudancas.log"
}
