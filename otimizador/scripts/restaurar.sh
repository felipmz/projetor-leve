#!/usr/bin/env bash
# Desfaz as mudanças registradas em backups/mudancas.log, da mais nova para a mais antiga,
# usando o comando "desfazer:" de cada linha. Pede confirmação antes.
# Uso: PJ_IP=<ip> bash scripts/restaurar.sh
source "$(dirname "$0")/comum.sh"

log="$BACKUP_DIR/mudancas.log"
[ -r "$log" ] || erro "sem log de mudanças em $log"

comandos="$(grep -o 'desfazer: .*' "$log" | sed 's/^desfazer: //' | tac)"
[ -n "$comandos" ] || erro "nada para desfazer em $log"

echo "Vou rodar, nesta ordem:"
echo "$comandos" | sed 's/^/  /'
grep -q 'reverter:' "$log" && echo "Atenção: itens marcados \"reverter:\" (ex.: apps apagados) precisam ser refeitos à mão."
read -r -p "Digite SIM para continuar: " resposta
[ "$resposta" = "SIM" ] || erro "cancelado"

cd "$RAIZ" || erro "pasta do projeto não encontrada"
while IFS= read -r comando; do
  echo ">> $comando"
  bash -c "$comando" || echo "   (falhou; siga com os próximos e confira depois)"
done <<<"$comandos"
registrar "RESTAURAR executado"
