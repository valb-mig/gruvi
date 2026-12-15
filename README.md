<p align="center">
  <img src="docs/images/icon.png" width="96" height="96" alt="">
</p>

<h1 align="center">gruvi</h1>

<p align="center">Player pessoal e não oficial de YouTube Music para Android, Linux e Windows: você vê de onde vem o áudio, vê por que a música parou e recebe mixes montados só com o que você ouve, tudo calculado no próprio celular.</p>

<p align="center"><a href="https://github.com/valb-mig/gruvi/releases/latest/download/gruvi.apk">Baixar para Android</a> · <a href="#linux">Instalar no Linux</a> · <a href="#windows">Instalar no Windows</a> · <a href="https://github.com/valb-mig/gruvi/releases">Releases</a></p>

<p align="center">
  <img src="docs/images/home.png" width="240" alt="Início do gruvi no celular com os mixes da manhã, da tarde e da noite e os vídeos pra você">
  &nbsp;
  <img src="docs/images/player.png" width="240" alt="Tela cheia do gruvi no celular com a capa ocupando a tela, o nome, os controles e a próxima música">
  &nbsp;
  <img src="docs/images/library.png" width="240" alt="Biblioteca do gruvi no celular com álbuns e artistas salvos">
</p>

<p align="center">
  <img src="docs/images/desktop-home.png" width="49%" alt="Início do gruvi no PC com o Hoje, Você pode gostar de e Tocadas recentemente">
  <img src="docs/images/desktop-player.png" width="49%" alt="Tela cheia do gruvi no PC com a capa, o artista, os controles e a barra Em seguida">
</p>

> [!NOTE]
> Testado num Moto G24 (Android 14, 4 GB): busca, tocar, selo da fonte, curtidas, voltar sem fechar, o mix Agora, Descobertas da semana, Você pode gostar de e o download entrando na fila até ter wifi. Ainda não foram vistos no aparelho: as Dailies e os Lançamentos (precisam de mais histórico), shuffle esperto e estender (precisam de uma playlist), o download completo, a recuperação com PO token, os gêneros (precisam da chave do Last.fm) e o Android Auto.

Nasceu para resolver três coisas do SimpMusic: músicas que tocam com qualidade ruim porque o app pegou o áudio de um clipe, músicas que param sem nenhum aviso e um histórico que nunca vira playlist.

## O que faz

**Fonte de áudio à vista.** Quando o resultado da busca é um clipe ou um upload, o gruvi procura a versão de áudio original (Topic) do mesmo artista e toca ela. Em **… › Fonte do áudio**, na tela da música, aparecem a versão e o formato que estão tocando (por exemplo `Áudio · Opus 130k`) e as outras versões; a que você escolher fica salva para aquela música. Nos Ajustes, **Eco · Auto · Max** escolhe a qualidade: Eco economiza dados, Max pega o melhor Opus e Auto usa Max no wifi e Eco nos dados móveis.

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

**Tela da música.** A capa ocupa a tela, sobre o fundo borrado da própria capa; rolar para cima mostra a letra sincronizada (LRCLIB). Embaixo ficam os controles e a próxima música.

**Atalhos.** Deslize uma música para a esquerda para curtir e para a direita para pôr no fim da fila. No player de baixo, deslize para trocar de música. Na fila, arraste pela alça para mudar a ordem.

**O resto.** Fila, rádio infinita quando a fila acaba, notificação de mídia e a árvore de navegação para o Android Auto.

## No PC

O gruvi também roda no Linux (feito para Arch com Hyprland e quickshell, mas funciona em qualquer distro) e no Windows, com o mesmo motor de gosto e as mesmas telas, num layout de desktop: abas e busca no topo, o player num cartão no canto e uma tela cheia com a capa, a letra e o que vem em seguida.

- Fechar a janela deixa o gruvi tocando na bandeja. Sair pelo menu da bandeja ou `ctrl+Q`.
- Quando sai versão nova, o gruvi avisa uma vez e Ajustes mostra o Atualizar, que baixa e instala (no Linux, se veio pelo `install.sh`).
- No Linux, teclas de mídia, `playerctl` e o player do quickshell controlam o gruvi (MPRIS).
- Notificação com capa a cada música quando a janela não está em foco, mini player flutuante e a fila de volta ao abrir.
- Atalhos: espaço toca/pausa, ←/→ 10 s, `ctrl+←/→` faixa, `ctrl+↑/↓` volume, `ctrl+F` busca, `ctrl+L` curtir, `esc` volta, `ctrl+W` esconde.

Por enquanto celular e PC guardam dados separados; o banco já tem o mesmo schema nos dois, com identificadores globais, para o sync que vem depois.

## Instalar

### Android

Baixe o [`gruvi.apk`](https://github.com/valb-mig/gruvi/releases/latest/download/gruvi.apk) no celular e instale. O Android pede para liberar a instalação pelo navegador na primeira vez. Precisa de Android 14 ou mais novo. Não há login: o app usa o YouTube Music sem conta.

<img src="docs/images/apk-qr.png" width="120" alt="QR code para baixar o gruvi.apk">

- **Pelo PC**, com o celular no cabo e a depuração USB ligada:

  ```sh
  curl -fsSLO https://github.com/valb-mig/gruvi/releases/latest/download/gruvi.apk && adb install -r gruvi.apk
  ```

- **Com atualização automática**: adicione `https://github.com/valb-mig/gruvi` no [Obtainium](https://obtainium.imranr.dev) e, nas opções, filtre o título da release por `^gruvi v` (as releases do PC não têm APK).
- **Pelo próprio app**: quando sai versão nova, o gruvi avisa uma vez e Ajustes mostra o Atualizar, que baixa o APK e abre o instalador do Android.

### Linux

Uma linha, sem sudo, instala na sua pasta de usuário, com atalho no menu e o comando `gruvi`:

```sh
curl -fsSL https://raw.githubusercontent.com/valb-mig/gruvi/main/install.sh | sh
```

Rodar de novo atualiza. Para desinstalar (seus dados ficam em `~/.local/share/gruvi`):

```sh
curl -fsSL https://raw.githubusercontent.com/valb-mig/gruvi/main/install.sh | sh -s -- --remove
```

Ou baixe um pacote da [release do PC](https://github.com/valb-mig/gruvi/releases):

| Pacote | Para | Como |
|---|---|---|
| `gruvi-x86_64.AppImage` | qualquer distro | `chmod +x gruvi-x86_64.AppImage && ./gruvi-x86_64.AppImage` |
| `gruvi.deb` | Debian, Ubuntu, Mint | `sudo apt install ./gruvi.deb` |
| `gruvi.rpm` | Fedora, openSUSE | `sudo dnf install ./gruvi.rpm` |
| `gruvi-desktop.tar.gz` | qualquer distro | extraia e rode `gruvi/bin/gruvi` |

Todos usam a libmpv do sistema para tocar:

| Distro | Pacote |
|---|---|
| Arch | `sudo pacman -S mpv` |
| Debian, Ubuntu | `sudo apt install libmpv2` |
| Fedora | `sudo dnf install mpv-libs` |
| openSUSE | `sudo zypper install libmpv2` |

Fechar a janela deixa o gruvi tocando na bandeja. No Hyprland, para abrir na bandeja ao entrar e deixar o mini player fixo:

```
exec-once = gruvi --tray
windowrulev2 = float, title:^(gruvi mini)$
windowrulev2 = pin, title:^(gruvi mini)$
```

A partir do código, `desktop/dist/install.sh` compila e instala no mesmo lugar.

### Windows

Uma linha no PowerShell, sem administrador, instala na sua pasta de usuário (`%LOCALAPPDATA%\Programs\gruvi`), com atalho no menu Iniciar e na área de trabalho:

```powershell
irm https://raw.githubusercontent.com/valb-mig/gruvi/main/install.ps1 | iex
```

O mesmo por outros caminhos:

| Onde | Comando |
|---|---|
| Windows PowerShell, com `wget` ou `curl` (apelidos do `Invoke-WebRequest`) | `wget -useb https://raw.githubusercontent.com/valb-mig/gruvi/main/install.ps1 \| iex` |
| Prompt de Comando | `powershell -c "irm https://raw.githubusercontent.com/valb-mig/gruvi/main/install.ps1 \| iex"` |

Rodar de novo atualiza. Para desinstalar, use Configurações › Aplicativos ou a linha abaixo (seus dados ficam em `%APPDATA%\gruvi` e o cache em `%LOCALAPPDATA%\gruvi`):

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/valb-mig/gruvi/main/install.ps1))) -Remove
```

Pelo [Scoop](https://scoop.sh), que atualiza com `scoop update gruvi`:

```powershell
scoop bucket add gruvi https://github.com/valb-mig/gruvi
scoop install gruvi/gruvi
```

Ou baixe da [release do PC](https://github.com/valb-mig/gruvi/releases) o `gruvi-setup.exe` (instala no mesmo lugar, sem administrador, mostrando cada passo, e abre o gruvi no fim) ou o `gruvi-windows.zip` (extraia e abra `gruvi\gruvi.exe`, sem instalar). A libmpv já vem dentro. Como o app não é assinado, o Windows pode avisar na primeira vez: em "Mais informações", escolha "Executar assim mesmo". Pelo instalador, os links `gruvi://` já abrem no gruvi; pelo zip, depois da primeira vez que ele roda. Desinstalar por Configurações › Aplicativos pergunta antes se é para apagar também o histórico, os downloads e o cache.

## Como funciona

```
core/domain   Kotlin puro: domínio, regras, motor de gosto e portas
core/jvm      adaptadores JVM: YouTube, letras, tags, rede
core/db       entidades e DAOs do Room, o mesmo schema nos dois apps
mobile/       app Android: Media3, jobs, PO token, interface em Compose
desktop/      app Linux e Windows: libmpv, proxy com cache, MPRIS, bandeja, Compose Desktop
```

Cada pasta é um build Gradle próprio. Os apps usam o core por `includeBuild`, e o build do desktop não precisa do Android SDK.

- **YouTube**: catálogo e extração pela [InnerTubeX](https://github.com/MetrolistGroup/innertubex), com parsers próprios para busca, artista, álbum e rádio. O áudio sai do cliente VISIONOS sem PO token. Quando o YouTube recusa, o passo de recuperação gera o token numa WebView isolada, no processo `:token`, que se encerra depois.
- **Player**: Media3 no celular e libmpv no PC (atrás de um proxy local). A fonte é resolvida na hora de tocar, com cache de 2 GB e um cofre separado, sem expulsão, para os downloads.
- **Motor de gosto**: eventos → perfil (memórias de 7 e 45 dias e playlists como âncora) → grafo de artistas (relacionados do YouTube e co-escuta) → grupos → mixes. Um job diário às 6h monta os mixes e outro, a cada 4 horas, refaz o Agora.
- **Dados**: Room no celular e no PC. Nada sai do aparelho além das chamadas ao YouTube, ao LRCLIB e ao Last.fm.

## Desenvolver

Precisa de JDK 17, do Android SDK com `platforms;android-37.1` e `build-tools;37.0.0` (só para o mobile) e, para o PC, do JDK 27 e do `mpv`.

```sh
./gradlew -p core :domain:test                     # testes do domínio
./gradlew -p mobile ktlintFormat ktlintCheck       # estilo (vale para core e desktop também)
./gradlew -p mobile :app:assembleRelease           # mobile/app/build/outputs/apk/release/app-release.apk
./gradlew -p desktop :app:run                      # abre o gruvi no PC
```

O teste ao vivo da extração roda na JVM do PC, sem celular. A InnerTubeX vem compilada para Java 21, então esse teste roda num JDK 27, que o Gradle procura entre os JDKs instalados:

```sh
./gradlew -p core :jvm:test --tests gruvi.jvm.yt.LiveTest -Plive=1 --rerun
```

A chave do Last.fm é opcional. Crie uma em [last.fm/api](https://www.last.fm/api/account/create) e coloque no `local.properties` de `mobile/` e de `desktop/`, que fica fora do repositório:

```properties
lastfm.key=SUA_CHAVE
```

## Testar no aparelho

Sem emulador: plugue o celular com a depuração USB ligada.

```sh
adb install -r mobile/app/build/outputs/apk/release/app-release.apk
adb logcat AndroidRuntime:E '*:S'
```

Meça desempenho sempre na build de release; a de debug do Compose é bem mais lenta.

## Release

Cada push na branch `release` dispara dois workflows, um para o celular e um para o PC. Cada um só publica se a versão dele ainda não saiu; se já saiu, pula e deixa um aviso. Então dá para soltar só o APK, só o PC ou os dois no mesmo push:

```sh
# suba a versão no mobile/gradle.properties e/ou no desktop/gradle.properties e commite na main
git push origin main:release
```

O do celular, [release](.github/workflows/release.yml), roda o ktlint e os testes do domínio, compila o APK assinado e publica a release `vX.Y.Z` com o `gruvi.apk`. A versão vem de `version` no `mobile/gradle.properties` (o `versionCode` sai dela: `0.4.0` vira `400`). A assinatura usa quatro secrets do repositório, e um quinto é opcional:

| Secret | |
|---|---|
| `ANDROID_KEYSTORE` | o keystore em base64 (`base64 -w0 release.jks`) |
| `ANDROID_KEYSTORE_PASSWORD` | senha do keystore |
| `ANDROID_KEY_ALIAS` | alias da chave |
| `ANDROID_KEY_PASSWORD` | senha da chave |
| `LASTFM_KEY` | opcional: a chave do Last.fm |

Guarde o keystore fora do repositório: sem ele, um APK novo não instala por cima do antigo. Localmente, o `assembleRelease` assina com a mesma chave se existir um `mobile/keystore.properties` (fora do git) com `store`, `storePassword`, `alias` e `keyPassword`; sem ele, assina com a chave de debug.

O do PC, [desktop](.github/workflows/desktop.yml), lê a versão de `version` no `desktop/gradle.properties` e publica, na tag `desktop-vX.Y.Z`, o AppImage, o `.deb`, o `.rpm`, o `gruvi-desktop.tar.gz` e o `install.sh` (feitos no Ubuntu) e o `gruvi-setup.exe`, o `gruvi-windows.zip` e o `install.ps1` (feitos no Windows, com a libmpv do [shinchiro/mpv-winbuild-cmake](https://github.com/shinchiro/mpv-winbuild-cmake) e o instalador do [Inno Setup](https://jrsoftware.org/isinfo.php), desenhado em `desktop/dist/gruvi.iss`), sem tirar o APK da última release (os instaladores acham a release do PC mais nova pela API do GitHub). Depois da release, o workflow atualiza a versão e o SHA256 do `bucket/gruvi.json` (o bucket do Scoop) na `main` e, se existir o secret `WINGET_TOKEN` (um PAT clássico com `public_repo` e `workflow`, com um fork do `microsoft/winget-pkgs` na mesma conta), abre o PR da versão nova do `valb-mig.gruvi` no winget. Em pull requests que mexem no PC, o mesmo workflow monta os pacotes e guarda como artefato, sem publicar.

## Créditos

- [InnerTubeX](https://github.com/MetrolistGroup/innertubex) e [Metrolist](https://github.com/MetrolistGroup/Metrolist) (GPL-3): extração do YouTube; o gerador de PO token foi adaptado do Metrolist.
- [SimpMusic](https://github.com/maxrave-dev/SimpMusic): referência de produto.
- [LRCLIB](https://lrclib.net) para as letras e [Last.fm](https://www.last.fm/api) para as tags.
- Ícones [Lucide](https://lucide.dev) (ISC) e fonte [Inter](https://rsms.me/inter/) (OFL).

## Aviso

O gruvi é um cliente não oficial, sem vínculo com o Google ou com o YouTube. YouTube e YouTube Music são marcas do Google LLC. O app não hospeda nem redistribui músicas: toca o que o YouTube Music entrega, e os downloads ficam na pasta de dados do próprio app, só para ouvir offline. O projeto não tem fins comerciais. Usar um cliente não oficial pode ir contra os Termos de Serviço do YouTube, e quem usa assume esse risco.

## Licença

[GPL-3.0](LICENSE). O código e os recursos de terceiros estão nos Créditos, e a origem de cada um está no [ADR](ADR.md).
