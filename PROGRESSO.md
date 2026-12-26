# Progresso

## Rodada de dezembro de 2026 (0.3.0)

Ponto de partida: tag local `antes-rodada-dez-2026` (v0.2.1). Open Design 2.2.0, sem atualização pendente.

### Seção 3 do pedido

- [x] Conferir as tabelas de perfis com catálogo
- [x] Catálogo dos meus itens e serviços
- [x] Status do orçamento, com filtro
- [x] Mandar peças do Peso de metal para um orçamento
- [x] Comprimento a partir do peso
- [x] Superfície para pintura
- [x] Fotos no PDF do orçamento
- [x] Sinal e parcelas
- [x] Pix com valor
- [x] Ordem de serviço
- [x] Remover o botão Configurações do fim da tela inicial

### Rodadas de autocrítica

- [x] **1. Pedido e regras.** Comparado item por item com a seção 3; nada faltando. Achados e corrigidos: na cobrança Pix do orçamento, parcelas de mesmo valor apareciam como uma só; CPF com pontos também era oferecido como celular; "Perfil I / W W 200 × 26,6" virou "Perfil W 200 × 26,6"; W 360 × 44,0 passou ao valor do catálogo e a peça antiga continua com o peso salvo; erro de lint antigo na tela de assinatura.
- [x] **2. Erros e dados.** Achados e corrigidos: marcar uma etapa e adicionar outra desmarcava a primeira (função guardada com dados velhos; o mesmo risco existia no Salvar dos cadastros); dois toques em Salvar podiam criar dois documentos; dois toques em Voltar podiam deixar a tela inicial em branco; documento em edição se perdia quando o Android fechava o app; orçamento gigante passaria do limite de estado do Android. Conferidos com teste: banco da 0.2.1, backup da 0.2.1, backup novo, 11 arquivos inválidos, nome de imagem com caminho, limpeza de imagens.
- [x] **3. Uso e aparência.** 60 imagens olhadas ou medidas (384 × 832, 320 × 568 com letra 1,3, e deitado). Corrigidos: nome do cliente cortado na lista, botões lado a lado cortados com letra grande (agora empilham), título "Orçamento nº 7" cortado, rótulo "Sobre o subtotal" cortado, campos de data sem nome para o leitor de tela, nome da categoria colado na borda no PDF. Alvos de toque: nenhum menor que 48 dp.
- [x] **4. Desempenho.** Fotos entram com no máximo 1600 px e vão ao PDF perto de 200 pontos por polegada, em JPEG; o PDF e as miniaturas são feitos fora da linha da tela; o backup grava uma imagem por vez. Achado e corrigido: listas com centenas de documentos desenhavam tudo de uma vez (agora 40 por vez). Páginas do PDF desenhadas em imagem com três fotos de 6 a 10 MP. Nada roda em segundo plano além de uma limpeza de imagens por abertura. APK sem assinatura: 4.169.918 bytes, contra 4.025.574 da 0.2.1 assinada (cerca de 3,6% a mais, QR Code e telas novas).
- [x] **5. Revisão final.** Percurso de pessoa nova feito nos testes de tela, do app vazio até Pix, orçamento, ordem e peças. Removidas três funções sem uso; README, CLAUDE.md, PLANO.md, PENDENCIAS.md, Sobre e notas revisados; nenhum travessão nos textos.

### Entrega

- [x] Versão 0.3.0 publicada em 26/12/2026 pelo GitHub Actions; assinatura conferida, igual à da 0.2.1

### Conferência das tabelas

Fontes (baixadas e lidas em 26/12/2026):

- Gerdau, Perfis Estruturais, Segmento Industrial, "Tabela de Bitolas" (10/18), gsn.gerdau.com: todos os W.
- Gerdau, lâminas "Cantoneiras de Abas Iguais", "Perfil I e U" e "Perfil T" (cópias em blog.famsteel.com.br).
- Gerdau América do Norte, Product Handbook V1.2: I de 8", 10" e 12" (S 8×18,4, S 10×25,4, S 12×31,8) e a existência dos U de alma grossa (C 3×6, 4×7,25, 6×13, 8×18,75; o peso é o próprio nome, em lb/pé).
- ArcelorMittal, Perfis e Barras (08/2017): segunda fonte para cantoneira, I, U e T.
- Mesa e alma dos quatro U de alma grossa (só entram na superfície para pintura): tabela da Unisanta, padrão americano.

O que mudou no app:

| Linha | Antes | Agora |
|---|---|---|
| Cantoneira 2" × 1/4" | 4,75 | 4,74 |
| Cantoneira 3" × 5/16" | 9,08 | 9,07 |
| Cantoneira 4" × 1/4", 5/16", 3/8", 1/2" | 9,82; 12,20; 14,58; 19,05 | 9,81; 12,19; 14,57; 19,03 |
| U 6" × 15,6 | 15,60 | 15,62 |
| U 10" × 22,8 e × 29,8 | 22,80; 29,80 | 22,77; 29,76 |
| U 12" × 37,2 | 37,20 | 37,00 (nome novo: 37,0) |
| U 4" × 9,3 | não havia | 9,30 (no catálogo da Gerdau e da ArcelorMittal) |
| I 8" e I 12" | 27,38; 47,32 | 27,4; 47,3 |
| W 360 × 44,0 | 44,00 | 44,60 (o catálogo atual traz 44,6) |
| Perfil T | calculado | peso da tabela da Gerdau |

Dois erros de impressão da lâmina da Gerdau, resolvidos com a da ArcelorMittal: mesa do U 3" × 7,44 (35,05 na Gerdau, 38,05 certo) e espessuras "2,7" e "1,27" da cantoneira de 1/2" (12,7).
Continua sem catálogo: cantoneira de abas desiguais (marcada "não conferido" no app).
