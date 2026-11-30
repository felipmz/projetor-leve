# Diário do projeto

Registro de cada passo, decisão e resultado, na ordem em que aconteceram.
Dados do aparelho e da rede (IP, MAC, serial, Wi-Fi) aparecem só como placeholders, por exemplo `<IP_DO_PROJETOR>`.

## Missão

1. **Primeiro: backup fácil de restaurar, sempre.** Nenhuma otimização antes de existir backup.
2. **Segundo: otimizar o aparelho ao máximo.**

## Regras de segurança

- Backup do estado original antes de qualquer mudança.
- Uma mudança por vez, cada uma com o comando que a desfaz registrado.
- Desativar apps em vez de desinstalar. A parte de sistema não é alterada.
- Nunca desativar: `android`, `com.android.systemui`, `com.android.settings`, o instalador de pacotes e o controlador de permissões.

---

## 1. Pesquisa e plano

### Como outras pessoas fazem

- Ativam a depuração (Configurações → Sobre → 7 cliques em "Build" → Opções do desenvolvedor → depuração ADB em rede).
- Conectam com `adb connect <IP_DO_PROJETOR>:5555`.
- Salvam o estado original (`pm list packages`, `pm list packages -d`, configurações, tela inicial).
- Desativam com `pm disable-user --user 0 <pacote>` e revertem com `pm enable <pacote>`, sem root.
- Instalam uma tela inicial leve **antes** de desativar a original, para a tela não ficar preta.
- Reduzem as animações (`window_animation_scale`, `transition_animation_scale`, `animator_duration_scale`).
- Desligam o ADB em rede no final: a porta 5555 dá acesso total a quem estiver na rede.

Projetos de referência: CleanYourTV, tv-detox, android-tv-debloat-toolkit e UAD-ng (lista de pacotes classificados por risco).

Riscos relatados: aparelhos presos no logo depois de desativar pacotes essenciais; atualizações de firmware que reativam pacotes; poucas medições independentes de ganho.

### Decisão: método sem regravar firmware

- **Escolhido:** ADB por rede, desativando apps em lotes pequenos, cada lote reversível.
- **Descartado:** regravar firmware. Exige identificar a placa exata e conseguir o firmware do modelo; em aparelhos chineses o mesmo nome comercial esconde placas diferentes, e o risco de inutilizar o aparelho é alto.

### Plano de backup em camadas

| Camada | O que guarda | Como volta |
|---|---|---|
| 1. Retrato do sistema | Apps ativos e desativados, tela inicial, configurações, propriedades | Reativar com `apps.sh on` |
| 2. Partições críticas | Imagens `.img` com SHA-256 | Modo de gravação Rockchip (último caso) |
| 3. Log de mudanças | Cada comando aplicado, ao lado do que o desfaz | Desfazer do último para o primeiro |
| 4. Último recurso | Reset de fábrica pelo menu | Reativa tudo, já que nada do sistema é apagado |

## 2. Primeira conexão: um ADB falso

### Achar o IP

Configurações → Sobre → **Estado**: mostra o IP (`192.168.x.x`), além de MAC, Bluetooth e número de série, que não devem ser publicados. O IP pode mudar quando o roteador reinicia (DHCP).

### Conexão

```
adb connect <IP_DO_PROJETOR>:5555 && adb devices -l
```

O aparelho apareceu como `device`, modelo `rk3326_sgo`: chip **Rockchip RK3326**, e não Amlogic/Allwinner como na maioria dos guias.

### O shell não se comporta como um Android de verdade

Todos os comandos "rodaram", mas as respostas eram incoerentes:

- `pm list packages` devolvia **os mesmos 4 pacotes** para qualquer filtro, um deles `com.android.phone` (sem sentido num projetor).
- `getprop` vazio, `settings list` devolvendo só `null`.
- `/proc/cpuinfo` mostrando **1 núcleo de um chip Qualcomm de celular (MSM8998)**.
- `ps` com 3 processos; `df`, `wm`, `cmd` inexistentes; `dumpsys` sem serviços.
- `echo conta=$((6*7))` não devolveu nada (um shell real imprimiria `conta=42`).
- `adb pull /system/build.prop` travou sem copiar nada.
- O pedido "Permitir depuração?" nunca apareceu na tela.

Teste de desempate: `ip neigh show <IP_DO_PROJETOR>` mostrou o mesmo MAC da tela "Estado". Era o projetor mesmo.

Conclusão: **quem responde na porta 5555 não é o ADB real do Android**, e sim outro serviço do aparelho que imita o protocolo com respostas prontas. Nada podia ser alterado por esse canal, e os dados dele não servem como backup.

> Ponto de atenção para quem tiver o mesmo modelo: o projetor deixa um serviço na porta 5555 aberto na rede sem que o usuário tenha ligado nada.

## 3. Procurando o Android real

### Modo desenvolvedor não ativa

Os 7 cliques em "Número da versão" não fazem nada: a tela "Sobre o dispositivo" é do fabricante (carregar log, versão, capacidade, restaurar padrão de fábrica), não a do Android.

### Activity Launcher

App de código aberto que abre telas escondidas do Android.

- Origem: F-Droid oficial (`de.szalkowski.activitylauncher`, versão 2.4.1, licença ISC).
- Instalação por pendrive, abrindo o APK pelo gerenciador de arquivos. **O fabricante não bloqueia apps instalados por pendrive.**
- Na lista de apps de sistema existe `com.android.shell`: há um Android real por baixo do ADB falso.
- As Opções do desenvolvedor não apareceram na lista dele.

### Leitura pelo Termux

O Termux (terminal de código aberto) já estava instalado e passou a ser usado só para leitura:

| Propriedade | Valor | Significado |
|---|---|---|
| `ro.board.platform` | `rk3326` | O chip real é Rockchip RK3326 (o ADB falso dizia Qualcomm). |
| `init.svc.adbd` | `stopped` | **O ADB verdadeiro estava desligado.** |
| `service.adb.tcp.port` | `-1` | ADB por rede desativado no Android. |
| `persist.adb.wifi.guid` | `adb-<SERIAL>-<id>` | A "Depuração sem fio" já foi ativada alguma vez (provavelmente na fábrica). |
| `sys.rkadb.root` | `0` | Propriedade da Rockchip: ADB sem root. |

O Termux roda como **app comum** (uid `u0_aXXX`): lê o sistema, mas não desativa apps nem liga o ADB (falta `WRITE_SECURE_SETTINGS`). Ele serve para diagnóstico; quem otimiza é o ADB real.

### Mapa de estratégias

| # | Estratégia | Dá acesso a | Risco |
|---|---|---|---|
| 1 | Ponte SSH pelo Termux (openssh, porta 8022) | o PC faz o diagnóstico sem digitar no controle | baixo |
| 2 | Abrir Opções do desenvolvedor por intent (`am start`) | ligar o ADB com poucos cliques | baixo |
| 3 | Depuração sem fio (Android 11+) | ADB por rede após parear | baixo |
| 4 | `settings put global adb_enabled 1` | ligar ADB direto (falha por permissão) | baixo |
| 5 | Modo Rockchip Maskrom/Loader por USB | backup completo do firmware | alto |
| 6 | Root (Magisk) depois da #5 | otimização profunda | alto |

### Ponte SSH (diagnóstico)

Para não digitar com o controle remoto: no Termux, `pkg install openssh`, chave pública do PC em `~/.ssh/authorized_keys` e `sshd` (porta 8022). A entrega do script de configuração foi feita por um servidor HTTP local no PC (`python3 -m http.server`), aberto no navegador do projetor. A chave privada nunca sai do PC.

Percalços: `toybox wget` não existe no Android (trocado por `pkg install curl`); o usuário do Termux (`u0_aXXX`) foi descoberto por varredura.

O diagnóstico pela ponte revelou: build **`userdebug`** (`ro.debuggable=1`), placa "Rockchip rk3326 ai voice assistant evb", Android 12, 989 MB de RAM (`low_ram=true`), 32 bits. E também **dezenas de conexões de saída** para IPs aleatórios e vários serviços ouvindo (7070/7071/11022/11101-11104): suspeita de propaganda ou telemetria no firmware.

## 4. Root pela rede

Como o build é `userdebug`, o ADB vem com root:

1. `am start -a android.settings.APPLICATION_DEVELOPMENT_SETTINGS` (pela ponte SSH) abriu as Opções do desenvolvedor, escondidas do menu.
2. Pelo controle: ligar "Opções de programador" e a depuração ADB pela rede.
3. `adb connect <IP_DO_PROJETOR>:5555` → `adb root` → **`uid=0(root)`**. Persiste ao reiniciar.

A partir daqui a ponte SSH virou reserva: tudo passou a ser feito pelo ADB.

## 5. Backup

Antes de qualquer mudança: retrato do estado (`scripts/backup-estado.sh`) e imagens das partições críticas com SHA-256 (`scripts/backup-particoes.sh`): boot, recovery, uboot, trust, vbmeta, dtbo, logo, cust, baseparameter, security, misc e a partição `backup` (372 MB). `super` (2,4 GB) e `userdata` ficaram de fora.

## 6. Otimização (reversível)

Maiores consumidores de rede e RAM (pelo `netstat` como root):

- `com.rockchip.itvbox`: dezenas de conexões a IPs aleatórios (propaganda/IPTV).
- `com.aispeech.tvui`: assistente de voz, muitas conexões.
- `com.bozee.usbdisplay`: espelhamento de tela, ouve várias portas.

Desativados com `scripts/apps.sh off`, um lote por vez, conferindo a tela depois de cada um:

- **Lote 1:** `com.rockchip.itvbox` → tudo normal.
- **Lote 2:** `com.sszztxr.app`, `com.sszztxr.oott`, `com.oranth.accessibility` (acessibilidade suspeita) → tudo normal.
- **Lote 3:** `com.aispeech.tvui` → tudo normal.
- **Mantidos de propósito:** `com.bozee.usbdisplay` (espelhamento, usado pelo dono) e `com.google.android.gms` (pesado, mas arriscado).

### Ajustes de desempenho

- **Animações em 0** (`scripts/no-projetor/animacoes.sh`): transições instantâneas, persiste ao reiniciar. O launcher do fabricante tem animações próprias que ignoram esse ajuste.
- **`am kill-all`** (`scripts/no-projetor/limpar-ram.sh`): libera RAM na hora.
- **Limite de processos em segundo plano:** mantido no padrão de propósito. O cache de apps parados usa RAM que sobraria, e o sistema o esvazia sozinho sob pressão.

### Resultado medido (`scripts/no-projetor/medir.sh`)

| Métrica | Início | Após debloat | Após ajustes |
|---|---|---|---|
| RAM livre | 13 MB | 55 MB | 64 MB |
| RAM disponível | 301 MB | 518 MB | 539 MB |
| Apps rodando | não medido | 41 | 38 |

RAM livre ~5x maior, disponível +79%, e os dois maiores geradores de conexão desligados.

## 7. Nova tela inicial

O launcher do fabricante é travado e cheio de fileiras de recomendação. Solução: trocar de launcher.

- Escolhido: **Projectivy Launcher** (`com.spocky.projengmenu`), instalado pela Play Store do projetor (`scripts/no-projetor/abrir-loja.sh`).
- Definido como HOME com `scripts/no-projetor/definir-home.sh` (`cmd package set-home-activity`) → Success.
- Reverter: `definir-home.sh com.shzhtxcz.txbox.launcher`.

## 8. Launcher própria: Leve

O Projectivy continuou como tela inicial depois de reiniciar, mas foi desinstalado: a ideia passou
a ser uma tela inicial feita sob medida para um aparelho de 1 GB.

- Java puro, só o framework do Android: sem bibliotecas, sem animações e sem serviço residente.
- Build sem Gradle (`launcher/build.sh`: aapt2 + javac + d8 + apksigner). O `build-tools` 34
  quebra com classes do JDK 21 (erro no `d8`); o 35 resolve.
- Medido no projetor: abre a frio em 1,26 s (`am start -W`) e usa 41 MB (PSS).
- `/proc` é montado com `hidepid=2`: um app comum não vê os outros processos. Para listar e
  fechar o que está em segundo plano, a launcher usa `dumpsys activity lru` (permissão `DUMP`,
  liberada pelo script de instalação) e o ADB local do próprio aparelho (`127.0.0.1:5555`).
- Temas Claro, Escuro e Cinema; fileira de trailers lida do feed público de cada canal do YouTube
  (sem chave nem login), porque o YouTube do aparelho não publica "continuar assistindo" para
  outras launchers.

Detalhes de uso: [launcher/README.md](../launcher/README.md).

## 9. Otimização do sistema

Com a launcher pronta, a otimização foi feita em rodadas, cada uma medida e com o desfazer
registrado no log.

### Linha de base

Script novo de diagnóstico (só leitura): boot, RAM, CPU, temperatura, armazenamento, Wi-Fi,
apps que sobem no boot e compilação de cada app. Achados principais:

- `com.rockchip.itvbox` tinha voltado sozinho: ~10% de CPU parado e conexões com servidores
  externos.
- Apps de teste de fábrica (`com.rockchip.devicetest`, `com.shzhtxcz.txcz.test`) subiam no boot.
- 67 de 72 apps sem nenhuma compilação antecipada (só "verify").
- Uma thread do kernel do motor de foco gasta ~10% de um núcleo o tempo todo. É hardware de
  imagem: registrada, não mexida.

### Um agente do fabricante reativava os apps

Os apps desativados voltavam depois de reiniciar. Causa: `com.shzhtxcz.txbox`, um agente com uid
de sistema e permissões para instalar, desinstalar, reativar componentes, mudar configurações
seguras e reiniciar, ou seja, gerenciamento remoto. Com ele desativado, os apps ficaram
desativados após reiniciar, com Bluetooth, Wi-Fi e internet funcionando. Com a Leve funcionando
como tela inicial, o launcher do fabricante também foi desativado.

### Ajustes

- Receptores de boot desligados em apps que não precisam subir sozinhos.
- DNS privado com bloqueio de anúncios (`dns.adguard-dns.com`): sites de anúncio bloqueados,
  YouTube e Google funcionando.
- `pm trim-caches`: 1 GB a mais livre.
- Compilação `speed` nos apps mais usados e `speed-profile` nos grandes (Google Play Services,
  Play Store).
- Corte extra de apps sem uso num projetor (alertas de celular, câmera, papel de parede etc.).

### Resultado

Parado na tela inicial, ~10 minutos depois de ligar: RAM em uso 50% → 47%, zRAM 102 → 32 MB,
CPU ocupada em repouso ~28% → ~12%, temperatura 53,7 → 50,3 °C, armazenamento livre
1,7 → 2,7 GB e apps que sobem ao ligar 25 → 15. Método e tabela completa:
[otimizador/RELATORIO-OTIMIZACAO.md](../otimizador/RELATORIO-OTIMIZACAO.md).

## Próximos passos

1. Backup completo pelo modo Rockchip Maskrom/Loader por USB (`rkdeveloptool`), documentando
   como restaurar.
2. Proteger o ADB pela rede: neste firmware ele não pede autorização, então qualquer aparelho na
   rede tem root.
