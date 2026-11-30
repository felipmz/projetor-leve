#!/bin/sh
# Diagnóstico somente leitura de um aparelho Android, rodado no Termux.
# Nenhum comando aqui altera o aparelho: só lê e grava um relatório .txt.
#
# Uso (no Termux, com o script num pendrive):
#   sh /storage/*-*/diagnostico.sh
#
# O relatório é salvo ao lado do script. Se o pendrive não aceitar gravação,
# vai para a pasta do Termux no pendrive ou, em último caso, para o $HOME.
# O relatório contém dados do aparelho (serial, MAC etc.): não publicar.

PATH="$PATH:/system/bin:/system/xbin"
NOME="diagnostico-$(date +%Y%m%d-%H%M%S).txt"
LIMITE_SEGUNDOS=20

escolher_saida() {
  for pasta in "$(dirname "$0")" "$HOME/storage/external-1" "$HOME"; do
    if [ -d "$pasta" ] && touch "$pasta/$NOME" 2>/dev/null; then
      echo "$pasta/$NOME"
      return
    fi
  done
  echo "Erro: nenhuma pasta gravável encontrada." >&2
  exit 1
}

rodar() {
  titulo="$1"
  shift
  {
    echo
    echo "===== $titulo"
    echo "\$ $*"
    timeout "$LIMITE_SEGUNDOS" "$@" 2>&1
    echo "[código de saída: $?]"
  } >>"$SAIDA"
  echo "ok  $titulo"
}

coletar_sistema() {
  rodar "Kernel" uname -a
  rodar "Versão do kernel" cat /proc/version
  rodar "Propriedades" getprop
  rodar "Build.prop" cat /system/build.prop
  rodar "CPU" cat /proc/cpuinfo
  rodar "Memória" cat /proc/meminfo
  rodar "Armazenamento" df -h
  rodar "Partições" cat /proc/partitions
  rodar "Partições por nome" sh -c 'ls -l /dev/block/by-name/ /dev/block/platform/*/by-name/'
  rodar "Usuário do Termux" id
}

coletar_rede() {
  rodar "Portas TCP abertas" toybox netstat -tlnp
  rodar "Portas UDP abertas" toybox netstat -ulnp
  rodar "Tabela TCP (IPv4)" cat /proc/net/tcp
  rodar "Tabela TCP (IPv6)" cat /proc/net/tcp6
  rodar "Processos visíveis" ps -A -o USER,PID,PPID,NAME
}

coletar_apps() {
  rodar "Apps: todos" pm list packages -f
  rodar "Apps: sistema" pm list packages -s
  rodar "Apps: instalados pelo usuário" pm list packages -3
  rodar "Apps: desativados" pm list packages -d
  rodar "Pastas de apps do sistema" ls -la /system/app /system/priv-app /vendor/app /product/app /system_ext/app /system_ext/priv-app
  rodar "Tela inicial padrão" cmd package resolve-activity --brief \
    -a android.intent.action.MAIN -c android.intent.category.HOME
}

coletar_configuracoes() {
  rodar "Tela: Configurações" cmd package resolve-activity --brief \
    -a android.settings.SETTINGS
  rodar "Tela: Opções do desenvolvedor" cmd package resolve-activity --brief \
    -a android.settings.APPLICATION_DEVELOPMENT_SETTINGS
  rodar "Tela: Depuração sem fio" cmd package resolve-activity --brief \
    -a android.settings.WIRELESS_DEBUGGING_SETTINGS
  rodar "Configurações: global" settings list global
  rodar "Configurações: secure" settings list secure
  rodar "Configurações: system" settings list system
}

main() {
  SAIDA="$(escolher_saida)" || exit 1
  echo "Relatório: $SAIDA"
  coletar_sistema
  coletar_rede
  coletar_apps
  coletar_configuracoes
  echo "Pronto. Relatório salvo em: $SAIDA"
}

main
