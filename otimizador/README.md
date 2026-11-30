# Otimizador

Scripts para deixar mais leve e rápido um projetor Android TV chinês barato, pelo ADB na rede local, **sempre com backup antes e com cada mudança reversível**.

Foi feito e testado num projetor com chip **Rockchip RK3326**, Android 12, 1 GB de RAM e build `userdebug` (modelo anunciado como `rk3326_sgo`). Em outros aparelhos Android TV a maior parte funciona igual, mas confira cada passo.

Resultado no aparelho testado:

| Métrica | Antes | Depois |
|---|---|---|
| RAM livre | 13 MB | 64 MB |
| RAM disponível | 301 MB | 539 MB |
| Apps rodando | não medido | 38 |

> **Aviso:** você mexe no seu aparelho por sua conta e risco. Os scripts só desativam apps (nada é apagado) e fazem backup antes, mas desativar o pacote errado pode deixar o aparelho preso no logo. Nesse caso, o reset de fábrica pelo menu reativa tudo.

Rode os comandos de dentro da pasta `otimizador/`.

## Requisitos

- PC com Linux ou macOS (no Windows, use o WSL) e `bash`.
- `adb` do [Android platform-tools](https://developer.android.com/tools/releases/platform-tools).
- PC e projetor na mesma rede.
- Para os scripts de otimização: **build `userdebug`** (o `adb root` funciona). O passo 2 mostra como conferir.

## Passo a passo

### 1. Ligar o ADB pela rede

1. Descubra o IP do projetor: Configurações → Sobre → **Estado** (formato `192.168.x.x`). Ele pode mudar quando o roteador reinicia.
2. Ligue as **Opções do desenvolvedor** e a **depuração ADB pela rede**.
   - Caminho normal: Configurações → Sobre → clicar 7 vezes em "Número da versão".
   - Em muitos projetores essa tela é do fabricante e os cliques não fazem nada. Nesse caso, abra a tela escondida com um destes:
     - se já tiver qualquer acesso ADB ou um terminal: `am start -a android.settings.APPLICATION_DEVELOPMENT_SETTINGS` (o mesmo de `scripts/no-projetor/abrir-dev.sh`);
     - o app [Activity Launcher](https://f-droid.org/packages/de.szalkowski.activitylauncher/) (F-Droid), instalado por pendrive.

> **Atenção:** alguns desses projetores deixam a porta 5555 aberta com um serviço que **imita** o ADB, mas não é o ADB real (respostas prontas, `getprop` vazio, CPU errada). Se `adb connect` funcionar mas os comandos derem respostas sem sentido, é isso: ligue a depuração de verdade como acima. Detalhes em [docs/DIARIO.md](../docs/DIARIO.md).

Nada disso funcionou? O guia de [acesso](../acesso/README.md) tem todas as técnicas, inclusive a ponte SSH pelo Termux para não digitar com o controle.

### 2. Conectar e conferir o root

```bash
export PJ_IP=192.168.0.50     # troque pelo IP do seu projetor
bash scripts/conectar.sh
```

Na primeira conexão o projetor pergunta "Permitir depuração?". Aceite. O script mostra modelo, chip, versão do Android e o tipo de build. Se der erro de root, o build não é `userdebug` e os passos seguintes não funcionam.

### 3. Backup (antes de qualquer mudança)

```bash
bash scripts/backup-estado.sh        # retrato de apps, tela inicial e configurações
bash scripts/backup-particoes.sh     # imagens das partições críticas + SHA-256
```

Tudo fica em `backups/`, que não vai para o git: tem serial, MAC e outros dados do seu aparelho. Guarde uma cópia fora do PC.

### 4. Desativar apps pesados (em lotes pequenos)

```bash
bash scripts/apps.sh buscar itvbox                 # acha o nome exato do pacote
bash scripts/apps.sh off com.rockchip.itvbox       # desativa
bash scripts/apps.sh status com.rockchip.itvbox    # confere
bash scripts/apps.sh on com.rockchip.itvbox        # desfaz, se precisar
```

Cada mudança fica em `backups/mudancas.log` com o comando que a desfaz. Desative um lote, use o projetor um pouco e só então siga para o próximo. O script se recusa a desativar pacotes essenciais (`android`, `systemui`, `settings`, instalador de pacotes, controlador de permissões).

Pacotes desativados no aparelho testado:

| Pacote | O que é | Observação |
|---|---|---|
| `com.rockchip.itvbox` | IPTV/propaganda | dezenas de conexões para IPs aleatórios |
| `com.aispeech.tvui` | assistente de voz | muitas conexões de rede |
| `com.sszztxr.app`, `com.sszztxr.oott` | apps do fabricante | |
| `com.oranth.accessibility` | serviço de acessibilidade suspeito | |

Mantidos de propósito: `com.bozee.usbdisplay` (espelhamento de tela) e `com.google.android.gms` (pesado, mas arriscado desligar). O launcher do fabricante (`com.shzhtxcz.txbox.launcher`) só deve ser desativado depois que outra tela inicial estiver funcionando.

### 5. Ajustes de desempenho

```bash
bash scripts/rodar.sh animacoes.sh 0     # sem animações (1 = padrão, para desfazer)
bash scripts/rodar.sh limpar-ram.sh      # libera RAM agora
bash scripts/rodar.sh medir.sh           # mede RAM e apps rodando
bash scripts/diagnostico.sh              # linha de base completa (boot, RAM, CPU, calor, Wi-Fi), só leitura
```

Ajustes reversíveis (cada um registra no log o comando que o desfaz):

```bash
bash scripts/ajustes.sh compilar speed <pacote...>        # apps abrem e rodam mais rápido (custa espaço)
bash scripts/ajustes.sh compilar speed-profile <pacote...> # versão leve, para apps grandes
bash scripts/ajustes.sh dns dns.adguard-dns.com          # bloqueio de anúncios por DNS privado
bash scripts/ajustes.sh boot-off <pacote/.Receptor>      # o app não sobe sozinho no boot
bash scripts/ajustes.sh limpar-caches                    # caches temporários (os apps refazem)
bash scripts/restaurar.sh                                # desfaz tudo do log, pede confirmação
```

### 6. Trocar a tela inicial (opcional)

O launcher do fabricante é pesado e tem fileiras de propaganda. Exemplo com o [Projectivy Launcher](https://play.google.com/store/apps/details?id=com.spocky.projengmenu):

```bash
bash scripts/rodar.sh abrir-loja.sh com.spocky.projengmenu   # abre a Play Store no projetor
# instale pelo controle e depois:
bash scripts/rodar.sh definir-home.sh com.spocky.projengmenu
```

Para voltar ao launcher original: `bash scripts/rodar.sh definir-home.sh <pacote-original>` (o nome está no backup de estado, seção "TELA INICIAL").

### 7. Ao terminar

Desligue a depuração ADB pela rede nas Opções do desenvolvedor. Com ela ligada, qualquer pessoa na sua rede tem acesso root ao projetor.

## Estrutura

```
scripts/
  comum.sh              funções compartilhadas (conexão, root, log)
  conectar.sh           testa a conexão e o root
  backup-estado.sh      retrato do estado (só leitura)
  backup-particoes.sh   imagens das partições (só leitura)
  apps.sh               desativa/reativa/consulta apps
  ajustes.sh            compilação, DNS, receptores de boot, caches (reversíveis)
  diagnostico.sh        linha de base de desempenho (só leitura)
  restaurar.sh          desfaz as mudanças registradas no log
  rodar.sh              roda um script de no-projetor/ como root
  no-projetor/          scripts que rodam dentro do projetor
../docs/DIARIO.md       histórico completo da investigação
```

Variáveis: `PJ_IP` (obrigatória), `PJ_PORT` (padrão 5555), `PJ_BACKUP_DIR` (padrão `./backups`).

## Resultados

Medido no projetor (RK3326, 1 GB de RAM), parado na tela inicial, ~10 min depois de ligar:

| Indicador | Antes | Depois |
|---|---|---|
| RAM em uso | 50% | 47% (45% sem medição) |
| zRAM em uso | 102 MB | 32 MB |
| CPU ocupada em repouso | ~28% | ~12% |
| Temperatura | 53,7 °C | 50,3 °C |
| Armazenamento livre | 1,7 GB | 2,7 GB |
| Apps que sobem ao ligar | 25 | 15 |

Detalhes, método e o que foi feito: [RELATORIO-OTIMIZACAO.md](RELATORIO-OTIMIZACAO.md).

## Situação

- Feito e medido: backup, debloat, animações, limpeza de RAM, troca de launcher.
- Confirmado: o launcher novo continua como tela inicial depois de reiniciar.
- Atenção: neste firmware, um agente do fabricante (instalador de apps com permissão de sistema) reativava apps desativados a cada boot; foi preciso desativá-lo também (ver DIARIO).
- Ideias futuras: limpar RAM com um clique no próprio projetor; backup completo pelo modo Rockchip Maskrom/Loader (USB).

## Referências

- [Universal Android Debloater (UAD-ng)](https://github.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation): lista de pacotes classificados por risco.
- [Activity Launcher](https://f-droid.org/packages/de.szalkowski.activitylauncher/) (F-Droid).

## Licença

[MIT](../LICENSE)
