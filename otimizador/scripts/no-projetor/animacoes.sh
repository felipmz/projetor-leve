#!/system/bin/sh
# Ajusta a velocidade das animações do Android. Persiste ao reiniciar.
# Uso: animacoes.sh [valor]
#   0   desligadas (padrão deste script, transições instantâneas)
#   0.5 reduzidas
#   1   padrão do Android (use para desfazer)
valor="${1:-0}"
CHAVES="window_animation_scale transition_animation_scale animator_duration_scale"

mostrar() {
  for chave in $CHAVES; do
    printf '  %s=%s\n' "$chave" "$(settings get global "$chave")"
  done
}

echo "antes:"
mostrar
for chave in $CHAVES; do
  settings put global "$chave" "$valor"
done
echo "depois:"
mostrar
