package io.github.andrexagris.faztudo.pdf

import io.github.andrexagris.faztudo.logica.Formatos
import io.github.andrexagris.faztudo.logica.OrdemServico

/** PDF A4 da ordem de serviço: serviço, etapas com o quadrinho de conferência, observações e assinaturas. Sem valores. */
class PdfOrdem(m: Medidor) : FolhaA4(m) {
    fun montar(o: OrdemServico): List<Pagina> {
        paginas.clear()
        novaPagina()
        val datas = listOfNotNull(
            "Abertura: ${Formatos.data(o.abertura)}", prazo(o.inicio, o.fim), o.orcamentoNumero?.let { "Orçamento nº $it" },
        )
        cabecalho(o.emissor, "ORDEM DE SERVIÇO Nº ${o.numero}", datas, comPix = false)
        cliente(o.cliente)
        bloco("Serviço", o.servico)
        etapas(o)
        bloco("Observações", o.observacoes)
        assinaturas(o)
        return fechar("Ordem de serviço nº ${o.numero}")
    }

    private fun etapas(o: OrdemServico) {
        val lista = o.etapas.filter { it.texto.isNotBlank() }
        if (lista.isEmpty()) return
        espaco(34f)
        if (y == margem) y += 10f
        texto(margem, "Etapas", 10f, true)
        y += 8f
        val lado = 9f
        for (e in lista) {
            val linhas = m.quebrar(e.texto.trim(), util - 18f, 9.5f)
            val h = linhas.size * 12.5f + 5f
            espaco(h)
            ops += OpRetangulo(margem, y + 1.5f, lado, lado, borda = PRETO)
            if (e.feita) {
                ops += OpLinha(margem + 2f, y + 6f, margem + 4f, y + 8.5f, 1.2f, PRETO)
                ops += OpLinha(margem + 4f, y + 8.5f, margem + 7.5f, y + 3.5f, 1.2f, PRETO)
            }
            linhas.forEachIndexed { i, l -> texto(margem + 18f, l, 9.5f, yy = y + 9.5f + i * 12.5f) }
            y += h
        }
        y += 14f
    }

    private fun assinaturas(o: OrdemServico) {
        val altura = 48f
        espaco(altura + 44f)
        y += 6f
        val largura = (util - 30f) / 2
        val yLinha = y + altura
        listOf(
            Triple(margem, o.assinaturaResponsavel, "Responsável: ${o.emissor.nomeExibido}"),
            Triple(margem + largura + 30f, o.assinaturaCliente, "Cliente: ${o.cliente.nome}"),
        ).forEach { (x, imagem, rotulo) ->
            if (imagem != null) ops += OpImagem(imagem, x + 10f, y, largura - 20f, altura - 2f, Alinhar.Centro)
            ops += OpLinha(x, yLinha, x + largura, yLinha, 0.6f, PRETO)
            texto(x + largura / 2, m.quebrar(rotulo.trimEnd(' ', ':'), largura, 8.5f).first(), 8.5f, alinhar = Alinhar.Centro, cor = CINZA_TEXTO, yy = yLinha + 11f)
        }
        o.dataAssinatura?.let { texto(margem + largura + 30f + largura / 2, "Assinado em ${Formatos.data(it)}", 8.5f, alinhar = Alinhar.Centro, cor = CINZA_TEXTO, yy = yLinha + 22f) }
        y = yLinha + 30f
    }
}
