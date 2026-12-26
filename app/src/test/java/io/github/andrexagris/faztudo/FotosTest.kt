package io.github.andrexagris.faztudo

import org.junit.Test
import org.robolectric.annotation.Config
import org.robolectric.RuntimeEnvironment

/** Desenha as telas novas e mudadas. Com -Pfotos=/pasta grava uma imagem de cada uma para olhar. */
class FotosTest : BaseTelas() {
    private var prefixo = ""
    private fun f(nome: String) = foto(prefixo + nome)

    private fun passeio() {
        exemplo()
        esperarTexto("Cobrança Pix"); f("01-inicio")
        rolarAte("Sobre"); f("02-inicio-fim")
        tocar("Orçamento", parte = true); esperarTexto("Maria Souza"); f("03-orcamentos")
        tocar("Ações do orçamento 7", parte = true); f("04-acoes")
        tocar("Mudar situação"); f("05-situacao"); tocar("Aprovado")
        tocar("Maria Souza", parte = true); esperarTexto("Itens"); f("06-orcamento")
        rolarAte("Novo item"); f("07-itens")
        rolarAte("Uma por mês"); f("08-parcelas")
        rolarAte("Adicionar fotos"); f("09-fotos")
        rolarAte("Abrir OS"); f("10-fim")
        tocar("Do catálogo"); f("11-catalogo-folha"); tocar("Hora de solda", parte = true); tocar("Adicionar")
        tocar("Hora de solda", parte = true); f("12-item"); tocar("Pronto")
        tocar("Cobrar Pix"); esperarTexto("Copiar código"); f("13-pix")
        rolarAte("Copiar código"); f("14-pix-qr"); rolarAte("Compartilhar QR Code"); f("15-pix-fim")
        voltar(); tocar("Abrir OS"); esperarTexto("Etapas"); f("16-ordem")
        rolarAte("Compartilhar PDF"); f("17-ordem-fim")
    }

    private fun outras() {
        exemplo()
        tocar("Ordem de serviço", parte = true); esperarTexto("Maria Souza"); f("20-ordens")
        tocar("Nova ordem de serviço"); f("21-nova-ordem"); voltar(); tocar("Ordem de serviço", parte = true)
        tocar("Maria Souza", parte = true); esperarTexto("Medir no local"); tocar("Editar etapa Pintar"); f("22-etapa"); tocar("Pronto")
        voltar(); voltar()
        tocar("Peso de metal", parte = true); esperarTexto("Superfície para pintura"); f("23-peso")
        rolarAte("Levar para um orçamento"); f("24-peso-fim")
        tocar("Levar para um orçamento"); f("25-levar"); voltar()
        tocar("Configurações"); f("26-config"); rolarAte("Itens e serviços"); tocar("Itens e serviços", parte = true); esperarTexto("Hora de solda"); f("27-catalogo")
        tocar("Hora de solda", parte = true); esperarTexto("Valor unitário"); f("28-item-catalogo")
    }

    @Test fun normal() = passeio()
    @Test fun normalOutras() = outras()
    @Config(qualifiers = "w320dp-h568dp-xhdpi") @Test fun telaPequenaLetraGrande() { letra(1.3f); prefixo = "p-"; passeio() }
    @Config(qualifiers = "w320dp-h568dp-xhdpi") @Test fun telaPequenaLetraGrandeOutras() { letra(1.3f); prefixo = "p-"; outras() }
    @Config(qualifiers = "w832dp-h384dp-land-xhdpi") @Test fun deitado() { prefixo = "d-"; passeio() }

    private fun letra(escala: Float) { RuntimeEnvironment.setFontScale(escala); recriar() }
}
