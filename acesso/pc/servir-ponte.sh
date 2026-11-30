#!/usr/bin/env bash
# Serve, pela rede local, uma página com o comando que liga o SSH no Termux do projetor.
# No projetor: abra o navegador em http://<IP_DO_PC>:8000, copie o comando e cole no Termux.
# Nada vai para a internet, e a chave privada nunca sai do PC (a página só tem a pública).
# Uso: bash acesso/pc/servir-ponte.sh        (Ctrl+C para parar)
source "$(dirname "$0")/comum.sh"

PORTA_HTTP="${PJ_HTTP_PORT:-8000}"
MODELO="$PASTA_PC/pagina.html"

exigir_chave
command -v python3 >/dev/null 2>&1 || erro "python3 não encontrado."

pasta_servida="$(mktemp -d)"
trap 'rm -rf "$pasta_servida"' EXIT

chave_publica="$(cat "$CHAVE.pub")"
sed "s|__CHAVE_PUBLICA__|$chave_publica|" "$MODELO" >"$pasta_servida/index.html"
cp "$CHAVE.pub" "$pasta_servida/projetor_ssh.pub"
cp "$PASTA_PC/../termux/ligar-ssh.sh" "$PASTA_PC/../termux/diagnostico.sh" "$pasta_servida/"

ips_do_pc="$(hostname -I 2>/dev/null | tr ' ' '\n' | grep -v ':' | grep -v '^$')"
if [ -n "$ips_do_pc" ]; then
  echo "No navegador do projetor, abra um destes endereços:"
  for ip in $ips_do_pc; do echo "  http://$ip:$PORTA_HTTP"; done
else
  echo "No navegador do projetor, abra http://<IP_DO_PC>:$PORTA_HTTP (veja o IP do PC com: ip addr)"
fi
echo "Ctrl+C para parar."
python3 -m http.server "$PORTA_HTTP" --directory "$pasta_servida"
