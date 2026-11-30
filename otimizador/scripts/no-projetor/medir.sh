#!/system/bin/sh
# Mede RAM e quantidade de apps rodando, para comparar antes e depois.
echo "=== $(date '+%F %T')"
grep -E 'MemTotal|MemFree|MemAvailable' /proc/meminfo
echo "apps rodando: $(ps -A -o NAME | grep -c '\.')"
echo "--- maiores consumidores de memória:"
dumpsys meminfo | sed -n '/Total PSS by process/,/Total PSS by OOM/p' | head -12
