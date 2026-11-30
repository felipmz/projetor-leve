# Acesso: como ligar o ADB (e o SSH) em projetores que escondem tudo

Projetores e TV boxes Android baratos costumam esconder as **Opções do desenvolvedor**, e alguns
deixam na porta 5555 um serviço que só **imita** o ADB. Este guia reúne as técnicas que
funcionaram num projetor Rockchip RK3326 com Android 12, na ordem em que vale tentar. Sem nada
disso, o [otimizador](../otimizador/README.md) e a [launcher](../launcher/README.md) não têm
como ser instalados pela rede.

> Tudo aqui é só leitura ou fácil de desfazer: nenhum passo regrava o firmware. Mesmo assim,
> você mexe no seu aparelho por sua conta e risco.

## Resumo rápido

| Situação | Caminho |
|---|---|
| Os 7 cliques em "Número da versão" funcionam | [Caminho 1](#caminho-1-o-jeito-normal) |
| Os cliques não fazem nada | [Caminho 2](#caminho-2-abrir-a-tela-escondida) (Activity Launcher ou Termux) |
| Android 11+ e o ADB pela rede não aparece | [Caminho 3](#caminho-3-depuração-sem-fio-android-11) |
| Digitar com o controle remoto é sofrido | [Ponte SSH](#ponte-ssh-pelo-termux) (o PC digita por você) |
| `adb connect` funciona, mas as respostas não fazem sentido | [ADB falso](#o-adb-é-de-verdade) |

## Antes de começar

**Você vai precisar de:**
- PC com Linux ou macOS (no Windows, use o WSL) e o `adb` do
  [Android platform-tools](https://developer.android.com/tools/releases/platform-tools).
- PC e projetor na mesma rede.
- Para os caminhos 2 e a ponte SSH: um pendrive.

**Achar o IP do projetor:** Configurações → Sobre → **Estado** (formato `192.168.x.x`). A mesma
tela mostra MAC, Bluetooth e número de série: não publique esses dados. O IP pode mudar quando o
roteador reinicia. Nos exemplos abaixo, troque `<IP>` pelo IP do seu projetor.

## O ADB é de verdade?

Alguns projetores deixam a porta 5555 aberta sem você ligar nada. `adb connect` funciona, o
aparelho aparece como `device`, mas quem responde **não é o ADB do Android**. Sinais:

- `adb shell pm list packages` devolve os **mesmos poucos pacotes** para qualquer filtro (até
  `com.android.phone`, sem sentido num projetor);
- `adb shell getprop` vem vazio e `adb shell settings list global` devolve `null`;
- `adb shell cat /proc/cpuinfo` mostra um chip de celular (ex.: Qualcomm MSM8998) com 1 núcleo;
- `adb shell 'echo $((6*7))'` não imprime `42`;
- o pedido "Permitir depuração?" nunca aparece na tela.

Para ter certeza de que é o mesmo aparelho: `ip neigh show <IP>` no PC deve mostrar o mesmo MAC
da tela "Estado". Se for o caso, nada feito por esse canal vale: siga os caminhos abaixo para
ligar o ADB real.

## Caminho 1: o jeito normal

Configurações → Sobre → clicar 7 vezes em **Número da versão**. Depois, em Opções do
desenvolvedor, ligue a **depuração USB** e a **depuração ADB pela rede** (o nome muda de
fabricante para fabricante). Pule para [Conectar](#conectar-e-conferir-o-root).

Em muitos projetores a tela "Sobre" é do fabricante (versão, capacidade, restaurar padrão) e os
cliques não fazem nada. Aí siga para o caminho 2.

## Caminho 2: abrir a tela escondida

A tela de Opções do desenvolvedor costuma existir, só não aparece no menu. Dá para abri-la direto.

### 2a. Activity Launcher (sem digitar nada)

1. Baixe o [Activity Launcher](https://f-droid.org/packages/de.szalkowski.activitylauncher/) do
   F-Droid no PC e copie o `.apk` para um pendrive.
2. No projetor, abra o APK pelo gerenciador de arquivos e instale. Se pedir, libere "fontes
   desconhecidas" para o gerenciador de arquivos.
3. No Activity Launcher, procure **Configurações → Opções do desenvolvedor** (ou
   `com.android.settings/.Settings$DevelopmentSettingsActivity`) e abra.

Se a tela não aparecer na lista, use o 2b.

### 2b. Termux (um comando)

1. Instale o [Termux](https://f-droid.org/packages/com.termux/) do F-Droid, pelo pendrive como
   acima. A versão da Play Store está desatualizada.
2. No Termux, digite:

   ```sh
   am start -a android.settings.APPLICATION_DEVELOPMENT_SETTINGS
   ```

   Foi assim que a tela abriu no projetor testado, mesmo escondida do menu.
3. Ligue as Opções do desenvolvedor e a depuração ADB pela rede.

> O Termux roda como app comum (`u0_aNNN`). Ele **lê** o sistema e abre telas, mas não liga o ADB
> sozinho nem desativa apps (falta a permissão `WRITE_SECURE_SETTINGS`). Por isso o objetivo é
> sempre chegar no ADB real.

Para ver o que o seu aparelho tem antes de mexer, o [`termux/diagnostico.sh`](termux/diagnostico.sh)
(só leitura) gera um relatório no próprio pendrive, incluindo se as telas de Opções do
desenvolvedor e Depuração sem fio existem:

```sh
termux-setup-storage            # só na primeira vez; aceite o acesso a arquivos
sh /storage/*-*/diagnostico.sh  # /storage/*-*/ acha o pendrive sozinho
```

O relatório tem serial e MAC do aparelho: não publique.

## Caminho 3: depuração sem fio (Android 11+)

Se as Opções do desenvolvedor abriram, mas não há "ADB pela rede", procure **Depuração sem fio**.
Ela também abre direto pelo Termux:

```sh
am start -a android.settings.WIRELESS_DEBUGGING_SETTINGS
```

Ligue, toque em **Parear dispositivo com código** e, no PC:

```bash
adb pair <IP>:<porta-de-pareamento>    # digite o código que aparece na tela
adb connect <IP>:<porta-de-conexão>    # a porta mostrada na tela da depuração sem fio
```

## Conectar e conferir o root

```bash
adb connect <IP>:5555
adb -s <IP>:5555 shell getprop ro.build.type
```

- Se aparecer "Permitir depuração?" na tela, aceite.
- Se o resultado for **`userdebug`**, o ADB pode virar root, e é isso que o otimizador usa:

  ```bash
  adb -s <IP>:5555 root
  adb connect <IP>:5555
  adb -s <IP>:5555 shell id    # deve mostrar uid=0(root)
  ```

  No projetor testado, o root pela rede continuou valendo depois de reiniciar.
- Se for `user`, não há root. A launcher funciona (instalar e definir como tela inicial não
  precisa de root); o otimizador não.

## Ponte SSH pelo Termux

Digitar comandos com o controle remoto é lento e cheio de erro. A ponte faz o PC digitar: o
Termux liga um servidor SSH (porta 8022) que só aceita a chave do seu PC. Ela não muda nada no
Android e serve para diagnóstico e para abrir telas (como no caminho 2b) até o ADB real estar
ligado. Depois disso, ela vira reserva.

Todos os comandos rodam no PC, a partir da raiz do repositório.

### 1. Criar a chave do PC

```bash
bash acesso/pc/criar-chave.sh
```

A chave privada fica só em `acesso/pc/chave/`, fora do git. Só a pública vai para o projetor.

### 2. Levar a chave para o Termux (escolha um jeito)

**Pelo navegador (sem pendrive):**

```bash
bash acesso/pc/servir-ponte.sh
```

O script mostra um endereço como `http://192.168.0.20:8000`. Abra no navegador do projetor,
toque em **Copiar comando**, cole no Termux e aperte Enter (precisa de internet no projetor para
instalar o `openssh`). No fim aparece `PRONTO-usuario=u0_aNNN`: anote o usuário. Nada sai da sua
rede local.

**Pelo pendrive:** copie `acesso/termux/ligar-ssh.sh` e `acesso/pc/chave/projetor_ssh.pub` para o
pendrive e, no Termux:

```sh
sh /storage/*-*/ligar-ssh.sh
```

### 3. Conectar

```bash
export PJ_IP=<IP>
PJ_USER=u0_aNNN bash acesso/pc/ssh.sh        # teste: mostra chip, Android e tipo de build
```

Não conseguiu ler o usuário na tela? Ele é achado por varredura (testa `u0_a0` a `u0_a999` com a
chave e salva o resultado):

```bash
bash acesso/pc/achar-usuario.sh
bash acesso/pc/ssh.sh
```

Exemplos de uso:

```bash
bash acesso/pc/ssh.sh 'am start -a android.settings.APPLICATION_DEVELOPMENT_SETTINGS'
bash acesso/pc/ssh.sh -f acesso/termux/diagnostico.sh     # roda um script inteiro
```

### Depois de reiniciar o projetor

O `sshd` para quando o projetor desliga, mas a chave continua autorizada. Abra o Termux e digite
só `sshd`. Para desligar a ponte: `pkill sshd` (desinstalar o Termux remove tudo).

## Problemas comuns

| Sintoma | Causa e solução |
|---|---|
| `adb connect` funciona, mas `pm list packages` dá sempre a mesma lista | É o [ADB falso](#o-adb-é-de-verdade). Ligue o ADB real pelos caminhos 1 a 3. |
| `adb connect` dá `Connection refused` | O ADB pela rede está desligado ou o IP mudou. Confira em Configurações → Sobre → Estado. |
| `adb root` responde `adbd cannot run as root in production builds` | O build é `user`, sem root. A launcher funciona; o otimizador não. |
| `unauthorized` no `adb devices` | Aceite o "Permitir depuração?" na tela do projetor. |
| O Termux não instala o `openssh` | O projetor está sem internet, ou o Termux é o da Play Store (instale o do F-Droid). |
| `toybox wget: not found` no Termux | O Android não traz `wget`. Use `pkg install curl` ou o caminho pelo navegador. |
| `ssh` pede senha ou dá `Permission denied (publickey)` | Usuário errado (rode `achar-usuario.sh`) ou a chave não foi colada no Termux. |
| `ssh` dá `Connection refused` | O `sshd` não está rodando: abra o Termux e digite `sshd`. |
| Os 7 cliques e o Activity Launcher não mostram as Opções do desenvolvedor | Use o Termux com `am start` (caminho 2b). |

## Mapa de estratégias

O que foi considerado no projetor testado, do mais seguro para o mais arriscado:

| # | Estratégia | O que dá | Risco | Situação |
|---|---|---|---|---|
| 1 | Ponte SSH pelo Termux | o PC faz o diagnóstico, sem digitar no controle | baixo | funcionou |
| 2 | Abrir Opções do desenvolvedor por `am start` | ligar o ADB com poucos cliques | baixo | **funcionou** |
| 3 | Depuração sem fio (Android 11+) | ADB pela rede depois de parear | baixo | alternativa |
| 4 | `settings put global adb_enabled 1` pelo Termux | ligar o ADB direto | baixo | falha: falta permissão |
| 5 | Modo Rockchip Maskrom/Loader por USB | backup completo do firmware | alto | não feito |
| 6 | Root com Magisk depois do 5 | otimização profunda | alto | não feito |

Detalhes de cada tentativa estão no [diário](../docs/DIARIO.md).

## Segurança

- Com o ADB pela rede ligado, **qualquer pessoa na sua rede** pode controlar o projetor, e num
  build `userdebug` como root. No projetor testado, o ADB nem pedia autorização. Use numa rede
  de confiança e desligue a depuração quando não precisar mais (a launcher usa o ADB local para
  o botão **Otimizar agora**; sem ele, esse botão só fecha o que o Android permite).
- A ponte SSH só aceita a sua chave. Mesmo assim, desligue com `pkill sshd` quando terminar.
- Nunca publique relatórios, backups ou prints da tela "Estado": eles têm serial, MAC e IP.
