#!/usr/bin/env bash
# Copia partições críticas do projetor para imagens .img, com soma SHA-256.
# Só LÊ as partições (dd if=...), não escreve nada no aparelho.
# Uso: PJ_IP=<ip> bash scripts/backup-particoes.sh [partição...]
# Sem argumentos, copia a lista padrão abaixo (nomes de /dev/block/by-name).
# "super" e "userdata" ficam de fora: são grandes e a segunda tem dados pessoais.
source "$(dirname "$0")/comum.sh"

PADRAO="security uboot trust misc dtbo vbmeta boot recovery baseparameter logo cust backup"
particoes="${*:-$PADRAO}"

conectar_root
destino="$BACKUP_DIR/firmware-$(date +%Y%m%d-%H%M%S)"
mkdir -p "$destino"

for p in $particoes; do
  img="$destino/$p.img"
  printf '... %-14s ' "$p"
  if ! pj_shell "[ -e /dev/block/by-name/$p ]"; then
    echo "não existe neste aparelho"
    continue
  fi
  if adb -s "$ALVO" exec-out "dd if=/dev/block/by-name/$p 2>/dev/null" >"$img" && [ -s "$img" ]; then
    numfmt --to=iec "$(wc -c <"$img")"
  else
    echo "FALHOU"
    rm -f "$img"
  fi
done

( cd "$destino" && sha256sum ./*.img >SHA256SUMS.txt )
echo "Partições salvas em $destino (somas em SHA256SUMS.txt)"
