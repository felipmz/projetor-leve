# Projetor Leve

Deixe leve e rápido aquele projetor (ou TV box) Android chinês barato, que já sai da caixa lento,
cheio de propaganda e com o modo desenvolvedor escondido.

O projeto tem três partes, que podem ser usadas juntas ou separadas:

| Parte | O que faz |
|---|---|
| [**Acesso**](acesso/README.md) | Técnicas para ligar o ADB quando o fabricante esconde tudo: abrir as Opções do desenvolvedor escondidas, reconhecer um ADB falso e montar uma ponte SSH pelo Termux para não digitar com o controle remoto. |
| [**Otimizador**](otimizador/README.md) | Scripts pelo ADB na rede: backup antes de tudo, desativação reversível de apps pesados, DNS que bloqueia anúncios, compilação dos apps, limpeza e medição. Cada mudança registra o comando que a desfaz. |
| [**Leve** (launcher)](launcher/README.md) | Uma tela inicial de ~140 KB para aparelhos com 1 GB de RAM: sem bibliotecas, sem animações e sem serviço em segundo plano. Temas Claro, Escuro e Cinema, trailers, favoritos, recentes e uma tela de otimização com o botão **Otimizar agora**. |

## Resultado no aparelho testado

Projetor com Rockchip RK3326, Android 12, 1 GB de RAM. Medido parado na tela inicial, cerca de
10 minutos depois de ligar:

| Indicador | Antes | Depois |
|---|---|---|
| RAM em uso | 50% | 47% (45% sem a medição rodando) |
| zRAM (memória comprimida) em uso | 102 MB | 32 MB |
| CPU ocupada em repouso | ~28% | ~12% |
| Temperatura | 53,7 °C | 50,3 °C |
| Armazenamento livre | 1,7 GB | 2,7 GB |
| Apps que sobem ao ligar | 25 | 15 |

Logo no primeiro debloat, a RAM livre já tinha passado de 13 MB para 64 MB. Método e detalhes:
[relatório da otimização](otimizador/RELATORIO-OTIMIZACAO.md).

## Começo rápido

Você precisa de um PC com Linux ou macOS (no Windows, use o WSL), do `adb` do
[Android platform-tools](https://developer.android.com/tools/releases/platform-tools) e do PC e
do projetor na mesma rede.

1. **Ligue o ADB pela rede.** Se os 7 cliques em "Número da versão" não funcionarem, siga o
   [guia de acesso](acesso/README.md).
2. **Confira o root e faça o backup** (antes de qualquer mudança):

   ```bash
   cd otimizador
   export PJ_IP=192.168.0.50              # o IP do seu projetor
   bash scripts/conectar.sh               # mostra chip, Android e se o build é userdebug
   bash scripts/backup-estado.sh
   bash scripts/backup-particoes.sh
   ```

3. **Otimize, em lotes pequenos:** o [otimizador](otimizador/README.md) mostra como achar e
   desativar os apps pesados e aplicar os ajustes. Tudo se desfaz com `bash scripts/restaurar.sh`.
4. **Instale a Leve:** baixe o `leve-launcher-1.0.0.apk` na
   [página de releases](../../releases/latest) e:

   ```bash
   adb connect $PJ_IP:5555
   adb install -r leve-launcher-1.0.0.apk
   ```

   Para liberar os recentes, a lista de apps em segundo plano e a foto do perfil, e para
   defini-la como tela inicial, use o script da launcher (veja o
   [README da launcher](launcher/README.md#instalar-no-aparelho-adb-pela-rede)).

## Compatibilidade

- **Testado:** projetor anunciado como `rk3326_sgo` (Rockchip RK3326, Android 12, 1 GB de RAM,
  build `userdebug`), vendido com o launcher `com.shzhtxcz.txbox.launcher`.
- **Otimizador:** precisa de build `userdebug` (o `adb root` funciona). Em build `user`, os
  scripts de leitura funcionam, mas os de mudança não.
- **Launcher:** qualquer Android TV com API 32 ou mais nova. Não precisa de root.
- **Acesso:** as técnicas valem para a maioria dos aparelhos Android; os nomes dos pacotes e das
  telas mudam de fabricante para fabricante.

Testou em outro modelo? Abra uma issue contando o chip, a versão do Android e o que funcionou.
Isso ajuda a próxima pessoa.

## Segurança

- **Backup antes de tudo.** Os scripts só desativam apps (nada é apagado), mas desativar o
  pacote errado pode deixar o aparelho preso no logo. Nesse caso, o reset de fábrica pelo menu
  reativa tudo.
- **Com o ADB pela rede ligado, qualquer pessoa na sua rede controla o projetor**, e como root
  num build `userdebug`. Use numa rede de confiança e desligue quando não precisar.
- **Nunca publique** backups, relatórios de diagnóstico ou prints da tela "Estado": eles têm
  serial, MAC e IP do seu aparelho. Por isso a pasta `backups/` fica fora do git.
- Você mexe no seu aparelho por sua conta e risco.

## Estrutura

```
acesso/        guia e ferramentas para ligar o ADB (Activity Launcher, Termux, ponte SSH)
  pc/            scripts que rodam no PC (chave, página da ponte, achar usuário, ssh)
  termux/        scripts que rodam no Termux do projetor (ligar o SSH, diagnóstico)
otimizador/    scripts de backup, debloat, ajustes, medição e restauração
launcher/      código da launcher Leve (Java puro, build sem Gradle)
docs/DIARIO.md histórico completo da investigação, com o que deu certo e o que não deu
```

## Como o projeto nasceu

Tudo começou num projetor que não deixava ligar o modo desenvolvedor e respondia na porta 5555
com um ADB falso. O [diário](docs/DIARIO.md) conta o caminho inteiro: o ADB falso, o Termux, a
ponte SSH, o root pela rede, o agente do fabricante que reativava os apps desativados e a
launcher feita do zero.

## Créditos

- [Bebas Neue](https://fonts.google.com/specimen/Bebas+Neue), fonte do tema Cinema, sob a
  [SIL Open Font License](launcher/licencas/OFL-BebasNeue.txt).
- [Activity Launcher](https://f-droid.org/packages/de.szalkowski.activitylauncher/) e
  [Termux](https://f-droid.org/packages/com.termux/), usados no guia de acesso (não estão neste
  repositório; baixe do F-Droid).
- [Universal Android Debloater (UAD-ng)](https://github.com/Universal-Debloater-Alliance/universal-android-debloater-next-generation):
  referência de pacotes classificados por risco.

## Licença

[MIT](LICENSE). A fonte Bebas Neue mantém a licença própria (SIL OFL 1.1).
