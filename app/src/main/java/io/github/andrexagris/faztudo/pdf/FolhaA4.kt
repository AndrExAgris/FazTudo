package io.github.andrexagris.faztudo.pdf

import io.github.andrexagris.faztudo.logica.DadosCliente
import io.github.andrexagris.faztudo.logica.DadosEmissor
import io.github.andrexagris.faztudo.logica.Documento
import io.github.andrexagris.faztudo.logica.Formatos

/** Base dos PDFs em A4 com várias páginas (orçamento e ordem de serviço): cabeçalho, cliente, blocos de texto e rodapé. */
abstract class FolhaA4(protected val m: Medidor) {
    protected val larguraPagina = Tamanhos.A4.first
    protected val alturaPagina = Tamanhos.A4.second
    protected val margem = 40f
    private val rodape = 28f
    protected val limite get() = alturaPagina - margem - rodape
    protected val util = larguraPagina - 2 * margem

    protected val paginas = mutableListOf<MutableList<Op>>()
    protected var ops = mutableListOf<Op>()
    protected var y = 0f

    protected fun novaPagina() {
        ops = mutableListOf()
        paginas += ops
        y = margem
    }

    protected fun texto(x: Float, t: String, tam: Float, negrito: Boolean = false, alinhar: Alinhar = Alinhar.Esquerda, cor: Long = PRETO, yy: Float = y) {
        ops += OpTexto(x, yy, t, tam, negrito, alinhar, cor)
    }

    /** Fecha as páginas com a linha do rodapé, o [titulo] e a numeração. */
    protected fun fechar(titulo: String): List<Pagina> {
        val n = paginas.size
        return paginas.mapIndexed { i, lista ->
            lista += OpLinha(margem, alturaPagina - margem - 12f, larguraPagina - margem, alturaPagina - margem - 12f, 0.4f)
            lista += OpTexto(margem, alturaPagina - margem, titulo, 8f, cor = CINZA_TEXTO)
            lista += OpTexto(larguraPagina - margem, alturaPagina - margem, "Página ${i + 1} de $n", 8f, alinhar = Alinhar.Direita, cor = CINZA_TEXTO)
            Pagina(larguraPagina, alturaPagina, lista)
        }
    }

    /** Logo e emissor à esquerda; [titulo] e [datas] à direita. */
    protected fun cabecalho(e: DadosEmissor, titulo: String, datas: List<String>, comPix: Boolean) {
        val topo = margem
        val ladoLogo = 72f
        var xInfo = margem
        if (e.logo != null) {
            ops += OpImagem(e.logo, margem, topo, ladoLogo, ladoLogo)
            xInfo = margem + ladoLogo + 12f
        }
        val larguraTitulo = 200f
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
        if (comPix && e.pix.isNotBlank()) linha("Pix: ${e.pix}")

        val xd = larguraPagina - margem
        var yt = topo + 14f
        val tamTitulo = if (m.largura(titulo, 15f, true) <= larguraTitulo) 15f else 12f
        ops += OpTexto(xd, yt, titulo, tamTitulo, true, Alinhar.Direita)
        yt += 18f
        for (d in datas) {
            ops += OpTexto(xd, yt, d, 9f, alinhar = Alinhar.Direita, cor = CINZA_TEXTO)
            yt += 12f
        }
        y = maxOf(yi, yt, if (e.logo != null) topo + ladoLogo + 4f else 0f) + 6f
        ops += OpLinha(margem, y, larguraPagina - margem, y, 0.8f)
        y += 16f
    }

    protected fun prazo(inicio: Long?, fim: Long?): String? = when {
        inicio != null && fim != null -> "Execução: ${Formatos.data(inicio)} a ${Formatos.data(fim)}"
        inicio != null -> "Início: ${Formatos.data(inicio)}"
        fim != null -> "Entrega até: ${Formatos.data(fim)}"
        else -> null
    }

    protected fun cliente(c: DadosCliente) {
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

    /** Garante [altura] livre; senão abre página nova e desenha nela o [repetir] (cabeçalho de tabela). */
    protected fun espaco(altura: Float, repetir: () -> Unit = {}): Boolean {
        if (y + altura <= limite) return false
        novaPagina()
        repetir()
        return true
    }

    protected fun bloco(titulo: String, conteudo: String) {
        if (conteudo.isBlank()) return
        val linhas = m.quebrar(conteudo.trim(), util, 9.5f)
        espaco(28f)
        // Na primeira linha da página, o texto precisa descer da borda.
        if (y == margem) y += 10f
        texto(margem, titulo, 10f, true)
        y += 14f
        for (l in linhas) {
            espaco(13f) { y += 10f }
            texto(margem, l, 9.5f)
            y += 13f
        }
        y += 8f
    }
}
