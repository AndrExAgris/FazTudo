# Plano: Faz Tudo (FazTudo)

Este plano manda o Claude Code criar o app Android Faz Tudo do zero até uma release instalável pelo Obtainium. André idealiza, desenha, decide o conteúdo e testa; o Claude Code programa.

O plano tem três partes: as **Instruções gerais**, a seção específica do app (**Faz Tudo**) e o **Roteiro de execução** no final.

---

## Instruções gerais

### Nomes

Os três apps da mesma leva:

- **Rotas**: pasta e repositório RotasMobile, nome exibido "Rotas"
- **Racha Conta**: pasta e repositório RachaConta, nome exibido "Racha Conta"
- **Faz Tudo**: pasta e repositório FazTudo, nome exibido "Faz Tudo"

Para trocar um nome, basta mudar esta lista antes de começar.

### Pasta de trabalho

- O app fica nesta pasta (`FazTudo`), dentro de Code, ao lado de OpenDesign, KitFerramentasMobile, JogosMobile e AssistenteTabuleiro.
- Antes de começar, ler o KitFerramentasMobile e o OpenDesign e seguir os mesmos padrões de projeto, estrutura, tema, assinatura e release.

### Tecnologia

- Kotlin com Jetpack Compose e Room para os dados salvos. Mesmas versões de JDK, Gradle, Android SDK e minSdk do KitFerramentasMobile.
- Precisa rodar no Galaxy S20 FE e no Galaxy A24.
- Tudo em português do Brasil, valores no formato R$ 1.234,56 e datas em dd/mm/aaaa.
- Sem conta, sem anúncios e sem coleta de dados. Dos três apps, só o Rotas tem permissão de internet, usada apenas para baixar o mapa da cidade.
- Toda lógica de cálculo tem testes unitários.

### Open Design

- O Open Design 2.0 em `../OpenDesign` é a fonte única do visual. Nada de Brasa.
- No início de cada tarefa, comparar o arquivo de versão do OpenDesign com a versão registrada no app e aplicar o changelog se houver atualização.
- Tema escuro, com as opções de fundo cinza neutro, cinza azulado e OLED.
- Se o app precisar de um componente que o Open Design ainda não tem (por exemplo, o mapa do Rotas), criar no próprio app seguindo as regras do Open Design e anotar em `PENDENCIAS.md` como candidato a entrar no design system.

### Repositório, README e créditos

- Rodar `gh auth status`. Se não estiver logado, pedir que André rode `gh auth login`.
- Criar o repositório público `AndrExAgris/FazTudo` com `gh repo create`, licença GPL-3.0 e `.gitignore` de Android.
- README em português: o que o app faz, lista de recursos, como instalar pelo Obtainium (URL do repositório) e licença. O README diz claramente que André idealiza e desenha o app, decide o conteúdo, tem as ideias e testa, e que a programação é feita pelo Claude Code.
- Tela Sobre com "Idealização e design: André", versão e licença.

### Chaves de assinatura (fase de testes)

- As chaves são temporárias, só para a fase antes da Play Store, e vão ser trocadas na publicação. Elas só precisam não se perder durante os testes, porque o Obtainium só atualiza um app assinado sempre com a mesma chave.
- Gerar um keystore para o app, com senha aleatória, sem perguntar nada ao André.
- Guardar em `Documentos/Backup/ChavesApps/FazTudo/`, dentro da pasta Documentos real do usuário (criar as pastas se não existirem): o arquivo do keystore e um `senhas.txt` com alias e senhas. Nunca dentro do repositório.
- Enviar o keystore em base64, as senhas e o alias como secrets do repositório com `gh secret set`.

### Release

- Copiar o fluxo de release do KitFerramentasMobile. Se ele não tiver um, criar: ao enviar uma tag `v*`, o GitHub Actions compila o APK de release assinado e publica um GitHub Release com o APK anexado.
- A primeira release é v0.1.0, e o versionCode sobe a cada release.

### Como trabalhar

- Um commit por etapa.
- O Claude Code pode perguntar ao André qualquer coisa que dependa dele (gosto, conteúdo, uma decisão que mude o app), de preferência juntando tudo numa mensagem só antes de começar. No resto, decide pelo caminho mais simples e coerente com este plano.
- Itens adiados ou ideias para depois vão para `PENDENCIAS.md` na raiz do repositório.

---

## Faz Tudo

O Faz Tudo reúne cinco ferramentas offline para autônomos, serralheiros, marceneiros e quem trabalha em obra. Cada ferramenta funciona sozinha, sem etapas obrigatórias nem cadastro prévio. Esta seção substitui o antigo Plano do app de ferramentas de trabalho.

### Princípios

- Ferramentas isoladas. A única ligação entre elas é o orçamento salvo, que pode ser editado e virar recibo.
- Cadastros (emissores e clientes) são atalhos opcionais. Tudo pode ser digitado na hora.
- Sem permissão de internet.
- Calculadoras mostram o passo a passo: fórmula, valores substituídos e resultado.
- PDFs com o PdfDocument nativo do Android, sem biblioteca externa, compartilhados pela folha de compartilhar do Android.

**Tela inicial:** dois grupos de cartões grandes, **Documentos** (Orçamento, Recibo, Ordem de serviço, Cobrança Pix) e **Cálculos** (Triângulo retângulo, Peso de metal, Conversor), com Sobre no fim e Configurações só no topo.

### Cadastros compartilhados (opcionais)

- **Emissores:** um ou mais perfis, um marcado como padrão. Campos: logo (PNG, JPG ou WebP; SVG se for simples), nome ou razão social, nome fantasia, CPF ou CNPJ (validar dígitos, aceitar vazio), endereço, cidade/UF, telefone, e-mail, chave Pix e assinatura salva (opcional).
- **Clientes:** nome, CPF ou CNPJ, telefone, endereço. Ao digitar o nome no orçamento ou no recibo, sugere clientes cadastrados; quem for digitado pela primeira vez pode ser salvo com um toque.

### Orçamento

1. **Cabeçalho:** emissor, cliente (escolher ou digitar), número sequencial automático por emissor (editável), data de emissão (hoje), validade (padrão 15 dias), prazo de execução com início e fim (opcionais).
2. **Itens:** descrição, quantidade, unidade (un, m, m², kg, h, vb) e valor unitário, com o total da linha calculado. "Adicionar categoria" cria uma seção com nome (ex.: Fabricação, Instalação), cada uma com tabela e subtotal próprios; sem categoria, é uma tabela única. Itens podem ser reordenados, editados e excluídos.
3. **Totais:** subtotal, desconto (percentual ou valor), taxa com nome editável (percentual ou valor, ex.: "Deslocamento"), imposto com nome editável (percentual sobre o subtotal) e total.
4. **Condições:** forma de pagamento (texto livre com atalhos Pix, dinheiro, cartão, boleto, parcelado) e observações.
5. **PDF A4:** logo no canto superior esquerdo com margem, dados do emissor ao lado, título "ORÇAMENTO Nº", datas, bloco do cliente, tabelas (descrição, qtd., un., valor unit., total) com subtotal por categoria, quadro de totais, condições e observações. Em várias páginas, repete o cabeçalho da tabela e numera as páginas.
6. **Lista de orçamentos salvos:** busca, abrir, editar, duplicar, excluir, compartilhar PDF e o botão Emitir recibo.

### Recibo

1. **Campos:** emissor (quem recebe), pagador (nome, CPF ou CNPJ, telefone), valor, valor por extenso gerado automaticamente (editável), "referente a", forma de pagamento, data do pagamento, período do serviço (opcional), local e data de emissão, observações, número sequencial.
2. **Valor por extenso:** reais e centavos até bilhões, com testes. Exemplos:
   - 1.250,50 vira "mil duzentos e cinquenta reais e cinquenta centavos";
   - 1,00 vira "um real";
   - 0,90 vira "noventa centavos".
3. **Assinaturas:** recebedor e pagador. O toque abre a tela cheia na horizontal para assinar com o dedo, com Limpar e Confirmar. A assinatura do emissor pode ser salva no perfil. Sem assinatura, o PDF mostra a linha em branco.
4. **Rodapé:** "Este recibo não substitui nota fiscal." (ligado por padrão, pode desligar).
5. **Formato do PDF:** padrão de 210 × 99 mm (1/3 de A4 deitado, como bloquinho). Se não couber, passa sozinho para A5 deitado (210 × 148 mm). A4 fica como opção nas Configurações.
6. **A partir de um orçamento:** copia emissor, cliente como pagador, valor total e "referente a" = "Orçamento nº X" com resumo dos itens. Tudo continua editável.
7. **Lista de recibos salvos:** busca, abrir, editar, duplicar, excluir e compartilhar PDF.

### Triângulo retângulo

1. **Entradas:** altura (cateto vertical), base (cateto horizontal), hipotenusa, ângulo da base e inclinação em %. O usuário preenche quaisquer dois, com pelo menos um lado. Unidade no topo (mm, cm, m).
2. **Validação:** hipotenusa maior que os catetos, ângulo entre 0° e 90°, mensagens claras quando faltar dado ou houver conflito.
3. **Saídas:** os três lados, os dois ângulos agudos (graus decimais e graus e minutos), inclinação em %, razão 1:x, área e perímetro.
4. **Desenho** proporcional com medidas e ângulo, atualizado ao vivo.
5. **Passo a passo:** para cada valor, a fórmula (Pitágoras, seno, cosseno, tangente, arco tangente), os números substituídos e o resultado.
6. **Rótulos por contexto:** chips Geral, Telhado e Rampa, que só trocam os nomes e destacam a inclinação:
   - Telhado: projeção, altura da cumeeira, comprimento do pano;
   - Rampa: comprimento horizontal, desnível, comprimento da rampa.
7. **Referências rápidas** (cartão recolhível, só texto):
   - Rampas pela NBR 9050, com 5% até 1,50 m de desnível por segmento, 6,25% até 1,00 m e 8,33% até 0,80 m, e até 12,5% em reformas para desníveis de até 75 mm.
   - Telhas, como faixa aproximada: cerâmica de 25% a 35%, fibrocimento de 6 mm a partir de cerca de 9%, metálica a partir de cerca de 5%, sempre com o aviso "confirme com o fabricante da telha".
   - Conferir esses valores numa fonte confiável e citar a fonte no cartão.

### Peso de metal

1. **Tela principal:** lista de peças e peso total em kg (e em toneladas acima de 1.000 kg). Botões Adicionar peça, Limpar lista e Compartilhar resumo em texto. A lista fica salva até ser limpa.
2. **Adicionar peça (passo a passo, desde a 0.2.0):** (1) formato numa grade de cartões com ícone, por grupo (3 por linha; 2 se o nome não couber); (2) material, só os comuns do formato, com "Outros materiais" e densidade digitada; (3) medida padrão do formato e material ou "Medida livre" com as medidas principais; (4) comprimento (padrão 6 m) e quantidade, ou largura × comprimento nas chapas e telas; (5) resumo com kg/m ou kg/m², peso por peça e total, e "Adicionar à lista". No alto, fichas com o que foi escolhido nos passos anteriores ("Barra redonda · Aço carbono · 1/4\""); tocar numa ficha volta ao passo sem perder o resto. Nenhum campo aparece antes do passo dele: comprimento (6 m) e quantidade (1) só são preenchidos ao chegar no passo 4. A cor da ferramenta é a família Aço do Open Design. Tocar numa peça da lista abre o mesmo fluxo para editar.
3. **Formatos:** barras (redonda, quadrada, chata, sextavada); tubos (redondo, quadrado, retangular); perfis (cantoneira, cantoneira desigual, U dobrado, U laminado, I/W, T); chapas e telas (chapa lisa, chapa xadrez, chapa expandida, tela metálica soldada e ondulada); perfil customizado. Cada formato tem um ícone em VectorDrawable (`res/drawable/ic_formato_*.xml`).
4. **Materiais:** aço carbono (7.850 kg/m³), aço galvanizado (7.850), inox 304 (7.930), inox 316 (8.000), alumínio (2.700), latão (8.500), cobre (8.960), bronze SAE 660 (8.910), ferro fundido cinzento (7.200) e densidade digitada. Densidades, fontes e materiais comuns de cada formato ficam no `bitolas.json`.
5. **Bitolas:** listas comuns no mercado brasileiro, em mm e polegada (barras de 1/4" a 2", metalon de 20 × 20 a 100 × 100 com as paredes comuns, chapas nas espessuras comerciais). Perfis laminados (I/W, U laminado, cantoneira laminada, T) usam o kg/m do catálogo da Gerdau; barras, tubos e chapas usam cálculo geométrico. Chapa xadrez: kg/m² de tabela pela espessura nominal (aço e alumínio têm tabelas próprias; entre linhas, interpola). Chapa expandida: kg/m² de catálogo dos tipos comuns, ou 2 × cordão × espessura ÷ malha na medida livre. Tela soldada: fios retos pelo diâmetro e pela abertura; tela ondulada: fórmula de tela tecida da Haver & Boecker (12,7 × d² ÷ passo). Os dados ficam num arquivo JSON fácil de editar, com a fonte de cada tabela.
6. **Perfil customizado:** a seção é montada somando e subtraindo formas (retângulo, círculo, tubo redondo, triângulo). Mostra a área da seção e uma prévia do desenho, e pode ser salvo com nome.
7. **Aviso:** o peso é uma estimativa; o próprio fabricante trabalha com tolerância (a Gerdau admite 6% no vergalhão).

### Conversor mm ↔ polegada

- Três campos ligados: mm, polegada decimal e polegada fracionária (até 1/64, simplificada). Ao digitar mm, mostra a fração mais próxima e a diferença em mm.
- Tabela rápida das frações comuns (1/16" a 2") com o valor em mm.

### Configurações

- Fundo: cinza neutro, cinza azulado ou OLED.
- Unidade padrão das calculadoras e formato padrão do recibo.
- Backup: exportar e importar todos os dados (cadastros, orçamentos com fotos, recibos, ordens de serviço, perfis customizados e lista de peças) num arquivo .zip; os .json até a 0.2.1 continuam abrindo.

### Testes obrigatórios

- Triângulo 3-4-5;
- inclinação de 30% ≈ 16,7°;
- barra redonda de 1" de aço ≈ 3,97 kg/m;
- valor por extenso nos exemplos acima;
- orçamento com duas categorias e logo gerando PDF correto.

**Lógica com testes deste app (etapa 4 do roteiro):** calculadoras e PDFs.

---

## Roteiro de execução

### Etapas

O app só termina com a v0.1.0 publicada.

1. **Perguntas**: ler este plano e juntar numa mensagem só o que precisar do André. Se não houver nada, seguir direto.
2. **Base**: repositório, projeto Android, Open Design aplicado, navegação principal, Configurações, Sobre, README e licença. Pronto quando o app abre no tema certo e o primeiro push está no GitHub.
3. **Release**: workflow, keystore na pasta de backup e secrets. Pronto quando uma tag de teste gera um Release com APK assinado (a tag de teste pode ser apagada depois).
4. **Lógica com testes**: calculadoras e PDFs (item indicado no fim da seção do app). Pronto quando todos os testes passam.
5. **Telas completas**: tudo o que a seção do app descreve.
6. **Acabamento**: backup de dados, ícone do app, estados vazios, mensagens de erro e revisão dos textos em português.
7. **Publicação**: subir o versionCode, criar a tag v0.1.0 e conferir que o Release saiu com o APK.

### Mensagem final para o André

Só depois da v0.1.0 publicada, uma única mensagem neste formato:

```
O Faz Tudo está pronto. Pode colar o link no Obtainium e baixar para testar:
https://github.com/AndrExAgris/FazTudo

Chave salva em: <caminho da pasta ChavesApps/FazTudo>
O que testar primeiro: <um ou dois pontos>
Pendências: <o que ficou no PENDENCIAS.md, se houver>
```

### Prompt de início

Para começar este app, abrir esta pasta no VS Code e colar no Claude Code:

```
Leia o PLANO.md desta pasta e execute o plano inteiro: crie o app Faz Tudo do zero até a release v0.1.0, pronta para o Obtainium.
- Antes de começar, leia o KitFerramentasMobile e o OpenDesign em ../ e siga os mesmos padrões de projeto, tema, assinatura e release.
- Faça toda a configuração sozinho: repositório no GitHub, workflow, keystore (guardado em Documentos/Backup/ChavesApps/FazTudo) e secrets. Só me chame se o gh pedir login.
- Pode me perguntar o que depender de mim, juntando as perguntas numa mensagem só antes de começar. Fora isso, não pare para pedir confirmação entre etapas.
- Um commit por etapa. Itens adiados vão para o PENDENCIAS.md.
- No fim, me mande só a mensagem descrita em "Mensagem final para o André".
```
