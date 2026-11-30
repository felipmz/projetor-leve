#!/usr/bin/env bash
# Cria o par de chaves SSH do PC para a ponte com o Termux do projetor.
# A chave privada fica só em acesso/pc/chave/ (fora do git). A pública vai para o projetor.
# Uso: bash acesso/pc/criar-chave.sh
source "$(dirname "$0")/comum.sh"

command -v ssh-keygen >/dev/null 2>&1 || erro "ssh-keygen não encontrado. Instale o cliente OpenSSH."

if [ -f "$CHAVE" ]; then
  echo "A chave já existe: $CHAVE"
else
  mkdir -p "$PASTA_CHAVE"
  chmod 700 "$PASTA_CHAVE"
  ssh-keygen -t ed25519 -N '' -C 'projetor-lan' -f "$CHAVE" >/dev/null
  echo "Chave criada: $CHAVE"
fi
echo "Chave pública (é esta que vai para o projetor):"
cat "$CHAVE.pub"
