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
- `.../dados`: Room e backup. `.../telas`: telas Compose. `app/src/main/assets/bitolas.json`: tabelas de bitolas com a fonte de cada uma (`naoConferida: true` aparece no app como "não conferido"; `contornoNaoConferido: true`, só na superfície para pintura; ao renomear uma bitola, guarde o nome antigo em `nomesAntigos`).
- `Pix.kt` e `QrCode.kt` seguem os manuais do Banco Central; `PixTest` confere os exemplos oficiais.

## Dados salvos

- Cada linha do banco guarda o documento inteiro na coluna `json`: campo novo com valor padrão não precisa de migração. Coluna ou tabela nova precisa (`Banco.kt`), com teste em `DadosAntigosTest`.
- O backup é um ZIP (`dados.json` e `imagens/`). O formato da versão 1 (JSON com imagens em base64, até a 0.2.1) tem de continuar abrindo.
- Imagem sem documento some sozinha depois de uma semana: campo novo que guarda nome de imagem precisa entrar em `Backup.imagensUsadas()`.

## Testes

- `./gradlew :app:testDebugUnitTest`: lógica, PDF, banco e telas (Robolectric, sem emulador).
- `./gradlew :app:testDebugUnitTest --tests '*FotosTest' -Pfotos=/uma/pasta`: grava uma imagem de cada tela para olhar, e em `problemas.txt` textos cortados e alvos pequenos.
- O Robolectric não tem o `PdfDocument`: o arquivo PDF final só se confere num aparelho.

## Release

Enviar uma tag `vX.Y.Z` gera o APK assinado e o GitHub Release (`.github/workflows/release.yml`). Antes, suba `versionCode` e `versionName` em `app/build.gradle.kts`. A chave fica fora do repositório, em `~/ChavesApps/FazTudo/`, e nos secrets do GitHub.
