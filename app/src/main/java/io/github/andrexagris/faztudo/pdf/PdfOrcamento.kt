package io.github.andrexagris.faztudo.pdf

import io.github.andrexagris.faztudo.logica.Ajuste
import io.github.andrexagris.faztudo.logica.Formatos
import io.github.andrexagris.faztudo.logica.Foto
import io.github.andrexagris.faztudo.logica.Metal
import io.github.andrexagris.faztudo.logica.Orcamento

/**
 * PDF A4 do orçamento: logo no canto superior esquerdo, dados do emissor ao lado, título e datas à direita, cliente,
 * tabelas por categoria com subtotal, quadro de totais, sinal e parcelas, condições, observações e fotos. Em várias páginas, repete o cabeçalho
 * da tabela e numera as páginas.
 */
class PdfOrcamento(m: Medidor) : FolhaA4(m) {
    // Colunas: descrição | qtd. | un. | valor unit. | total
    private val colQtd = 48f
    private val colUn = 34f
    private val colUnit = 78f
    private val colTotal = 82f
    private val colDesc get() = util - colQtd - colUn - colUnit - colTotal

    fun montar(o: Orcamento): List<Pagina> {
        paginas.clear()
        novaPagina()
        val datas = listOfNotNull("Emissão: ${Formatos.data(o.emissao)}", "Válido até: ${Formatos.data(o.validoAte)} (${o.validadeDias} dias)", prazo(o.inicio, o.fim))
        cabecalho(o.emissor, "ORÇAMENTO Nº ${o.numero}", datas, comPix = true)
        cliente(o.cliente)
        tabelas(o)
        totais(o)
        pagamentos(o)
        condicoes(o)
        fotos(o.fotos)
        return fechar("Orçamento nº ${o.numero}")
    }

    private fun cabecalhoTabela() {
        val h = 18f
        ops += OpRetangulo(margem, y, util, h, preenchimento = FUNDO_TABELA)
        val yb = y + 12.5f
        var x = margem + 4f
        texto(x, "Descrição", 8.5f, true, yy = yb)
        x = margem + colDesc
        texto(x + colQtd - 4f, "Qtd.", 8.5f, true, Alinhar.Direita, yy = yb)
        x += colQtd
        texto(x + colUn / 2, "Un.", 8.5f, true, Alinhar.Centro, yy = yb)
        x += colUn
        texto(x + colUnit - 4f, "Valor unit.", 8.5f, true, Alinhar.Direita, yy = yb)
        x += colUnit
        texto(x + colTotal - 4f, "Total", 8.5f, true, Alinhar.Direita, yy = yb)
        y += h
    }

    /** Garante [altura] livre; senão abre página nova, com o nome da categoria e o cabeçalho da tabela. */
    private fun espacoTabela(altura: Float, categoria: String) = espaco(altura) {
        if (categoria.isNotEmpty()) { y += 10f; texto(margem, "$categoria (continuação)", 10f, true); y += 8f }
        cabecalhoTabela()
    }

    private fun tabelas(o: Orcamento) {
        val tam = 9f
        for (cat in o.categorias) {
            if (o.comCategorias && cat.itens.isEmpty() && cat.nome.isBlank()) continue
            val nome = if (o.comCategorias) cat.nome.ifBlank { "Itens" } else ""
            espaco(60f)
            if (nome.isNotEmpty()) { y += if (y == margem) 10f else 4f; texto(margem, nome, 11f, true); y += 8f }
            cabecalhoTabela()
            if (cat.itens.isEmpty()) {
                y += 14f
                texto(margem + 4f, "Sem itens", tam, cor = CINZA_TEXTO)
                y += 6f
            }
            for (item in cat.itens) {
                val linhas = m.quebrar(item.descricao.ifBlank { "-" }, colDesc - 8f, tam)
                val peso = item.peso?.let { "Peso aproximado: ${Metal.formatarPeso(it)}" }
                val h = linhas.size * (tam + 3f) + (if (peso != null) 11f else 0f) + 8f
                espacoTabela(h, nome)
                var yl = y + tam + 3f
                for (l in linhas) { texto(margem + 4f, l, tam, yy = yl); yl += tam + 3f }
                if (peso != null) texto(margem + 4f, peso, 8f, cor = CINZA_TEXTO, yy = yl - 0.5f)
                val yb = y + tam + 3f
                var x = margem + colDesc
                texto(x + colQtd - 4f, Formatos.numeroCurto(item.quantidade, 3), tam, alinhar = Alinhar.Direita, yy = yb)
                x += colQtd
                texto(x + colUn / 2, item.unidade, tam, alinhar = Alinhar.Centro, yy = yb)
                x += colUn
                texto(x + colUnit - 4f, Formatos.moeda(item.valorUnitario), tam, alinhar = Alinhar.Direita, yy = yb)
                x += colUnit
                texto(x + colTotal - 4f, Formatos.moeda(item.total), tam, alinhar = Alinhar.Direita, yy = yb)
                y += h
                ops += OpLinha(margem, y, margem + util, y, 0.3f)
            }
            if (o.comCategorias) {
                espaco(20f)
                y += 13f
                texto(margem + util - 4f, "Subtotal ${nome}: ${Formatos.moeda(cat.subtotal)}", 9.5f, true, Alinhar.Direita)
                y += 6f
            }
            y += 12f
        }
    }

    private fun totais(o: Orcamento) {
        val linhas = mutableListOf<Triple<String, String, Boolean>>()
        linhas += Triple("Subtotal", Formatos.moeda(o.subtotal), false)
        fun nomeAjuste(a: Ajuste, padrao: String) = a.nome.ifBlank { padrao } + if (a.percentual) " (${Formatos.numeroCurto(a.taxa, 2)}%)" else ""
        if (o.desconto.ativo) linhas += Triple(nomeAjuste(o.desconto, "Desconto"), "− " + Formatos.moeda(o.valorDesconto), false)
        if (o.taxa.ativo) linhas += Triple(nomeAjuste(o.taxa, "Taxa"), Formatos.moeda(o.valorTaxa), false)
        if (o.imposto.taxa != 0.0) linhas += Triple(o.imposto.nome.ifBlank { "Imposto" } + " (${Formatos.numeroCurto(o.imposto.taxa, 2)}%)", Formatos.moeda(o.valorImposto), false)
        val largura = 240f
        val altura = linhas.size * 15f + 26f
        espaco(altura + 10f)
        val x = margem + util - largura
        ops += OpRetangulo(x, y, largura, altura, borda = CINZA)
        var yl = y + 15f
        for ((rotulo, valor, _) in linhas) {
            texto(x + 8f, rotulo, 9.5f, yy = yl)
            texto(x + largura - 8f, valor, 9.5f, alinhar = Alinhar.Direita, yy = yl)
            yl += 15f
        }
        ops += OpLinha(x, yl - 8f, x + largura, yl - 8f, 0.6f)
        yl += 6f
        texto(x + 8f, "TOTAL", 12f, true, yy = yl)
        texto(x + largura - 8f, Formatos.moeda(o.total), 12f, true, Alinhar.Direita, yy = yl)
        y += altura + 18f
    }

    /** Sinal e parcelas: uma linha por pagamento, com vencimento e valor. */
    private fun pagamentos(o: Orcamento) {
        val lista = o.pagamentos()
        if (lista.isEmpty()) return
        val h = 15f
        fun titulo(t: String) { if (y == margem) y += 10f; texto(margem, t, 10f, true); y += 14f }
        espaco(14f + 2 * h)
        titulo("Sinal e parcelas")
        for (p in lista) {
            espaco(h) { titulo("Sinal e parcelas (continuação)") }
            texto(margem, p.nome, 9.5f)
            p.vencimento?.let { texto(margem + 150f, Formatos.data(it), 9.5f, cor = CINZA_TEXTO) }
            texto(margem + 330f, Formatos.moeda(p.valor), 9.5f, alinhar = Alinhar.Direita)
            ops += OpLinha(margem, y + 4f, margem + 330f, y + 4f, 0.3f)
            y += h
        }
        y += 8f
    }

    /** Fotos em duas colunas, com a legenda embaixo. */
    private fun fotos(fotos: List<Foto>) {
        if (fotos.isEmpty()) return
        val vao = 12f
        val largura = (util - vao) / 2
        val altura = largura * 0.75f
        fun titulo() { if (y == margem) y += 10f; texto(margem, "Fotos", 10f, true); y += 8f }
        fotos.chunked(2).forEachIndexed { i, par ->
            val legendas = par.map { f -> if (f.legenda.isBlank()) emptyList() else m.quebrar(f.legenda.trim(), largura, 8.5f).take(3) }
            val h = altura + legendas.maxOf { it.size } * 11f + 12f
            espaco(h + if (i == 0) 20f else 0f)
            if (i == 0) titulo()
            par.forEachIndexed { j, f ->
                val x = margem + j * (largura + vao)
                ops += OpImagem(f.arquivo, x, y, largura, altura)
                legendas[j].forEachIndexed { k, l -> texto(x, l, 8.5f, cor = CINZA_TEXTO, yy = y + altura + 11f + k * 11f) }
            }
            y += h
        }
    }

    private fun condicoes(o: Orcamento) {
        bloco("Forma de pagamento", o.pagamento)
        bloco("Observações", o.observacoes)
    }
}
