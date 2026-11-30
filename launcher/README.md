# Leve: tela inicial leve para projetores e TV boxes Android

É uma tela inicial (launcher) para Android TV feita para aparelhos fracos, com 1 GB de RAM. O APK tem cerca de 140 KB (com a fonte do tema Cinema), e ela roda sem bibliotecas, sem animações e sem nenhum serviço em segundo plano. Precisa de Android com API 32 ou mais nova.

Testada num projetor com Rockchip RK3326, Android 12 e saída 1280×720: abre em cerca de 1,2 s e usa cerca de 41 MB de RAM (PSS).

## O que tem

- **Início**:
  - saudação com o nome do aparelho no sistema (o botão de perfil troca; campo vazio volta ao nome do aparelho);
  - **perfil**: foto (de fotos do aparelho ou de um pendrive; a launcher guarda uma só, reduzida ao tamanho usado), nome, tema (claro, escuro ou Cinema: preto com vinheta, luz de fundo na cor do app focado, foco vermelho e títulos em Bebas Neue, fonte sob licença SIL OFL em `licencas/`) e os botões **Escolher favoritos** e **Ver sistema interno**;
  - **Trailers**: um trailer por empresa (estúdios de cinema e serviços de streaming no Brasil), o mais visto entre os vídeos recentes do canal oficial no YouTube; OK abre o trailer no YouTube;
  - prateleira com todos os apps; o app focado fica sempre centralizado e inteiro.
- **Todos os apps em retângulo:** usa o banner de TV do app; quem não tem ganha um gerado, com a cor do ícone e o nome dentro.
- **Favoritos (até 4):** o botão **Escolher favoritos**, no perfil, abre a lista de todos os apps; os marcados aparecem normais e os outros escurecidos, e o OK marca ou desmarca. Os favoritos aparecem primeiro na prateleira.
- **Apps**: grade com todos os apps. O botão de busca filtra a grade pelo nome.
- **Recentes**: apps usados nos últimos 7 dias, pelo histórico do Android.
- **Otimização do sistema** (abre pelo botão **Ver sistema interno**, no perfil):
  - RAM, armazenamento e temperatura, com o sensor de origem;
  - a lista real dos apps abertos em segundo plano;
  - **Otimizar agora**, o único botão (no máximo uma vez por minuto): fecha todos esses apps e avisa com uma mensagem rápida ("Launcher otimizada"). Nunca mexe na tela inicial, no teclado nem em serviços do sistema. O que o Android não deixa um app fechar (app com serviço fixo, app do fabricante) é forçado com `am force-stop` pelo ADB do próprio aparelho (127.0.0.1:5555); se o ADB pedir autorização, o aparelho mostra "Permitir depuração?" uma vez.

Todos os dados são reais. O que não pode ser lido aparece como **Indisponível**.

### De onde vem cada dado

| Dado | Fonte | Atualização |
|---|---|---|
| RAM (barra vermelha a partir de 80%, como o armazenamento) | `ActivityManager.MemoryInfo` | a cada 15 s, só com a tela visível |
| Armazenamento | `StatFs` em `/data` | ao abrir a tela |
| Temperatura | `/sys/class/thermal/thermal_zone*/temp` (prefere `soc`/`cpu`) | a cada 30 s, só com a tela visível |
| Trailers | feed público de cada canal (`youtube.com/feeds/videos.xml`, sem chave nem login); empresa sem trailer novo mantém o último; lista e capas (320x180) guardadas no aparelho | a cada 6 h, ao voltar à tela inicial |
| Recentes | `UsageStatsManager` (precisa do acesso de uso; o script de instalação libera) | ao abrir a tela |
| Fotos para o perfil | índice de mídia do Android (`MediaStore`, precisa de `READ_EXTERNAL_STORAGE`; o script de instalação libera) | ao abrir a grade |
| Apps em segundo plano | `dumpsys activity lru` (precisa da permissão `DUMP`; o script de instalação libera) | ao abrir a tela e depois de otimizar |

## Compilar

Precisa do JDK 17 ou mais novo e do Android SDK, com a `platform android-32` e o `build-tools 35.0.0`. Não usa Gradle.

```bash
bash build.sh        # gera build/leve-launcher.apk
```

O SDK é procurado em `$ANDROID_HOME` ou em `~/Android/Sdk`. Para trocar as versões: `PLATAFORMA=android-32 BUILD_TOOLS=35.0.0 bash build.sh`.

> O `build-tools` 34 não serve: o `d8` dele quebra com classes compiladas pelo JDK 21.

## Instalar no aparelho (ADB pela rede)

```bash
PJ_IP=192.168.0.50 bash scripts/instalar.sh          # instala, sem trocar a tela inicial
PJ_IP=192.168.0.50 bash scripts/instalar.sh --home   # instala e define como tela inicial
```

O script mostra a tela inicial anterior antes de trocar.

Para voltar, use `adb shell cmd package set-home-activity <tela anterior>`. Para remover: `adb uninstall app.leve.launcher`.

## Licença

MIT (veja o [LICENSE](../LICENSE) na raiz). A fonte Bebas Neue está sob a SIL Open Font License, em [`licencas/`](licencas/OFL-BebasNeue.txt).
