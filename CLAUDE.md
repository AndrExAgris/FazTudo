# Faz Tudo

App Android (Kotlin, Jetpack Compose, Room) com ferramentas offline de trabalho. O plano está em `PLANO.md` e o que ficou para depois em `PENDENCIAS.md`.

## Antes de qualquer tarefa: versão do Open Design

O visual vem do Open Design, copiado para `opendesign/` (módulo Gradle `:opendesign`) pelo `ferramentas/instalar.py` do repositório OpenDesign. Nunca edite essa cópia.

1. Atualize o clone (`git -C ~/Projetos/OpenDesign pull --ff-only`, se houver rede) e compare `OPEN-DESIGN-VERSAO` (raiz deste repositório) com `~/Projetos/OpenDesign/VERSION`.
2. Se a daqui for mais antiga, leia o `CHANGELOG.md` do OpenDesign das versões depois dela, reinstale com
   `cd ~/Projetos/OpenDesign && python3 ferramentas/instalar.py android ../FazTudo/opendesign`,
   faça o que a seção "Nos projetos" de cada versão pede, rode `./gradlew :app:testDebugUnitTest :app:assembleDebug` e grave a versão nova em `OPEN-DESIGN-VERSAO`.
3. Só depois siga com a tarefa, e conte na resposta que o Open Design foi atualizado.

## Estrutura

- `app/src/main/java/io/github/andrexagris/faztudo/logica`: cálculos puros (testados em `app/src/test`).
- `.../pdf`: montagem dos PDFs em operações de desenho (testável) e o desenho no `PdfDocument`.
- `.../dados`: Room e backup. `.../telas`: telas Compose. `app/src/main/assets/bitolas.json`: tabelas de bitolas com a fonte de cada uma.

## Release

Enviar uma tag `vX.Y.Z` gera o APK assinado e o GitHub Release (`.github/workflows/release.yml`). Antes, suba `versionCode` e `versionName` em `app/build.gradle.kts`. A chave fica fora do repositório, em `~/Documents/Backup/ChavesApps/FazTudo/`, e nos secrets do GitHub.
