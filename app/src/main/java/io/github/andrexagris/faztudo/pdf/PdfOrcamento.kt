package io.github.andrexagris.faztudo.pdf

import io.github.andrexagris.faztudo.logica.Ajuste
import io.github.andrexagris.faztudo.logica.Documento
import io.github.andrexagris.faztudo.logica.Formatos
import io.github.andrexagris.faztudo.logica.Orcamento

/**
 * PDF A4 do orçamento: logo no canto superior esquerdo, dados do emissor ao lado, título e datas à direita, cliente,
 * tabelas por categoria com subtotal, quadro de totais, condições e observações. Em várias páginas, repete o cabeçalho
 * da tabela e numera as páginas.
 */
class PdfOrcamento(private val m: Medidor) {
    private val larguraPagina = Tamanhos.A4.first
    private val alturaPagina = Tamanhos.A4.second
    private val margem = 40f
    private val rodape = 28f
    private val limite get() = alturaPagina - margem - rodape
    private val util = larguraPagina - 2 * margem

    // Colunas: descrição | qtd. | un. | valor unit. | total
    private val colQtd = 48f
    private val colUn = 34f
    private val colUnit = 78f
    private val colTotal = 82f
    private val colDesc get() = util - colQtd - colUn - colUnit - colTotal

    private val paginas = mutableListOf<MutableList<Op>>()
    private var ops = mutableListOf<Op>()
    private var y = 0f

    private fun novaPagina() {
        ops = mutableListOf()
        paginas += ops
        y = margem
    }

    private fun texto(x: Float, t: String, tam: Float, negrito: Boolean = false, alinhar: Alinhar = Alinhar.Esquerda, cor: Long = PRETO, yy: Float = y) {
        ops += OpTexto(x, yy, t, tam, negrito, alinhar, cor)
    }

    fun montar(o: Orcamento): List<Pagina> {
        paginas.clear()
        novaPagina()
        cabecalho(o)
        cliente(o)
        tabelas(o)
        totais(o)
        condicoes(o)
        val n = paginas.size
        return paginas.mapIndexed { i, lista ->
            lista += OpLinha(margem, alturaPagina - margem - 12f, larguraPagina - margem, alturaPagina - margem - 12f, 0.4f)
            lista += OpTexto(margem, alturaPagina - margem, "Orçamento nº ${o.numero}", 8f, cor = CINZA_TEXTO)
            lista += OpTexto(larguraPagina - margem, alturaPagina - margem, "Página ${i + 1} de $n", 8f, alinhar = Alinhar.Direita, cor = CINZA_TEXTO)
            Pagina(larguraPagina, alturaPagina, lista)
        }
    }

    private fun cabecalho(o: Orcamento) {
        val e = o.emissor
        val topo = margem
        val ladoLogo = 72f
        var xInfo = margem
        if (e.logo != null) {
            ops += OpImagem(e.logo, margem, topo, ladoLogo, ladoLogo)
            xInfo = margem + ladoLogo + 12f
        }
        val larguraTitulo = 180f
        val larguraInfo = larguraPagina - margem - larguraTitulo - xInfo - 8f
        var yi = topo + 12f
        fun linha(t: String, tam: Float = 9f, negrito: Boolean = false, cor: Long = CINZA_TEXTO) {
            if (t.isBlank()) return
            for (l in m.quebrar(t, larguraInfo, tam, negrito)) {
                ops += OpTexto(xInfo, yi, l, tam, negrito, cor = cor)
                yi += tam + 3f
            }
        }
        linha(e.nomeExibido.ifBlank { " " }, 13f, true, PRETO)
        if (e.fantasia.isNotBlank() && e.nome.isNotBlank()) linha(e.nome)
        if (e.documento.isNotBlank()) linha("${Documento.tipo(e.documento)}: ${Documento.formatar(e.documento)}")
        linha(e.endereco)
        linha(e.cidadeUf)
        linha(listOf(e.telefone, e.email).filter { it.isNotBlank() }.joinToString(" · "))
        if (e.pix.isNotBlank()) linha("Pix: ${e.pix}")

        // Título e datas à direita.
        val xd = larguraPagina - margem
        var yt = topo + 14f
        ops += OpTexto(xd, yt, "ORÇAMENTO Nº ${o.numero}", 15f, true, Alinhar.Direita)
        yt += 18f
        ops += OpTexto(xd, yt, "Emissão: ${Formatos.data(o.emissao)}", 9f, alinhar = Alinhar.Direita, cor = CINZA_TEXTO)
        yt += 12f
        ops += OpTexto(xd, yt, "Válido até: ${Formatos.data(o.validoAte)} (${o.validadeDias} dias)", 9f, alinhar = Alinhar.Direita, cor = CINZA_TEXTO)
        yt += 12f
        prazo(o)?.let {
            ops += OpTexto(xd, yt, it, 9f, alinhar = Alinhar.Direita, cor = CINZA_TEXTO)
            yt += 12f
        }
        y = maxOf(yi, yt, if (e.logo != null) topo + ladoLogo + 4f else 0f) + 6f
        ops += OpLinha(margem, y, larguraPagina - margem, y, 0.8f)
        y += 16f
    }

    private fun prazo(o: Orcamento): String? = when {
        o.inicio != null && o.fim != null -> "Execução: ${Formatos.data(o.inicio)} a ${Formatos.data(o.fim)}"
        o.inicio != null -> "Início: ${Formatos.data(o.inicio)}"
        o.fim != null -> "Entrega até: ${Formatos.data(o.fim)}"
        else -> null
    }

    private fun cliente(o: Orcamento) {
        val c = o.cliente
        if (c.nome.isBlank() && c.documento.isBlank() && c.telefone.isBlank() && c.endereco.isBlank()) return
        texto(margem, "CLIENTE", 8f, true, cor = CINZA_TEXTO)
        y += 13f
        if (c.nome.isNotBlank()) { texto(margem, c.nome, 11f, true); y += 13f }
        val linha2 = listOfNotNull(
            c.documento.takeIf { it.isNotBlank() }?.let { "${Documento.tipo(it)}: ${Documento.formatar(it)}" },
            c.telefone.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
        if (linha2.isNotEmpty()) { texto(margem, linha2, 9f, cor = CINZA_TEXTO); y += 12f }
        for (l in m.quebrar(c.endereco, util, 9f)) if (l.isNotBlank()) { texto(margem, l, 9f, cor = CINZA_TEXTO); y += 12f }
        y += 10f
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

    /** Garante [altura] livre; senão abre página nova, com o cabeçalho da tabela se [tabela]. */
    private fun espaco(altura: Float, tabela: String? = null): Boolean {
        if (y + altura <= limite) return false
        novaPagina()
        if (tabela != null) {
            if (tabela.isNotEmpty()) { texto(margem, "$tabela (continuação)", 10f, true); y += 8f }
            cabecalhoTabela()
        }
        return true
    }

    private fun tabelas(o: Orcamento) {
        val tam = 9f
        for (cat in o.categorias) {
            if (o.comCategorias && cat.itens.isEmpty() && cat.nome.isBlank()) continue
            val nome = if (o.comCategorias) cat.nome.ifBlank { "Itens" } else ""
            espaco(60f)
            if (nome.isNotEmpty()) { y += 4f; texto(margem, nome, 11f, true); y += 8f }
            cabecalhoTabela()
            if (cat.itens.isEmpty()) {
                y += 14f
                texto(margem + 4f, "Sem itens", tam, cor = CINZA_TEXTO)
                y += 6f
            }
            for (item in cat.itens) {
                val linhas = m.quebrar(item.descricao.ifBlank { "—" }, colDesc - 8f, tam)
                val h = linhas.size * (tam + 3f) + 8f
                espaco(h, nome)
                var yl = y + tam + 3f
                for (l in linhas) { texto(margem + 4f, l, tam, yy = yl); yl += tam + 3f }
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

    private fun bloco(titulo: String, conteudo: String) {
        if (conteudo.isBlank()) return
        val linhas = m.quebrar(conteudo.trim(), util, 9.5f)
        espaco(28f)
        texto(margem, titulo, 10f, true)
        y += 14f
        for (l in linhas) {
            espaco(13f)
            texto(margem, l, 9.5f)
            y += 13f
        }
        y += 8f
    }

    private fun condicoes(o: Orcamento) {
        bloco("Forma de pagamento", o.pagamento)
        bloco("Observações", o.observacoes)
    }
}
