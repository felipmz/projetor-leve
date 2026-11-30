#!/usr/bin/env bash
# Desativa, reativa ou consulta apps do projetor, de forma reversível.
# Toda mudança vai para backups/mudancas.log com o comando que a desfaz.
#
# Uso:
#   PJ_IP=<ip> bash scripts/apps.sh off    <pacote...>   desativa (pm disable-user)
#   PJ_IP=<ip> bash scripts/apps.sh on     <pacote...>   reativa  (pm enable)
#   PJ_IP=<ip> bash scripts/apps.sh status <pacote...>   mostra o estado
#   PJ_IP=<ip> bash scripts/apps.sh buscar <termo>       lista pacotes com o termo
source "$(dirname "$0")/comum.sh"

# Pacotes que, desativados, podem travar o aparelho. O script se recusa a mexer.
PROTEGIDOS="android com.android.systemui com.android.settings com.android.shell
com.android.packageinstaller com.google.android.packageinstaller
com.android.permissioncontroller com.google.android.permissioncontroller
com.android.phone com.android.providers.settings"

uso() { erro "uso: bash scripts/apps.sh off|on|status|buscar <pacote...>"; }

protegido() { printf '%s\n' $PROTEGIDOS | grep -qx "$1"; }

estado() {
  if pj_shell pm list packages -d | grep -qx "package:$1"; then
    echo "DESATIVADO"
  elif pj_shell pm list packages | grep -qx "package:$1"; then
    echo "ativo"
  else
    echo "não instalado"
  fi
}

desativar() {
  if protegido "$1"; then
    echo "$1: protegido, ignorado (desativar pode travar o aparelho)"
    return
  fi
  echo "$1: $(pj_shell pm disable-user --user 0 "$1" 2>&1)"
  registrar "OFF $1 | desfazer: bash scripts/apps.sh on $1"
}

reativar() {
  echo "$1: $(pj_shell pm enable "$1" 2>&1)"
  registrar "ON  $1"
}

acao="${1:-}"
shift || true
[ $# -ge 1 ] || uso

conectar_root
case "$acao" in
  off)    for p in "$@"; do desativar "$p"; done ;;
  on)     for p in "$@"; do reativar "$p"; done ;;
  status) for p in "$@"; do printf '%-45s %s\n' "$p" "$(estado "$p")"; done ;;
  buscar) pj_shell pm list packages | sed 's/^package://' | grep -i "$1" || echo "(nenhum pacote com '$1')" ;;
  *)      uso ;;
esac
