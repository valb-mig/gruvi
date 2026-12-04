# ADR

## ADR-001: GPL-3.0

### Contexto

O app empacota a [InnerTubeX](https://github.com/MetrolistGroup/innertubex) (GPL-3.0) no APK e no pacote do PC, e o gerador de PO token é um port de código do Metrolist (GPL-3.0, ADR-002). O repositório é público e as releases distribuem os binários.

### Decisão

O repositório inteiro fica sob a GPL-3.0, com o texto oficial do gnu.org em `LICENSE`.

### Consequências

Toda distribuição do app leva junto o acesso ao código-fonte, o que o repositório público já garante. As dependências permissivas (Apache-2.0, MIT, ISC, OFL) seguem compatíveis. Os terceiros ficam creditados no README.

## ADR-002: gerador de PO token portado do Metrolist

### Contexto

Quando o YouTube recusa o cliente sem PO token, o player precisa gerar um token BotGuard. O [Metrolist](https://github.com/MetrolistGroup/Metrolist) (GPL-3.0) já resolve isso com uma WebView.

### Decisão

O minter BotGuard do Metrolist foi portado para `mobile/infra/src/main/kotlin/gruvi/infra/token/` (`Token`, `Call`, `Den`, `Mint`) e `mobile/infra/src/main/assets/token.html`. Mudanças em relação ao original: a WebView roda isolada no processo `:token`, a comunicação é por IPC com `Messenger`, há cache por vídeo e cooldown em falha, e o processo se encerra ao terminar para devolver a memória do Chromium.

### Consequências

O app passa a conter código GPL-3.0 (ADR-001). As correções feitas no Metrolist não chegam sozinhas e precisam ser portadas à mão.

## ADR-003: ícones do Lucide e fonte Inter

### Contexto

O kit de UI é próprio, sem biblioteca de ícones nem de tipografia, e precisa de ícones de traço e de uma fonte legível em tela pequena.

### Decisão

- Os desenhos dos ícones vêm do [Lucide](https://lucide.dev) (ISC; os derivados do Feather, MIT). Viraram `ImageVector` em `ui/kit/Icons.kt` nos dois apps, com traço de 1.75 em vez de 2.
- A fonte [Inter](https://rsms.me/inter/) (SIL OFL 1.1) vai sem modificação em `mobile/app/src/main/res/font/` e `desktop/app/src/main/resources/font/`.
- Os textos oficiais das duas licenças vão dentro dos binários: em `mobile/app/src/main/assets/licenses/` no APK e em `desktop/app/src/main/resources/licenses/` no pacote do PC.

### Consequências

Os avisos de copyright exigidos pela ISC, pela MIT e pela OFL acompanham cada cópia do app. Um ícone novo é o path do Lucide colado em `Icons.kt` nos dois apps.
