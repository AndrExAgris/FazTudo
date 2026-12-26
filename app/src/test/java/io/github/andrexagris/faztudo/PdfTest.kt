package io.github.andrexagris.faztudo

import io.github.andrexagris.faztudo.logica.Ajuste
import io.github.andrexagris.faztudo.logica.Categoria
import io.github.andrexagris.faztudo.logica.CondicaoPagamento
import io.github.andrexagris.faztudo.logica.DadosCliente
import io.github.andrexagris.faztudo.logica.DadosEmissor
import io.github.andrexagris.faztudo.logica.Etapa
import io.github.andrexagris.faztudo.logica.Foto
import io.github.andrexagris.faztudo.logica.Item
import io.github.andrexagris.faztudo.logica.Orcamento
import io.github.andrexagris.faztudo.logica.OrdemServico
import io.github.andrexagris.faztudo.logica.Recibo
import io.github.andrexagris.faztudo.pdf.OpImagem
import io.github.andrexagris.faztudo.pdf.OpTexto
import io.github.andrexagris.faztudo.pdf.Pagina
import io.github.andrexagris.faztudo.pdf.PdfOrcamento
import io.github.andrexagris.faztudo.pdf.PdfOrdem
import io.github.andrexagris.faztudo.pdf.PdfRecibo
import io.github.andrexagris.faztudo.pdf.Tamanhos
import io.github.andrexagris.faztudo.pdf.medidorAproximado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PdfTest {
    private val hoje = LocalDate.of(2026, 12, 17).toEpochDay()
    private val emissor = DadosEmissor(
        nome = "José da Silva Serralheria ME", fantasia = "Serralheria Silva", documento = "11222333000181",
        endereco = "Rua das Flores, 100", cidadeUf = "Joinville/SC", telefone = "(47) 99999-0000", pix = "silva@exemplo.com", logo = "logo.png",
    )

    private fun orcamento(itensPorCategoria: Int = 2) = Orcamento(
        emissor = emissor,
        cliente = DadosCliente("Maria Souza", "52998224725", "(47) 98888-1111", "Av. Brasil, 200"),
        numero = 7, emissao = hoje,
        categorias = listOf(
            Categoria("Fabricação", List(itensPorCategoria) { Item("Portão basculante ${it + 1}", 2.0, "m²", 45000) }),
            Categoria("Instalação", listOf(Item("Mão de obra", 8.0, "h", 6000), Item("Deslocamento até a obra", 1.0, "vb", 5000))),
        ),
        desconto = Ajuste("Desconto", percentual = true, taxa = 10.0),
        taxa = Ajuste("Deslocamento", percentual = false, valor = 3000),
        imposto = Ajuste("ISS", taxa = 5.0),
        pagamento = "Pix, 50% na entrada e 50% na entrega",
        observacoes = "Pintura eletrostática na cor preta.",
    )

    @Test fun orcamentoComDuasCategoriasELogo() {
        val o = orcamento()
        // Subtotais: fabricação 2 × 2 × 450 = 1.800; instalação 480 + 50 = 530
        assertEquals(180000L, o.categorias[0].subtotal)
        assertEquals(53000L, o.categorias[1].subtotal)
        assertEquals(233000L, o.subtotal)
        // Total: 2.330 − 233 + 30 + 116,50 = 2.243,50
        assertEquals(224350L, o.total)

        val paginas = PdfOrcamento(medidorAproximado).montar(o)
        assertEquals(1, paginas.size)
        val p = paginas[0]
        assertEquals(Tamanhos.A4.first, p.largura, 0.01f)
        assertEquals(Tamanhos.A4.second, p.altura, 0.01f)

        // Logo no canto superior esquerdo, dentro da margem, e o emissor ao lado
        val logo = p.ops.filterIsInstance<OpImagem>().single()
        assertEquals("logo.png", logo.arquivo)
        assertEquals(40f, logo.x, 0.01f)
        assertEquals(40f, logo.y, 0.01f)
        val nome = p.ops.filterIsInstance<OpTexto>().first { it.texto == "Serralheria Silva" }
        assertTrue(nome.x > logo.x + logo.largura)

        val t = p.textos
        assertTrue("ORÇAMENTO Nº 7" in t)
        assertTrue("Emissão: 17/12/2026" in t)
        assertTrue(t.any { it.startsWith("Válido até: 01/01/2027") })
        assertTrue("CNPJ: 11.222.333/0001-81" in t)
        assertTrue("Maria Souza" in t)
        assertTrue("Fabricação" in t && "Instalação" in t)
        assertTrue("Subtotal Fabricação: R$ 1.800,00" in t)
        assertTrue("Subtotal Instalação: R$ 530,00" in t)
        assertEquals(2, t.count { it == "Descrição" })
        assertTrue("R$ 900,00" in t) // total da linha 2 × 450
        assertTrue("− R$ 233,00" in t)
        assertTrue("ISS (5%)" in t)
        assertTrue("R$ 2.243,50" in t)
        assertTrue("Pix, 50% na entrada e 50% na entrega" in t)
        assertTrue("Página 1 de 1" in t)
    }

    @Test fun orcamentoLongoRepeteCabecalhoENumeraPaginas() {
        val paginas = PdfOrcamento(medidorAproximado).montar(orcamento(itensPorCategoria = 60))
        assertTrue(paginas.size >= 2)
        paginas.forEachIndexed { i, p ->
            assertTrue("cabeçalho na página ${i + 1}", "Descrição" in p.textos)
            assertTrue("Página ${i + 1} de ${paginas.size}" in p.textos)
            // nada abaixo da área útil
            assertTrue(p.ops.filterIsInstance<OpTexto>().all { it.y <= p.altura - 40f + 0.01f })
        }
        assertTrue("Fabricação (continuação)" in paginas[1].textos)
        assertEquals(1, paginas.count { "ORÇAMENTO Nº 7" in it.textos })
    }

    @Test fun orcamentoSemCategorias() {
        val o = Orcamento(numero = 1, emissao = hoje, categorias = listOf(Categoria(itens = listOf(Item("Serviço", 1.0, "vb", 10000)))))
        assertFalse(o.comCategorias)
        val t = PdfOrcamento(medidorAproximado).montar(o).single().textos
        assertFalse(t.any { it.startsWith("Subtotal ") })
        assertTrue("R$ 100,00" in t)
        assertTrue(t.none { it.startsWith("CLIENTE") })
    }

    @Test fun reciboNoBloquinhoEPassaParaA5() {
        val r = Recibo.deOrcamento(orcamento(), numero = 3, hoje = hoje, rodape = true)
        assertEquals(224350L, r.valor)
        assertEquals("dois mil duzentos e quarenta e três reais e cinquenta centavos", r.extenso)
        assertTrue(r.referente.startsWith("Orçamento nº 7: Portão basculante 1"))
        assertEquals("Maria Souza", r.pagador.nome)

        val curto = r.copy(referente = "Orçamento nº 7")
        val p = PdfRecibo(medidorAproximado).montar(curto)
        assertEquals(Tamanhos.BLOQUINHO.second, p.altura, 0.01f)
        assertTrue("RECIBO Nº 3" in p.textos)
        assertTrue("R$ 2.243,50" in p.textos)
        assertTrue("Este recibo não substitui nota fiscal." in p.textos)
        assertTrue(p.textos.any { it.startsWith("Recebedor") })
        assertTrue(p.textos.any { it.startsWith("Pagador: Maria") })

        val longo = curto.copy(observacoes = "Observação comprida. ".repeat(40))
        assertEquals(Tamanhos.A5_DEITADO.second, PdfRecibo(medidorAproximado).montar(longo).altura, 0.01f)

        val a4 = PdfRecibo(medidorAproximado).montar(curto, FormatoRecibo.A4)
        assertEquals(Tamanhos.A4.second, a4.altura, 0.01f)

        val semRodape = PdfRecibo(medidorAproximado).montar(curto.copy(rodape = false))
        assertFalse("Este recibo não substitui nota fiscal." in semRodape.textos)
    }

    @Test fun reciboComAssinaturas() {
        val r = Recibo(emissor = emissor, pagador = DadosCliente("Ana"), numero = 1, valor = 100, dataEmissao = hoje, assinaturaRecebedor = "ass1.png", assinaturaPagador = "ass2.png")
        val imagens = PdfRecibo(medidorAproximado).montar(r).ops.filterIsInstance<OpImagem>().map { it.arquivo }
        assertEquals(listOf("logo.png", "ass1.png", "ass2.png"), imagens)
    }

    @Test fun orcamentoComParcelasFotosEPeso() {
        val o = orcamento().copy(
            condicao = CondicaoPagamento(Ajuste("Sinal", taxa = 50.0), hoje, 2, hoje + 30),
            fotos = List(5) { Foto("foto-$it.jpg", if (it == 0) "Portão antigo" else "") },
        ).comItens(listOf(Item("Barra redonda", 4.0, "un", 0, 5.95)))
        val paginas = PdfOrcamento(medidorAproximado).montar(o)
        val t = paginas.flatMap { it.textos }
        assertTrue(t.toString(), "Portão antigo" in t)
        assertTrue(t.any { "Parcela 2 de 2" in it })
        assertTrue(t.any { "23,80 kg" in it })
        val fotos = paginas.flatMap { p -> p.ops.filterIsInstance<OpImagem>().filter { it.arquivo.endsWith(".jpg") } }
        assertEquals(o.fotos.map { it.arquivo }, fotos.map { it.arquivo })
        conferirAreaUtil(paginas)
    }

    /** Muitos tamanhos diferentes: nada sai da folha nem do cabeçalho de página. */
    @Test fun nadaSaiDaFolha() {
        for (n in 1..70) {
            val o = orcamento(n).copy(condicao = CondicaoPagamento(parcelas = n % 61), fotos = List(n % 13) { Foto("foto-$it.jpg", "Legenda comprida da foto ".repeat(n % 9)) }, observacoes = "Linha\n".repeat(n))
            conferirAreaUtil(PdfOrcamento(medidorAproximado).montar(o))
            val s = OrdemServico.deOrcamento(o, 1, hoje).copy(etapas = List(n) { Etapa("Etapa $it " + "bem comprida ".repeat(it % 12), it % 2 == 0) }, observacoes = "x ".repeat(n * 20))
            conferirAreaUtil(PdfOrdem(medidorAproximado).montar(s))
        }
    }

    private fun conferirAreaUtil(paginas: List<Pagina>) = paginas.forEachIndexed { i, p ->
        for (op in p.ops) when (op) {
            is OpTexto -> assertTrue("página ${i + 1}: ${op.texto} em ${op.y}", op.y - op.tamanho >= 39f - op.tamanho * 0.5f && op.y <= p.altura - 39f)
            is OpImagem -> assertTrue("página ${i + 1}: ${op.arquivo}", op.y >= 39f && op.y + op.altura <= p.altura - 39f && op.x >= 39f && op.x + op.largura <= p.largura - 39f)
            else -> {}
        }
        assertTrue("Página ${i + 1} de ${paginas.size}" in p.textos)
    }

    @Test fun ordemDeServico() {
        val s = OrdemServico.deOrcamento(orcamento(), 3, hoje).copy(etapas = listOf(Etapa("Medir", true), Etapa("Soldar")), assinaturaCliente = "ass.png", dataAssinatura = hoje)
        val p = PdfOrdem(medidorAproximado).montar(s).single()
        assertTrue("ORDEM DE SERVIÇO Nº 3" in p.textos)
        assertTrue("Medir" in p.textos && "Soldar" in p.textos)
        assertTrue("Assinado em 17/12/2026" in p.textos)
        assertTrue("sem valores", p.textos.none { "R$" in it })
        assertTrue("Cliente: Maria Souza" in p.textos)
        // Vazia também sai.
        assertEquals(1, PdfOrdem(medidorAproximado).montar(OrdemServico()).size)
    }
}
