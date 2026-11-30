#!/system/bin/sh
# Retrato do estado do projetor (só leitura). Chamado por backup-estado.sh.
secao() { printf '\n===== %s\n' "$1"; }

secao "DATA"
date

secao "PROPRIEDADES (getprop)"
getprop

secao "APPS: TODOS COM CAMINHO"
pm list packages -f

secao "APPS: DESATIVADOS"
pm list packages -d

secao "APPS: DE TERCEIROS"
pm list packages -3

secao "TELA INICIAL (HOME) ATUAL"
cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME

secao "CONFIGURAÇÕES GLOBAL"
settings list global

secao "CONFIGURAÇÕES SECURE"
settings list secure

secao "CONFIGURAÇÕES SYSTEM"
settings list system

secao "PARTIÇÕES"
ls -l /dev/block/by-name/ 2>/dev/null
cat /proc/partitions

secao "DNS PRIVADO"
echo "modo=$(settings get global private_dns_mode) servidor=$(settings get global private_dns_specifier)"

secao "CPU: REGULADOR POR NÚCLEO"
for cpu in /sys/devices/system/cpu/cpu[0-9]*; do
  [ -r "$cpu/cpufreq/scaling_governor" ] && echo "$(basename "$cpu") $(cat "$cpu/cpufreq/scaling_governor")"
done

secao "COMPILAÇÃO DOS APPS (modo de cada pacote, para desfazer com compile --reset)"
dumpsys package dexopt | grep -E '^  \[|status='

secao "PORTAS ABERTAS"
netstat -tlnp 2>/dev/null

secao "FIM"
