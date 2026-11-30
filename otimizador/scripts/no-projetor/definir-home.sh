#!/system/bin/sh
# Define qual app é a tela inicial (HOME). Reversível: rode de novo com o pacote antigo.
# Uso: definir-home.sh [pacote]   (padrão: Projectivy Launcher)
# O backup de estado guarda o HOME original, na seção "TELA INICIAL (HOME) ATUAL".
pacote="${1:-com.spocky.projengmenu}"

home_atual() {
  cmd package resolve-activity --brief -a android.intent.action.MAIN \
    -c android.intent.category.HOME | tail -1
}

echo "HOME antes: $(home_atual)"

componente=$(cmd package query-activities --components -a android.intent.action.MAIN \
  -c android.intent.category.HOME | grep -m1 -o "$pacote/[A-Za-z0-9_.]*")

if [ -z "$componente" ]; then
  echo "ERRO: $pacote não tem uma tela inicial instalada." >&2
  exit 1
fi

cmd package set-home-activity "$componente"
echo "HOME depois: $(home_atual)"
