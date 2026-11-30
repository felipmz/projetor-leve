#!/usr/bin/env bash
# Mede o desempenho do projetor (linha de base): boot, RAM, CPU, temperatura,
# armazenamento, apps que iniciam no boot, compilação e Wi-Fi.
# Só lê o aparelho. Rode antes e depois de cada lote de mudanças para comparar.
# Uso: PJ_IP=<ip> bash scripts/diagnostico.sh
source "$(dirname "$0")/comum.sh"

conectar_root
mkdir -p "$BACKUP_DIR"
saida="$BACKUP_DIR/diagnostico-$(date +%Y%m%d-%H%M%S).txt"

pj_shell sh -s <"$RAIZ/scripts/no-projetor/diagnostico.sh" >"$saida" 2>&1 \
  || erro "falha no diagnóstico; veja $saida"

echo "Diagnóstico salvo em $saida ($(wc -l <"$saida") linhas)"
echo "Atenção: o arquivo contém dados do aparelho e da rede (MAC, nome do Wi-Fi). Não publique."
