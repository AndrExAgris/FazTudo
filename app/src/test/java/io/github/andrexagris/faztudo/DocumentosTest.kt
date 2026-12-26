package io.github.andrexagris.faztudo

import io.github.andrexagris.faztudo.logica.Ajuste
import io.github.andrexagris.faztudo.logica.Categoria
import io.github.andrexagris.faztudo.logica.CondicaoPagamento
import io.github.andrexagris.faztudo.logica.DadosCliente
import io.github.andrexagris.faztudo.logica.DadosEmissor
import io.github.andrexagris.faztudo.logica.Etapa
import io.github.andrexagris.faztudo.logica.Item
import io.github.andrexagris.faztudo.logica.ItemCatalogo
import io.github.andrexagris.faztudo.logica.MAX_PARCELAS
import io.github.andrexagris.faztudo.logica.Orcamento
import io.github.andrexagris.faztudo.logica.OrdemServico
import io.github.andrexagris.faztudo.logica.StatusOrcamento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DocumentosTest {
    private fun dia(a: Int, m: Int, d: Int) = LocalDate.of(a, m, d).toEpochDay()
    private fun de(total: Long, c: CondicaoPagamento) = Orcamento(categorias = listOf(Categoria(itens = listOf(Item("Portão", 1.0, "un", total)))), condicao = c)

    @Test fun sinalEParcelasSomamOTotal() {
        val o = de(100_001, CondicaoPagamento(Ajuste("Sinal", taxa = 30.0), dia(2026, 12, 26), 3, dia(2027, 1, 31)))
        val p = o.pagamentos()
        assertEquals(listOf("Sinal", "Parcela 1 de 3", "Parcela 2 de 3", "Parcela 3 de 3"), p.map { it.nome })
        assertEquals(listOf(30_000L, 23_335L, 23_333L, 23_333L), p.map { it.valor })
        // Dia 31 num mês curto cai no último dia, sem empurrar os meses seguintes.
        assertEquals(listOf(dia(2026, 12, 26), dia(2027, 1, 31), dia(2027, 2, 28), dia(2027, 3, 31)), p.map { it.vencimento })
        for (total in listOf(1L, 2L, 99L, 100L, 1_234_567L)) for (taxa in listOf(0.0, 33.33, 100.0)) for (n in listOf(0, 1, 2, 7, MAX_PARCELAS, 500)) {
            val x = de(total, CondicaoPagamento(Ajuste("Sinal", taxa = taxa), null, n))
            if (x.condicao.ativa) assertEquals("$total $taxa $n", total, x.pagamentos().sumOf { it.valor })
            assertTrue(x.pagamentos().all { it.valor > 0 })
        }
    }

    @Test fun sinalSozinhoValorFixoECasosVazios() {
        assertEquals(listOf("Sinal" to 20_000L, "Restante" to 30_000L), de(50_000, CondicaoPagamento(Ajuste("Sinal", false, valor = 20_000))).pagamentos().map { it.nome to it.valor })
        // Sinal maior que o total vale o total.
        assertEquals(listOf("Sinal" to 50_000L), de(50_000, CondicaoPagamento(Ajuste("Sinal", false, valor = 90_000), parcelas = 3)).pagamentos().map { it.nome to it.valor })
        assertTrue(de(0, CondicaoPagamento(parcelas = 3)).pagamentos().isEmpty())
        assertTrue(de(50_000, CondicaoPagamento()).pagamentos().isEmpty())
        assertTrue(de(50_000, CondicaoPagamento(parcelas = 2)).copy(desconto = Ajuste("Desconto", taxa = 150.0)).pagamentos().isEmpty())
    }

    @Test fun itensNovosEntramNoFim() {
        val item = ItemCatalogo("Pintura", "m²", 3500).paraItem()
        assertEquals(Item("Pintura", 1.0, "m²", 3500), item)
        val o = Orcamento(categorias = listOf(Categoria("A", listOf(Item("1"))), Categoria("B", listOf(Item("2")))))
        assertEquals(listOf(listOf("1"), listOf("2", "Pintura")), o.comItens(listOf(item)).categorias.map { c -> c.itens.map { it.descricao } })
        assertEquals(1, Orcamento(categorias = emptyList()).comItens(listOf(item)).itens.size)
    }

    @Test fun situacaoDesconhecidaViraRascunho() {
        assertEquals(StatusOrcamento.Aprovado, StatusOrcamento.deId("aprovado"))
        assertEquals(StatusOrcamento.Rascunho, StatusOrcamento.deId("outra"))
        assertEquals(StatusOrcamento.Rascunho, StatusOrcamento.deId(null))
    }

    @Test fun ordemAPartirDoOrcamento() {
        val o = Orcamento(
            emissorId = 3, emissor = DadosEmissor("Silva", assinatura = "ass.png"), cliente = DadosCliente("Maria"), numero = 7, inicio = 10, fim = 20,
            categorias = listOf(Categoria("Fabricação", listOf(Item("Portão", 2.0, "m²", 45000), Item(" "))), Categoria("Instalação", listOf(Item("Mão de obra", 1.5, "h", 6000)))),
        )
        val s = OrdemServico.deOrcamento(o, 4, 100)
        assertEquals("Fabricação\n2 m²: Portão\nInstalação\n1,5 h: Mão de obra", s.servico)
        assertEquals(listOf("Fabricação", "Instalação"), s.etapas.map { it.texto })
        assertEquals(listOf<Any?>(3L, "Maria", 4, 7, 100L, 10L, 20L, "ass.png"), listOf(s.emissorId, s.cliente.nome, s.numero, s.orcamentoNumero, s.abertura, s.inicio, s.fim, s.assinaturaResponsavel))
        val semCategoria = OrdemServico.deOrcamento(o.copy(categorias = listOf(Categoria(itens = listOf(Item("Portão"), Item("Pintura"))))), 1, 0)
        assertEquals(listOf("Portão", "Pintura"), semCategoria.etapas.map { it.texto })
        assertTrue(OrdemServico.deOrcamento(Orcamento(), 1, 0).run { servico.isEmpty() && etapas.isEmpty() })
    }

    @Test fun andamentoDaOrdem() {
        assertEquals("", OrdemServico().andamento)
        assertEquals("0 de 1 etapa", OrdemServico(etapas = listOf(Etapa("a"))).andamento)
        assertEquals("1 de 2 etapas", OrdemServico(etapas = listOf(Etapa("a", true), Etapa("b"))).andamento)
        assertEquals("Todas as etapas feitas", OrdemServico(etapas = listOf(Etapa("a", true))).andamento)
    }
}
