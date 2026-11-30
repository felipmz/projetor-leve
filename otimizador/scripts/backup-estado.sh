#!/usr/bin/env bash
# Salva um retrato do estado do projetor (apps, tela inicial, configurações).
# Só lê o aparelho. Rode antes de qualquer mudança.
# Uso: PJ_IP=<ip> bash scripts/backup-estado.sh
source "$(dirname "$0")/comum.sh"

conectar_root
mkdir -p "$BACKUP_DIR"
saida="$BACKUP_DIR/estado-$(date +%Y%m%d-%H%M%S).txt"

pj_shell sh -s <"$RAIZ/scripts/no-projetor/estado.sh" >"$saida" 2>&1 \
  || erro "falha ao ler o estado; veja $saida"

echo "Estado salvo em $saida ($(wc -l <"$saida") linhas)"
echo "Atenção: o arquivo contém dados do aparelho (serial, MAC). Não publique."
