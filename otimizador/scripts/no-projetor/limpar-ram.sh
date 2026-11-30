#!/system/bin/sh
# Encerra apps em segundo plano para liberar RAM na hora.
# Não fecha o app em primeiro plano nem processos do sistema.
disponivel() { awk '/MemAvailable/ {printf "%d MB disponíveis", $2/1024}' /proc/meminfo; }

echo "antes:  $(disponivel)"
am kill-all
echo "depois: $(disponivel)"
