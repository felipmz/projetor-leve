#!/data/data/com.termux/files/usr/bin/sh
# Liga um servidor SSH no Termux para o PC fazer o diagnóstico sem digitar no controle remoto.
# Rodar no Termux, com este script e o projetor_ssh.pub num pendrive:
#   sh /storage/*-*/ligar-ssh.sh
#
# Não altera o Android: instala o openssh dentro do Termux (espaço do app), autoriza a
# chave pública do PC e inicia o sshd na porta 8022.
# Para desligar depois: pkill sshd   (desinstalar o Termux remove tudo).

set -e

PASTA="$(dirname "$0")"

achar_chave_publica() {
  for arquivo in "$PASTA/projetor_ssh.pub" "$HOME/projetor_ssh.pub" /storage/*-*/projetor_ssh.pub; do
    if [ -f "$arquivo" ]; then
      echo "$arquivo"
      return 0
    fi
  done
  return 1
}

echo "== 1/4  Instalando o openssh (precisa de internet no projetor)..."
pkg install -y openssh

echo "== 2/4  Autorizando a chave do PC..."
chave="$(achar_chave_publica)" || {
  echo "ERRO: projetor_ssh.pub não encontrado (ponha no pendrive, ao lado deste script)." >&2
  exit 1
}
mkdir -p "$HOME/.ssh"
chmod 700 "$HOME/.ssh"
grep -qsxF "$(cat "$chave")" "$HOME/.ssh/authorized_keys" || cat "$chave" >>"$HOME/.ssh/authorized_keys"
chmod 600 "$HOME/.ssh/authorized_keys"

echo "== 3/4  Iniciando o servidor SSH..."
pkill sshd 2>/dev/null || true
sshd

echo "== 4/4  Pronto. Dados para o PC conectar:"
echo "   usuário: $(whoami)"
echo "   porta:   8022"
echo "   IP(s):"
ip -4 addr show 2>/dev/null | grep 'inet ' | grep -v '127.0.0.1' || true
echo "Deixe o Termux aberto."
