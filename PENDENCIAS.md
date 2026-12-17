# Pendências

Itens adiados e ideias para depois.

## Candidatos ao Open Design

- Campo de texto (`ui/Componentes.kt`, `Campo`): o Open Design Android ainda não tem; o app usa o OutlinedTextField do Material 3 com as cores do tema.
- Ícones de traço que o app desenhou no estilo Tabler (`ui/Icones.kt`): documento, recibo, triângulo, peso, régua, pessoa, empresa, compartilhar, salvar, editar, buscar, setas, assinatura, imagem, exportar, importar, calendário, pasta, livro e formas.

## Para conferir

- Testar nos aparelhos reais (Galaxy S20 FE e Galaxy A24): os testes desta versão foram no emulador (Android 15) e nos testes unitários.
- Tabelas de perfis laminados em `app/src/main/assets/bitolas.json` (cantoneira de abas iguais, U laminado, I e W): os kg/m seguem o padrão ASTM usado no catálogo da Gerdau, mas não foram conferidos linha a linha com a edição atual do catálogo.
- Perfil T: ainda sem tabela de catálogo; o kg/m é calculado pela geometria.
- Referência de telha metálica (a partir de cerca de 5%): não achei fonte de fabricante na pesquisa; as de rampa (NBR 9050:2020) e de fibrocimento (catálogo Brasilit, 5°) foram conferidas.

## Adiado

- Logo em SVG: esta versão aceita PNG, JPG e WebP.
- Escolher a categoria de um item já criado (hoje o item fica na categoria em que foi adicionado; dá para reordenar dentro dela).
- Mover para outra categoria e reordenar categorias para baixo (só há "subir").
