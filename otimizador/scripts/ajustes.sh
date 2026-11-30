#!/usr/bin/env bash
# Ajustes de desempenho reversíveis. Toda mudança vai para backups/mudancas.log com o
# comando que a desfaz (restaurar.sh usa esse log).
#
# Uso:
#   PJ_IP=<ip> bash scripts/ajustes.sh compilar <speed|speed-profile> <pacote...>
#   PJ_IP=<ip> bash scripts/ajustes.sh descompilar <pacote...>
#   PJ_IP=<ip> bash scripts/ajustes.sh dns <servidor>      DNS privado (ex.: dns.adguard-dns.com)
#   PJ_IP=<ip> bash scripts/ajustes.sh dns padrao          volta ao DNS do sistema
#   PJ_IP=<ip> bash scripts/ajustes.sh boot-off <pacote/.Receptor...>   não sobe no boot
#   PJ_IP=<ip> bash scripts/ajustes.sh boot-on  <pacote/.Receptor...>
#   PJ_IP=<ip> bash scripts/ajustes.sh limpar-caches       caches temporários (sem desfazer)
source "$(dirname "$0")/comum.sh"

uso() { erro "uso: veja o cabeçalho de scripts/ajustes.sh"; }

compilar() {
  local modo="$1"; shift
  case "$modo" in speed|speed-profile) ;; *) erro "modo inválido: $modo (use speed ou speed-profile)" ;; esac
  for p in "$@"; do
    echo "$p: $(pj_shell cmd package compile -m "$modo" -f "$p" 2>&1 | tail -1)"
    registrar "COMPILE $modo $p | desfazer: bash scripts/ajustes.sh descompilar $p"
  done
}

descompilar() {
  for p in "$@"; do
    echo "$p: $(pj_shell cmd package compile --reset "$p" 2>&1 | tail -1)"
    registrar "RESET $p"
  done
}

dns() {
  local antes_modo antes_servidor desfazer
  antes_modo="$(pj_shell settings get global private_dns_mode | tr -d '\r')"
  antes_servidor="$(pj_shell settings get global private_dns_specifier | tr -d '\r')"
  if [ "$antes_modo" = "hostname" ] && [ "$antes_servidor" != "null" ]; then
    desfazer="dns $antes_servidor"
  else
    desfazer="dns padrao"
  fi
  if [ "$1" = "padrao" ]; then
    pj_shell settings delete global private_dns_mode >/dev/null
    pj_shell settings delete global private_dns_specifier >/dev/null
  else
    pj_shell settings put global private_dns_specifier "$1"
    pj_shell settings put global private_dns_mode hostname
  fi
  echo "DNS privado: $(pj_shell settings get global private_dns_mode | tr -d '\r') / $(pj_shell settings get global private_dns_specifier | tr -d '\r')"
  registrar "DNS $1 | desfazer: bash scripts/ajustes.sh $desfazer"
}

receptor_de_boot() {
  local acao="$1"; shift
  for c in "$@"; do
    case "$c" in */*) ;; *) erro "componente inválido: $c (use pacote/.Receptor)" ;; esac
    if [ "$acao" = "off" ]; then
      echo "$c: $(pj_shell pm disable "$c" 2>&1)"
      registrar "BOOT-OFF $c | desfazer: bash scripts/ajustes.sh boot-on $c"
    else
      echo "$c: $(pj_shell pm enable "$c" 2>&1)"
      registrar "BOOT-ON  $c"
    fi
  done
}

limpar_caches() {
  echo "livre antes: $(pj_shell df -h /data | awk 'NR==2{print $4}')"
  pj_shell pm trim-caches 999G
  echo "livre depois: $(pj_shell df -h /data | awk 'NR==2{print $4}')"
  registrar "TRIM-CACHES (sem desfazer: só caches temporários)"
}

acao="${1:-}"
shift || true
conectar_root
case "$acao" in
  compilar)      [ $# -ge 2 ] || uso; compilar "$@" ;;
  descompilar)   [ $# -ge 1 ] || uso; descompilar "$@" ;;
  dns)           [ $# -eq 1 ] || uso; dns "$1" ;;
  boot-off)      [ $# -ge 1 ] || uso; receptor_de_boot off "$@" ;;
  boot-on)       [ $# -ge 1 ] || uso; receptor_de_boot on "$@" ;;
  limpar-caches) limpar_caches ;;
  *)             uso ;;
esac
