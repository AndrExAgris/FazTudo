# Pendências

Itens adiados e ideias para depois.

## Candidatos ao Open Design

- Campo de texto (`ui/Componentes.kt`, `Campo`): o Open Design Android ainda não tem; o app usa o OutlinedTextField do Material 3 com as cores do tema.
- Ícones de formato do Peso de metal (`res/drawable/ic_formato_*.xml`): anotados em `OpenDesign/PENDENCIAS.md`.
- Ícones de traço que o app desenhou no estilo Tabler (`ui/Icones.kt`): documento, recibo, triângulo, peso, régua, pessoa, empresa, compartilhar, salvar, editar, buscar, setas, assinatura, imagem, exportar, importar, calendário, pasta, livro e formas.

## Para conferir

- Testar nos aparelhos reais (Galaxy S20 FE e Galaxy A24): os testes desta versão foram no emulador (Android 15) e nos testes unitários. Na 0.2.0, a grade de formatos foi conferida no emulador com a largura do A24 (384 dp): 3 por linha com fonte normal e 2 com fonte 1,3.
- Tabelas de perfis laminados em `app/src/main/assets/bitolas.json` (cantoneira de abas iguais, U laminado, I e W): os kg/m seguem o padrão ASTM usado no catálogo da Gerdau, mas não foram conferidos linha a linha com a edição atual do catálogo.
- Perfil T: ainda sem tabela de catálogo; o kg/m é calculado pela geometria.
- Chapa xadrez de aço: a tabela é a da Fábrica do Projeto (peso teórico, sem fabricante citado), que bate com o SINAPI em 6,30 mm (54 contra 54,53 kg/m²). Os catálogos da ArcelorMittal (Chapa Piso) e da Cosiaço não publicam o kg/m² na página; vale trocar pela tabela de uma usina quando houver.
- Chapa xadrez de alumínio: a tabela é de um fabricante inglês (F.H. Brundle, padrão 5 barras, de 2 a 6 mm). Não achei tabela de fabricante brasileiro; as espessuras de 1,2 e 1,5 mm comuns aqui saem pela interpolação, abaixo da tabela.
- Chapa expandida: tabela da Fábrica do Projeto. A série GME bate com a fórmula; a série EXP fica cerca de 9% acima dela. Ficaram de fora quatro linhas incoerentes na fonte (EXP-5B, EXP-14B, EXP-38B, EXP-38C).
- Tela ondulada: os atalhos (malhas da tabela da Telart, classe leve) não trazem peso de catálogo; o peso vem da fórmula da Haver & Boecker, conferida nos testes contra a tabela da Midwestern (até 3% de diferença).
- Aço galvanizado usa a densidade do aço: a camada de zinco (cerca de 0,28 kg/m² na Z275) não entra.
- Referência de telha metálica (a partir de cerca de 5%): não achei fonte de fabricante na pesquisa; as de rampa (NBR 9050:2020) e de fibrocimento (catálogo Brasilit, 5°) foram conferidas.

## Cores livres

- **Cobre** (`OdCor.Cobre`): era a cor do Peso de metal até a 0.2.0; desde a 0.2.1 o Peso de metal usa **Aço** (`OdCor.Aco`). O cobre está disponível para uma ferramenta futura. Cores em uso: Laranja (Orçamento), Esmeralda (Recibo), Violeta (Triângulo), Aço (Peso de metal), Verde-petróleo (Conversor).

## Adiado

- Logo em SVG: esta versão aceita PNG, JPG e WebP.
- Escolher a categoria de um item já criado (hoje o item fica na categoria em que foi adicionado; dá para reordenar dentro dela).
- Mover para outra categoria e reordenar categorias para baixo (só há "subir").
