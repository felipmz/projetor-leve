#!/usr/bin/env bash
# Descobre o usuário do Termux no projetor (u0_aNNN) testando cada um com a chave SSH.
# Use quando não der para ler o "PRONTO-usuario=..." na tela. Salva o resultado em
# acesso/pc/chave/usuario.txt, que os outros scripts leem.
# Uso: PJ_IP=<ip> bash acesso/pc/achar-usuario.sh
source "$(dirname "$0")/comum.sh"

exigir_ip
exigir_chave

# Apps instalados pelo usuário costumam ficar entre u0_a100 e u0_a399: testa esses primeiro.
for numero in $(seq 100 399) $(seq 0 99) $(seq 400 999); do
  usuario="u0_a$numero"
  printf '\rtestando %s ' "$usuario"
  if ssh_projetor "$usuario" true 2>/dev/null; then
    echo
    echo "$usuario" >"$ARQ_USUARIO"
    echo "Achei: $usuario (salvo em $ARQ_USUARIO)"
    exit 0
  fi
done

echo
erro "nenhum usuário aceitou a chave. Confira se o comando da ponte rodou no Termux e se o sshd está ligado."
