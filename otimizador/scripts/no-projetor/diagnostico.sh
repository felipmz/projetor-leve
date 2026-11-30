#!/system/bin/sh
# Linha de base do desempenho (só leitura). Chamado por diagnostico.sh.
# Não abre nem fecha apps e não muda nenhuma configuração.
secao() { printf '\n===== %s\n' "$1"; }

secao "DATA E TEMPO LIGADO"
date
uptime

secao "BOOT (segundos até o sistema ficar pronto)"
bootstat -p 2>/dev/null | grep -E '^(boot_complete|absolute_boot_time)[[:space:]]'
echo "boot concluído: $(getprop sys.boot_completed)"
echo "motivos de reinício recentes: $(getprop persist.sys.boot.reason.history | tr '\n' ' ')"

secao "MEMÓRIA"
grep -E 'MemTotal|MemFree|MemAvailable|Cached|SwapTotal|SwapFree' /proc/meminfo
cat /proc/swaps
echo "--- pressão de memória:"
cat /proc/pressure/memory 2>/dev/null || echo "(sem /proc/pressure)"

secao "PROCESSOS QUE MAIS USAM MEMÓRIA (RSS em KB)"
ps -A -o RSS,NAME | sort -rn | head -25

secao "CPU EM REPOUSO (2 leituras, 3 s)"
top -b -n 2 -d 3 -m 15 | tail -22

secao "THREADS QUE MAIS USAM CPU"
top -H -b -n 1 -m 15 | tail -17

secao "CPU: REGULADOR E FREQUÊNCIAS"
for cpu in /sys/devices/system/cpu/cpu[0-9]*; do
  f="$cpu/cpufreq"
  [ -d "$f" ] || continue
  echo "$(basename "$cpu"): regulador=$(cat $f/scaling_governor) atual=$(cat $f/scaling_cur_freq) min=$(cat $f/scaling_min_freq) max=$(cat $f/scaling_max_freq)"
done
echo "disponíveis: $(cat /sys/devices/system/cpu/cpu0/cpufreq/scaling_available_frequencies 2>/dev/null)"
echo "--- tempo em cada frequência (cpu0, em 10 ms):"
cat /sys/devices/system/cpu/cpu0/cpufreq/stats/time_in_state 2>/dev/null

secao "TEMPERATURA (milésimos de °C)"
for z in /sys/class/thermal/thermal_zone*; do
  echo "$(cat $z/type): $(cat $z/temp)"
done

secao "ARMAZENAMENTO"
df -h /data /system /cache 2>/dev/null
echo "--- maiores pastas em /data (KB):"
du -sk /data/* 2>/dev/null | sort -rn | head -10
echo "--- maiores apps em /data/data (KB):"
du -sk /data/data/* 2>/dev/null | sort -rn | head -15

secao "APPS AVISADOS NO BOOT (BOOT_COMPLETED)"
cmd package query-receivers --brief -a android.intent.action.BOOT_COMPLETED | grep / | sed 's/^ *//' | cut -d/ -f1 | sort -u

secao "ESTADO DE COMPILAÇÃO (quantos pacotes em cada modo)"
dumpsys package dexopt | grep -oE 'status=[a-z-]+' | sort | uniq -c

secao "WI-FI"
dumpsys wifi | grep -m1 'mWifiInfo'
gateway=$(ip route get 1.1.1.1 | awk '/ via /{print $3; exit}')
echo "--- ping do roteador ($gateway):"
ping -c 10 -i 0.3 "$gateway" 2>&1 | tail -2
echo "--- ping da internet (1.1.1.1):"
ping -c 10 -i 0.3 1.1.1.1 2>&1 | tail -2

secao "FIM"
