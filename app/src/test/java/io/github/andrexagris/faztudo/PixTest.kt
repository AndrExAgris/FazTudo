package io.github.andrexagris.faztudo

import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import io.github.andrexagris.faztudo.logica.CobrancaPix
import io.github.andrexagris.faztudo.logica.Pix
import io.github.andrexagris.faztudo.logica.QrCode
import io.github.andrexagris.faztudo.logica.TipoChavePix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Conferência com os manuais do Banco Central: Manual de Padrões para Iniciação do Pix e Manual do BR Code. */
class PixTest {
    private val uuid = "123e4567-e12b-12d1-a456-426655440000"

    /** Exemplos completos publicados pelo Banco Central, com o CRC oficial nos 4 últimos caracteres. */
    private val oficiais = listOf(
        ESTATICO,
        "00020104141234567890123426580014BR.GOV.BCB.PIX0136123e4567-e12b-12d1-a456-42665544000027300012BR.COM.OUTRO011001234567895204000053039865406123.455802BR5917NOME DO RECEBEDOR6008BRASILIA61087007490062190515RP12345678-201980390012BR.COM.OUTRO01190123.ABCD.3456.WXYZ6304AD38",
        "00020101021226700014br.gov.bcb.pix2548pix.example.com/8b3da2f39a4140d1a91abd93113bd4415204000053039865802BR5913Fulano de Tal6008BRASILIA62070503***630464E4",
        "00020126180014br.gov.bcb.pix5204000053039865802BR5913Fulano de Tal6008BRASILIA62070503***80740014br.gov.bcb.pix2552pix.example.com/rec/2353c790eefb11eaadc10242ac1200026304F2DA",
        "00020126580014br.gov.bcb.pix0136123e4567-e12b-12d1-a456-4266554400005204000053039865406100.505802BR5913Fulano de Tal6008BRASILIA62070503***80740014br.gov.bcb.pix2552pix.example.com/rec/2353c790eefb11eaadc10242ac12000263042875",
    )

    @Test fun crcDosExemplosOficiais() {
        for (e in oficiais) assertEquals(e.takeLast(4), Pix.crc16(e.dropLast(4)))
        assertEquals("29B1", Pix.crc16("123456789")) // valor de conferência do CRC-16/CCITT-FALSE
    }

    @Test fun montaIgualAoExemploOficial() = assertEquals(ESTATICO, Pix.montar(CobrancaPix(uuid, "Fulano de Tal", "BRASILIA")))

    /** Lê os campos no formato id, tamanho, valor, até o fim: qualquer tamanho errado quebra a leitura. */
    private fun campos(t: String): Map<String, String> {
        val r = linkedMapOf<String, String>()
        var i = 0
        while (i < t.length) {
            val n = t.substring(i + 2, i + 4).toInt()
            assertNull("campo repetido", r.put(t.substring(i, i + 2), t.substring(i + 4, i + 4 + n)))
            i += 4 + n
        }
        assertEquals(t.length, i)
        return r
    }

    @Test fun cobrancaCompletaTemOsCamposDoManual() {
        val codigo = Pix.montar(CobrancaPix("silva@exemplo.com", "Serralheria São José e Filhos Ltda", "São José dos Pinhais", 123456, "Orçamento nº 7: portão", "ORCAMENTO7"))
        val c = campos(codigo)
        assertEquals(listOf("00", "26", "52", "53", "54", "58", "59", "60", "62", "63"), c.keys.toList())
        assertEquals("01", c["00"])
        assertEquals(mapOf("00" to "br.gov.bcb.pix", "01" to "silva@exemplo.com", "02" to "Orcamento no 7: portao"), campos(c["26"]!!))
        assertEquals("0000", c["52"])
        assertEquals("986", c["53"])
        assertEquals("1234.56", c["54"])
        assertEquals("BR", c["58"])
        assertEquals("Serralheria Sao Jose e Fi", c["59"])
        assertEquals("Sao Jose dos Pi", c["60"])
        assertEquals("ORCAMENTO7", campos(c["62"]!!)["05"])
        assertEquals(Pix.crc16(codigo.dropLast(4)), c["63"])
    }

    @Test fun limites() {
        val c = CobrancaPix(uuid, "Ana", "Joinville")
        assertEquals("0.01", campos(Pix.montar(c.copy(valor = 1)))["54"])
        assertEquals("9999999999.99", campos(Pix.montar(c.copy(valor = Pix.MAX_VALOR)))["54"])
        assertNull(campos(Pix.montar(c))["54"])
        assertThrows(IllegalArgumentException::class.java) { Pix.montar(c.copy(valor = Pix.MAX_VALOR + 1)) }
        assertThrows(IllegalArgumentException::class.java) { Pix.montar(c.copy(valor = -1)) }
        assertThrows(IllegalArgumentException::class.java) { Pix.montar(c.copy(chave = "")) }
        assertThrows(IllegalArgumentException::class.java) { Pix.montar(c.copy(nome = "  ")) }
        assertThrows(IllegalArgumentException::class.java) { Pix.montar(c.copy(cidade = "😀")) }
        // Descrição enorme nunca passa do espaço do campo 26, nem com a maior chave aceita.
        for (chave in listOf(uuid, "a".repeat(65) + "@exemplo.com", "+5547999990000")) {
            val conta = campos(Pix.montar(c.copy(chave = chave, descricao = "descrição ".repeat(30))))["26"]!!
            assertTrue(conta.length <= 99)
            assertEquals(chave, campos(conta)["01"])
        }
        assertEquals("***", campos(campos(Pix.montar(c.copy(identificador = "º !")))["62"]!!)["05"]!!.replace("o", "***"))
    }

    @Test fun reconheceAsChaves() {
        fun so(t: String, tipo: TipoChavePix, chave: String) {
            assertEquals(t, listOf(tipo), Pix.tiposPossiveis(t))
            assertEquals(chave, Pix.normalizar(t, tipo))
        }
        so("529.982.247-25", TipoChavePix.Cpf, "52998224725")
        so("11.222.333/0001-81", TipoChavePix.Cnpj, "11222333000181")
        so("12.ABC.345/01DE-35", TipoChavePix.Cnpj, "12ABC34501DE35") // exemplo do CNPJ alfanumérico
        so("(47) 99999-0000", TipoChavePix.Telefone, "+5547999990000")
        so("+55 47 99999-0000", TipoChavePix.Telefone, "+5547999990000")
        so(" Silva@Exemplo.com ", TipoChavePix.Email, "silva@exemplo.com")
        so(uuid.uppercase(), TipoChavePix.Aleatoria, uuid)
        for (ruim in listOf("", "abc", "529.982.247-26", "11.222.333/0001-80", "4799990000", "a@b", "+1 555 999 9999", "123e4567")) assertTrue(ruim, Pix.tiposPossiveis(ruim).isEmpty())
        // Um CPF válido com cara de celular: os dois tipos, para a pessoa dizer qual é.
        val ambiguo = (10_000_000..99_999_999).asSequence().map { "479$it" }.first { TipoChavePix.Cpf in Pix.tiposPossiveis(it) }
        assertEquals(listOf(TipoChavePix.Cpf, TipoChavePix.Telefone), Pix.tiposPossiveis(ambiguo))
    }

    @Test fun cidadeSemUf() {
        for (t in listOf("Joinville/SC", "Joinville - SC", "Joinville, SC", "Joinville")) assertEquals("Joinville", Pix.cidade(t))
        assertEquals("", Pix.cidade(""))
        assertEquals("São João d'Aliança", Pix.cidade("São João d'Aliança/GO"))
    }

    private fun ler(qr: QrCode, escala: Int): String {
        val lado = (qr.lado + 2 * QrCode.MARGEM) * escala
        val pixels = IntArray(lado * lado) { i ->
            val x = i % lado / escala - QrCode.MARGEM
            val y = i / lado / escala - QrCode.MARGEM
            if (x in 0 until qr.lado && y in 0 until qr.lado && qr.escuro(x, y)) 0 else 0xFFFFFF
        }
        return QRCodeReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(lado, lado, pixels)))).text
    }

    @Test fun oQrCodeLidoDeVoltaEIgualAoCodigo() {
        val codigos = oficiais + Pix.montar(CobrancaPix("silva@exemplo.com", "José", "Joinville", 224350, "Orçamento 7", "ORCAMENTO7")) +
            Pix.montar(CobrancaPix("a".repeat(65) + "@exemplo.com", "N".repeat(40), "C".repeat(40), Pix.MAX_VALOR, "d".repeat(99), "I".repeat(40)))
        for (c in codigos) for (escala in listOf(3, 8)) assertEquals(c, ler(QrCode.gerar(c), escala))
    }

    private companion object {
        const val ESTATICO = "00020126580014br.gov.bcb.pix0136123e4567-e12b-12d1-a456-4266554400005204000053039865802BR5913Fulano de Tal6008BRASILIA62070503***63041D3D"
    }
}
