package io.github.andrexagris.faztudo.pdf

import io.github.andrexagris.faztudo.FormatoRecibo
import io.github.andrexagris.faztudo.logica.Documento
import io.github.andrexagris.faztudo.logica.Formatos
import io.github.andrexagris.faztudo.logica.Recibo

/**
 * PDF do recibo. Padrão: bloquinho de 210 × 99 mm (1/3 de A4 deitado); se o conteúdo não couber, A5 deitado
 * (210 × 148 mm) e, em último caso, A4 em pé. Com o formato A4 nas configurações, vai direto para A4.
 */
class PdfRecibo(private val m: Medidor) {

    fun montar(r: Recibo, formato: FormatoRecibo = FormatoRecibo.Bloquinho): Pagina {
        val tentativas = if (formato == FormatoRecibo.A4) listOf(Tamanhos.A4) else listOf(Tamanhos.BLOQUINHO, Tamanhos.A5_DEITADO, Tamanhos.A4)
        for ((i, t) in tentativas.withIndex()) {
            val (ops, altura) = desenhar(r, t.first)
            if (altura <= t.second || i == tentativas.lastIndex) return Pagina(t.first, t.second, ops)
        }
        error("inalcançável")
    }

    /** Desenha na largura dada e devolve as operações e a altura usada (com a margem de baixo). */
    private fun desenhar(r: Recibo, largura: Float): Pair<List<Op>, Float> {
        val ops = mutableListOf<Op>()
        val margem = 24f
        val util = largura - 2 * margem
        val e = r.emissor
        var y = margem

        // Cabeçalho: logo, emissor e, à direita, título e valor.
        val ladoLogo = 44f
        var xInfo = margem
        if (e.logo != null) {
            ops += OpImagem(e.logo, margem, y, ladoLogo, ladoLogo)
            xInfo += ladoLogo + 10f
        }
        val larguraDireita = 150f
        val larguraInfo = largura - margem - larguraDireita - xInfo - 8f
        var yi = y + 11f
        fun info(t: String, tam: Float = 8f, negrito: Boolean = false, cor: Long = CINZA_TEXTO) {
            if (t.isBlank()) return
            for (l in m.quebrar(t, larguraInfo, tam, negrito)) { ops += OpTexto(xInfo, yi, l, tam, negrito, cor = cor); yi += tam + 2.5f }
        }
        info(e.nomeExibido, 11f, true, PRETO)
        if (e.documento.isNotBlank()) info("${Documento.tipo(e.documento)}: ${Documento.formatar(e.documento)}")
        info(listOf(e.endereco, e.cidadeUf).filter { it.isNotBlank() }.joinToString(" · "))
        info(listOf(e.telefone, e.email).filter { it.isNotBlank() }.joinToString(" · "))
        if (e.pix.isNotBlank()) info("Pix: ${e.pix}")

        val xd = largura - margem
        ops += OpTexto(xd, y + 12f, "RECIBO Nº ${r.numero}", 13f, true, Alinhar.Direita)
        val valor = Formatos.moeda(r.valor)
        val larguraValor = maxOf(110f, m.largura(valor, 13f, true) + 20f)
        ops += OpRetangulo(xd - larguraValor, y + 18f, larguraValor, 22f, preenchimento = FUNDO_TABELA, borda = CINZA)
        ops += OpTexto(xd - larguraValor / 2, y + 33.5f, valor, 13f, true, Alinhar.Centro)
        y = maxOf(yi, y + 44f, if (e.logo != null) y + ladoLogo else 0f) + 4f
        ops += OpLinha(margem, y, xd, y, 0.6f)
        y += 14f

        // Corpo.
        val pagador = r.pagador
        val doc = pagador.documento.takeIf { it.isNotBlank() }?.let { ", ${Documento.tipo(it)} ${Documento.formatar(it)}" } ?: ""
        val corpo = buildString {
            append("Recebi de ${pagador.nome.ifBlank { "________________" }}$doc a importância de $valor")
            if (r.extenso.isNotBlank()) append(" (${r.extenso.trim()})")
            if (r.referente.isNotBlank()) append(", referente a ${r.referente.trim().removeSuffix(".")}")
            append(".")
        }
        for (l in m.quebrar(corpo, util, 10f)) { ops += OpTexto(margem, y, l, 10f); y += 13.5f }
        y += 2f
        fun detalhe(rotulo: String, t: String) {
            if (t.isBlank()) return
            for ((i, l) in m.quebrar("$rotulo: $t", util, 8.5f).withIndex()) {
                ops += OpTexto(margem, y, l, 8.5f, negrito = false, cor = if (i == 0) CINZA_TEXTO else CINZA_TEXTO)
                y += 11.5f
            }
        }
        val pagamento = listOfNotNull(
            r.pagamento.takeIf { it.isNotBlank() },
            r.dataPagamento.takeIf { it != 0L }?.let { "pago em ${Formatos.data(it)}" },
        ).joinToString(", ")
        detalhe("Pagamento", pagamento)
        detalhe("Período do serviço", r.periodo)
        detalhe("Observações", r.observacoes)
        y += 4f
        val localData = listOf(r.local.trim(), Formatos.data(r.dataEmissao)).filter { it.isNotBlank() }.joinToString(", ")
        ops += OpTexto(xd, y, localData, 9f, alinhar = Alinhar.Direita)
        y += 10f

        // Assinaturas.
        val alturaAss = 34f
        val larguraAss = (util - 30f) / 2
        val yLinha = y + alturaAss
        listOf(
            Triple(margem, r.assinaturaRecebedor, "Recebedor: ${e.nomeExibido.ifBlank { "" }}".trimEnd(' ', ':')),
            Triple(margem + larguraAss + 30f, r.assinaturaPagador, "Pagador: ${pagador.nome}".trimEnd(' ', ':')),
        ).forEach { (x, ass, rotulo) ->
            if (ass != null) ops += OpImagem(ass, x + 10f, y, larguraAss - 20f, alturaAss - 2f, Alinhar.Centro)
            ops += OpLinha(x, yLinha, x + larguraAss, yLinha, 0.6f, PRETO)
            val r1 = m.quebrar(rotulo, larguraAss, 8f).first()
            ops += OpTexto(x + larguraAss / 2, yLinha + 10f, r1, 8f, alinhar = Alinhar.Centro, cor = CINZA_TEXTO)
        }
        y = yLinha + 14f
        if (r.rodape) {
            y += 8f
            ops += OpTexto(largura / 2, y, "Este recibo não substitui nota fiscal.", 7.5f, alinhar = Alinhar.Centro, cor = CINZA_TEXTO)
        }
        return ops to y + margem - 8f
    }
}
