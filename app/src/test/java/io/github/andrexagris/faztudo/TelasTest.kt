package io.github.andrexagris.faztudo

import android.content.ClipboardManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasContentDescription
import io.github.andrexagris.faztudo.logica.Categoria
import io.github.andrexagris.faztudo.logica.Item
import io.github.andrexagris.faztudo.logica.Orcamento
import io.github.andrexagris.faztudo.logica.Pix
import io.github.andrexagris.faztudo.logica.StatusOrcamento
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Os caminhos novos do começo ao fim, no app inteiro. */
class TelasTest : BaseTelas() {
    private fun colado() = app.getSystemService(ClipboardManager::class.java).primaryClip!!.getItemAt(0).text.toString()

    @Test fun inicioTemUmSoBotaoDeConfiguracoes() {
        esperarTexto("Cobrança Pix")
        assertEquals(1, tela.onAllNodes(hasContentDescription("Configurações") or androidx.compose.ui.test.hasText("Configurações")).fetchSemanticsNodes().size)
        tocar("Configurações")
        tocar("Itens e serviços", parte = true)
        esperarTexto("Catálogo vazio")
    }

    @Test fun pixSozinhoSemCadastroNenhum() {
        tocar("Cobrança Pix", parte = true)
        esperarTexto("Digite a chave Pix para gerar o código.")
        digitar("Chave Pix", "(47) 99999-0000")
        esperarTexto("Celular: +5547999990000")
        digitar("Nome", "José")
        digitar("Cidade", "Joinville")
        digitar("Valor", "150")
        tocar("Copiar código")
        val c = colado()
        assertTrue(c, "540" + "6150.00" in c && "+5547999990000" in c && "6009Joinville" in c)
        assertEquals(c.takeLast(4), Pix.crc16(c.dropLast(4)))
        recriar()
        assertTrue(existe("Pague R$ 150,00"))
        digitar("Chave Pix", "abc")
        esperarTexto("Não parece uma chave Pix")
        assertFalse(existe("Copiar código"))
    }

    @Test fun pixDoOrcamentoOfereceTotalSinalEParcelas() {
        exemplo()
        tocar("Orçamento", parte = true)
        esperarTexto("Maria Souza")
        tocar("Ações do orçamento 7", parte = true)
        tocar("Cobrar com Pix")
        esperarTexto("Do orçamento nº 7")
        assertTrue(existe("Total: R$ 1.040,00") && existe("Parcela 1 de 2: R$ 312,00") && existe("Parcela 2 de 2: R$ 312,00"))
        tocar("Sinal: R$ 416,00")
        esperarTexto("Pague R$ 416,00")
        tocar("Copiar código")
        assertTrue("ORCAMENTO7" in colado())
    }

    @Test fun situacaoFiltraEMudaNaLista() {
        exemplo()
        tocar("Orçamento", parte = true)
        esperarTexto("Aprovados (1)")
        tocar("Aprovados (1)")
        assertTrue(existe("Maria Souza") && !existe("Pedro Lima"))
        tocar("Todos (2)")
        tocar("Ações do orçamento 8", parte = true)
        tocar("Mudar situação")
        tocar("Concluído")
        esperarTexto("Concluídos (1)")
        assertEquals(StatusOrcamento.Concluido, runBlocking { repo.orcamento(2)!!.status })
    }

    @Test fun duplicadoVoltaARascunho() {
        exemplo()
        tocar("Orçamento", parte = true)
        tocar("Ações do orçamento 7", parte = true)
        tocar("Duplicar")
        esperarTexto("Itens")
        tocar("Salvar", indice = 0)
        esperar("salvar") { runBlocking { repo.orcamentos.first().size } == 3 }
        val o = runBlocking { repo.orcamento(3)!! }
        assertEquals(StatusOrcamento.Rascunho, o.status)
        assertEquals(9, o.numero)
        assertEquals(null, o.condicao.dataSinal)
        assertEquals(2, o.condicao.parcelas)
    }

    @Test fun orcamentoNovoComCatalogoESobreviveAoGirar() {
        exemplo()
        tocar("Orçamento", parte = true)
        tocar("Novo orçamento")
        tocar("Do catálogo")
        tocar("Hora de solda", parte = true)
        tocar("Pintura eletrostática", parte = true)
        tocar("Adicionar 2 itens")
        esperarTexto("Hora de solda")
        digitar("Nome", "Carla")
        recriar()
        assertTrue(existe("Hora de solda") && existe("Carla"))
        tocar("Hora de solda", parte = true)
        esperarTexto("Este item está no seu catálogo.")
        digitar("Descrição", "Corte a laser")
        tocar("Guardar no catálogo")
        esperar("catálogo") { runBlocking { repo.catalogo.first().size } == 3 }
        tocar("Pronto")
        tocar("Salvar", indice = 0)
        esperar("salvar") { runBlocking { repo.orcamentos.first().size } == 3 }
        val o = runBlocking { repo.orcamento(3)!! }
        assertEquals(listOf("Corte a laser", "Pintura eletrostática"), o.itens.map { it.descricao })
        assertEquals(12500L, o.total)
    }

    @Test fun avisoDaSuperficieDoPerfilU() {
        runBlocking { repo.adicionarPeca(io.github.andrexagris.faztudo.logica.Peca("u_laminado", "aco", 7850.0, "U 4\" × 10,8 kg/m", emptyMap(), 6.0, 2, 10.8)) }
        tocar("Peso de metal", parte = true)
        esperarTexto("Superfície para pintura"); esperarTexto("Perfil U 4\" × 10,8 kg/m vêm de uma tabela do padrão americano"); foto("60-aviso-superficie")
        // Na escolha da medida, as quatro linhas ficam marcadas.
        tocar("Adicionar peça", indice = 1); tocar("U laminado", parte = true); tocar("Aço carbono", parte = true)
        esperarTexto("superfície não conferida"); esperarTexto("Só muda a superfície para pintura"); foto("61-u-laminado")
    }

    @Test fun pecasVaoParaOrcamentoNovoEExistente() {
        exemplo()
        tocar("Peso de metal", parte = true)
        esperarTexto("Superfície para pintura")
        // Barras: 4 × 6 m × 0,0399; W 200 × 26,6; chapa 2 × 1,2 × 2 faces.
        assertTrue(existe("m²"))
        tocar("Levar para um orçamento")
        tocar("Chapa lisa", parte = true, indice = 1)
        tocar("Nº 8 · Pedro Lima", parte = true)
        esperarTexto("2 peças adicionadas. Faltam os valores.")
        assertEquals("nada salvo ainda", 1, runBlocking { repo.orcamento(2)!!.itens.size })
        recriar()
        tocar("Salvar", indice = 0)
        esperar("salvar") { runBlocking { repo.orcamento(2)!!.itens.size } == 3 }
        val itens = runBlocking { repo.orcamento(2)!!.itens }
        assertEquals(4.0, itens[1].quantidade, 0.0)
        assertEquals(4 * 6 * 0.994, itens[1].peso!!, 1e-6)
        assertEquals(0L, itens[1].valorUnitario)
        assertTrue(itens[2].descricao, "W 200 × 26,6" in itens[2].descricao)
    }

    @Test fun ordemAPartirDoOrcamentoComEtapas() {
        exemplo()
        tocar("Ordem de serviço", parte = true)
        tocar("Nova ordem de serviço")
        tocar("Nº 7 · Maria Souza", parte = true)
        esperarTexto("Do orçamento nº 7")
        esperarTexto("0 de 2 feitas")
        tocar("Portão basculante com motor")
        esperarTexto("1 de 2 feitas")
        digitar("Nova etapa", "Entregar")
        tocar("Adicionar etapa")
        tocar("Editar etapa Entregar")
        tocar("Subir")
        tocar("Pronto")
        recriar()
        tocar("Salvar", indice = 0)
        esperar("salvar") { runBlocking { repo.ordens.first().size } == 2 }
        val o = runBlocking { repo.ordem(2)!! }
        assertEquals(listOf("Portão basculante com motor" to true, "Entregar" to false, "Pintura" to false), o.etapas.map { it.texto to it.feita })
        assertEquals(2, o.numero)
        esperarTexto("Ordem de serviço salva.")
        voltar()
        esperarTexto("1 de 3 etapas")
    }

    @Test fun sairSemSalvarPergunta() {
        tocar("Ordem de serviço", parte = true)
        tocar("Nova ordem de serviço")
        digitar("Nova etapa", "Medir")
        tocar("Adicionar etapa")
        voltar()
        assertTrue(existe("Salvar as alterações?"))
        assertEquals(0, runBlocking { repo.ordens.first().size })
    }

    @Test fun comprimentoSaiDoPeso() {
        tocar("Peso de metal", parte = true)
        tocar("Adicionar peça", parte = true)
        tocar("Redonda", parte = true)
        tocar("Aço carbono", parte = true)
        tocar("Medida livre", parte = true)
        digitar("Diâmetro", "25,4")
        tocar("Continuar")
        tocar("Sei o peso")
        digitar("Peso total", "47,73")
        digitar("Quantidade", "2")
        // 47,73 kg em 2 barras de 3,978 kg/m = 6 m cada
        esperarTexto("Comprimento de cada uma das 2 peças")
        assertTrue(existe("6 m") || existe("5,999 m"))
        recriar()
        tocar("Ver resumo")
        tocar("Adicionar à lista")
        esperar("peça") { runBlocking { repo.pecas.first().size } == 1 }
        val p = runBlocking { repo.pecas.first().single().dados }
        assertEquals(47.73, p.subtotal, 1e-6)
        assertEquals(6.0, p.comprimento, 0.01)
    }

    @Test fun doisToquesEmSalvarNaoDuplicam() {
        tocar("Orçamento", parte = true)
        tocar("Novo orçamento")
        digitar("Nome", "Carla")
        val salvar = tela.onAllNodes(hasContentDescription("Salvar"))[0].fetchSemanticsNode().config[SemanticsActions.OnClick].action!!
        tela.runOnUiThread { salvar(); salvar(); salvar() }
        esperar("salvar") { runBlocking { repo.orcamentos.first().isNotEmpty() } }
        assentar(); Thread.sleep(300); assentar()
        assertEquals(1, runBlocking { repo.orcamentos.first().size })
    }

    @Test fun voltarDuasVezesNaoFechaATelaInicial() {
        tocar("Conversor", parte = true)
        val voltar = tela.onAllNodes(hasContentDescription("Voltar"))[0].fetchSemanticsNode().config[SemanticsActions.OnClick].action!!
        tela.runOnUiThread { voltar(); voltar(); voltar() }
        assentar()
        assertTrue(existe("Cobrança Pix"))
    }

    @Test fun listaCompridaMostraAosPoucos() {
        runBlocking { repeat(95) { repo.salvarOrcamento(null, Orcamento(numero = it + 1)) } }
        tocar("Orçamento", parte = true)
        esperarTexto("Faltam 55")
        tocar("Mostrar mais", parte = true)
        esperarTexto("Faltam 15")
        tocar("Mostrar mais", parte = true)
        assertTrue(existe("Nº 1 · Sem nome") && !existe("Mostrar mais"))
    }

    @Test fun orcamentoEnormeNaoDerrubaOApp() {
        val item = Item("Item com uma descrição de tamanho comum, cor preta")
        runBlocking { repo.salvarOrcamento(null, Orcamento(numero = 1, categorias = listOf(Categoria("", List(1500) { item })))) }
        val o = runBlocking { repo.orcamento(1)!! }
        val guardar = io.github.andrexagris.faztudo.ui.guardarEmJson(Orcamento.serializer())
        val escopo = androidx.compose.runtime.saveable.SaverScope { true }
        assertEquals(null, with(guardar) { escopo.save(o) })
        val pequeno = o.copy(categorias = emptyList())
        assertEquals(pequeno, guardar.restore(with(guardar) { escopo.save(pequeno) }!!))
    }
}
