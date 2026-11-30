<p align="center">
  <img src="docs/images/icon.png" width="96" height="96" alt="">
</p>

<h1 align="center">gruvi</h1>

<p align="center">Player pessoal de YouTube Music para Android: você vê de onde vem o áudio, vê por que a música parou e recebe mixes montados só com o que você ouve, tudo calculado no próprio celular.</p>

<p align="center"><a href="https://github.com/valb-mig/gruvi/releases/latest/download/gruvi.apk">Baixar o APK</a> · <a href="https://github.com/valb-mig/gruvi/releases">Releases</a></p>

<p align="center">
  <img src="docs/images/home.png" width="300" alt="Início do gruvi com Agora, Descobertas da semana, Você pode gostar de e Tocadas recentemente">
  &nbsp;
  <img src="docs/images/player.png" width="300" alt="Player do gruvi com a capa, o selo da fonte de áudio e os controles">
</p>

> [!NOTE]
> Testado num Moto G24 (Android 14, 4 GB): busca, tocar, selo da fonte, curtidas, voltar sem fechar, o mix Agora, Descobertas da semana, Você pode gostar de e o download entrando na fila até ter wifi. Ainda não foram vistos no aparelho: as Dailies e os Lançamentos (precisam de mais histórico), shuffle esperto e estender (precisam de uma playlist), o download completo, a recuperação com PO token, os gêneros (precisam da chave do Last.fm) e o Android Auto.

Nasceu para resolver três coisas do SimpMusic: músicas que tocam com qualidade ruim porque o app pegou o áudio de um clipe, músicas que param sem nenhum aviso e um histórico que nunca vira playlist.

## O que faz

**Fonte de áudio à vista.** Toda música que toca mostra um selo com a versão e o formato, por exemplo `Áudio · Opus 130k`. Quando o resultado da busca é um clipe ou um upload, o gruvi procura a versão de áudio original (Topic) do mesmo artista e toca ela. Tocar no selo lista as outras versões; a que você escolher fica salva para aquela música. No topo do Início, **Eco · Auto · Max** escolhe a qualidade: Eco economiza dados, Max pega o melhor Opus e Auto usa Max no wifi e Eco nos dados móveis.

**Paradas com motivo.** O player tem estados explícitos (buscando fonte, carregando, tocando, travado, recuperando, falhou). Quando algo dá errado, um chip no player diz o quê e o que está sendo feito, por exemplo `Bloqueado (403) · trocando cliente · 1/3`. A recuperação renova o link, troca de cliente do YouTube, tenta outra versão da música ou gera um PO token, e volta no mesmo segundo. Oito segundos carregando sem erro também viram aviso. A tela Diagnóstico guarda o histórico de cada música.

**Descoberta pelo seu gosto.** Cada play, pulo, repetição, curtida e busca vira um evento guardado no celular. Com eles o gruvi monta:

- **Agora**: refeito a cada 4 horas, com o que você costuma ouvir naquele período do dia (madrugada, manhã, tarde, noite, em dia útil ou fim de semana) e com as últimas músicas da sessão.
- **Dailies**: uma por grupo de artistas que você ouve junto, até quatro, com 60% de conhecidos, 30% de vizinhos e 10% de descoberta. Fases antigas somem sozinhas; artistas que estão numa playlist continuam.
- **Descobertas da semana** (toda segunda) e **Lançamentos** (toda sexta).
- **Você pode gostar de**: artistas que você ainda não ouviu, sempre com o motivo ("porque você ouve Deftones").
- **Baseado nas suas playlists**, **estender playlist** e **shuffle esperto**, que encaixa uma sugestão a cada três músicas e deixa adicionar ela à playlist pelo player.
- **No repeat** e **Lembra disso?**.
- **Gêneros que você pode gostar**, com um artista porta de entrada, e o nome de gênero nas Dailies (com a chave do Last.fm).

A tela **Seu gosto** mostra os grupos, o peso de cada artista e o ajuste entre conhecido e descoberta. **Menos disso** tira uma música ou um artista do perfil.

**Seus Moods, a máquina do tempo.** O histórico vira uma linha do tempo de fases: cada vez que os artistas que você ouve mudam, começa uma fase nova, com período, artistas, músicas e minutos. **Voltar no tempo** toca as músicas daquela fase. **Seu mês** é a retrospectiva estilo Wrapped em oito slides: minutos, artista e música do mês, o seu horário ("você é da madrugada"), artistas novos e quanto o seu gosto mudou. Fases e slides viram cards 9:16 para compartilhar no Instagram, WhatsApp e onde mais o Android oferecer.

**Biblioteca e offline.** Curtidas, playlists, álbuns salvos, artistas seguidos e histórico ficam no celular. Playlists, álbuns e curtidas podem ser baixados, só no wifi, e tocam sem internet. Depois do job das 6h, as Dailies são baixadas assim que o celular estiver no wifi e carregando.

**O resto.** Letra sincronizada (LRCLIB), fila, rádio infinita quando a fila acaba, notificação de mídia e a árvore de navegação para o Android Auto.

## Instalar

Baixe o `gruvi.apk` da [última release](https://github.com/valb-mig/gruvi/releases/latest) no celular e instale. Precisa de Android 14 ou mais novo. Não há login: o app usa o YouTube Music sem conta.

## Como funciona

```
core/    Kotlin puro: domínio, regras e portas (sem Android)
jvm/     adaptadores JVM: YouTube, letras, tags, rede
infra/   adaptadores Android: banco, player, jobs
app/     interface em Compose e a composição de tudo (Graph)
```

- **YouTube**: catálogo e extração pela [InnerTubeX](https://github.com/MetrolistGroup/innertubex), com parsers próprios para busca, artista, álbum e rádio. O áudio sai do cliente VISIONOS sem PO token. Quando o YouTube recusa, o passo de recuperação gera o token numa WebView isolada, no processo `:token`, que se encerra depois.
- **Player**: Media3. A fonte é resolvida na hora de tocar, com cache de 2 GB e um cofre separado, sem expulsão, para os downloads.
- **Motor de gosto**: eventos → perfil (memórias de 7 e 45 dias e playlists como âncora) → grafo de artistas (relacionados do YouTube e co-escuta) → grupos → mixes. Um job diário às 6h monta os mixes e outro, a cada 4 horas, refaz o Agora.
- **Dados**: Room no celular. Nada sai do aparelho além das chamadas ao YouTube, ao LRCLIB e ao Last.fm.

## Desenvolver

Precisa de JDK 17 e do Android SDK com `platforms;android-37.1` e `build-tools;37.0.0`.

```sh
./gradlew :core:test                    # testes do domínio
./gradlew ktlintFormat ktlintCheck      # estilo
./gradlew :app:assembleRelease          # app/build/outputs/apk/release/app-release.apk
```

O teste ao vivo da extração roda na JVM do PC, sem celular. A InnerTubeX vem compilada para Java 21, então esse teste roda num JDK 27, que o Gradle procura entre os JDKs instalados:

```sh
./gradlew :jvm:test --tests gruvi.jvm.yt.LiveTest -Plive=1 --rerun
```

A chave do Last.fm é opcional. Crie uma em [last.fm/api](https://www.last.fm/api/account/create) e coloque no `local.properties`, que fica fora do repositório:

```properties
lastfm.key=SUA_CHAVE
```

## Testar no aparelho

Sem emulador: plugue o celular com a depuração USB ligada.

```sh
adb install -r app/build/outputs/apk/release/app-release.apk
adb logcat AndroidRuntime:E '*:S'
```

Meça desempenho sempre na build de release; a de debug do Compose é bem mais lenta.

## Release

Cada push na branch `release` dispara o workflow [release](.github/workflows/release.yml), que roda o ktlint e os testes do domínio, compila o APK assinado e publica a release `vX.Y.Z` com o `gruvi.apk`. A versão vem de `version` no `gradle.properties` (o `versionCode` sai dela: `0.4.0` vira `400`). Para soltar uma versão nova:

```sh
# suba a versão no gradle.properties e commite na main
git push origin main:release
```

Se a versão já foi publicada, o workflow para e avisa. A assinatura usa quatro secrets do repositório, e um quinto é opcional:

| Secret | |
|---|---|
| `ANDROID_KEYSTORE` | o keystore em base64 (`base64 -w0 release.jks`) |
| `ANDROID_KEYSTORE_PASSWORD` | senha do keystore |
| `ANDROID_KEY_ALIAS` | alias da chave |
| `ANDROID_KEY_PASSWORD` | senha da chave |
| `LASTFM_KEY` | opcional: a chave do Last.fm |

Guarde o keystore fora do repositório: sem ele, um APK novo não instala por cima do antigo. Localmente, o `assembleRelease` assina com a mesma chave se existir um `keystore.properties` na raiz (fora do git) com `store`, `storePassword`, `alias` e `keyPassword`; sem ele, assina com a chave de debug.

## Créditos

- [InnerTubeX](https://github.com/MetrolistGroup/innertubex) e [Metrolist](https://github.com/MetrolistGroup/Metrolist) (GPL-3): extração do YouTube; o gerador de PO token foi adaptado do Metrolist.
- [SimpMusic](https://github.com/maxrave-dev/SimpMusic): referência de produto.
- [LRCLIB](https://lrclib.net) para as letras e [Last.fm](https://www.last.fm/api) para as tags.
- Ícones [Lucide](https://lucide.dev) (ISC) e fonte [Inter](https://rsms.me/inter/) (OFL).

## Licença

Projeto pessoal, sem distribuição pública. Como inclui código GPL-3, qualquer distribuição do app precisa seguir a GPL-3.
