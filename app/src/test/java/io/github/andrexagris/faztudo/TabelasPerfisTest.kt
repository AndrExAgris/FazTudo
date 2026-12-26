package io.github.andrexagris.faztudo

import io.github.andrexagris.faztudo.logica.Bitolas
import io.github.andrexagris.faztudo.logica.Metal
import io.github.andrexagris.faztudo.logica.Peca
import io.github.andrexagris.faztudo.logica.Perfil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Conferência das tabelas de perfis com os catálogos, linha a linha. Os números daqui foram copiados dos PDFs dos
 * fabricantes, e não do bitolas.json: se alguém editar a tabela errado, o teste acusa.
 */
class TabelasPerfisTest {
    private val bitolas = Bitolas.ler(File("src/main/assets/bitolas.json").readText())
    private fun linhas(p: Perfil) = bitolas.tabela(p)!!.bitolas.associateBy { it.nome }

    /** Gerdau, Perfis Estruturais, Tabela de Bitolas (10/18): bitola | kg/m | d | bf | tw | tf | m²/m. */
    private val gerdauW = """
        W 150 × 13,0|13,0|148|100|4,3|4,9|0,67
        W 150 × 18,0|18,0|153|102|5,8|7,1|0,69
        W 150 × 22,5|22,5|152|152|5,8|6,6|0,88
        W 150 × 24,0|24,0|160|102|6,6|10,3|0,69
        W 150 × 29,8|29,8|157|153|6,6|9,3|0,90
        W 150 × 37,1|37,1|162|154|8,1|11,6|0,91
        W 200 × 15,0|15,0|200|100|4,3|5,2|0,77
        W 200 × 19,3|19,3|203|102|5,8|6,5|0,79
        W 200 × 22,5|22,5|206|102|6,2|8,0|0,79
        W 200 × 26,6|26,6|207|133|5,8|8,4|0,92
        W 200 × 31,3|31,3|210|134|6,4|10,2|0,93
        W 200 × 35,9|35,9|201|165|6,2|10,2|1,03
        W 200 × 41,7|41,7|205|166|7,2|11,8|1,04
        W 200 × 46,1|46,1|203|203|7,2|11,0|1,19
        W 200 × 52,0|52,0|206|204|7,9|12,6|1,19
        W 200 × 59,0|59,0|210|205|9,1|14,2|1,20
        W 200 × 71,0|71,0|216|206|10,2|17,4|1,22
        W 200 × 86,0|86,0|222|209|13,0|20,6|1,23
        W 250 × 17,9|17,9|251|101|4,8|5,3|0,88
        W 250 × 22,3|22,3|254|102|5,8|6,9|0,89
        W 250 × 25,3|25,3|257|102|6,1|8,4|0,89
        W 250 × 28,4|28,4|260|102|6,4|10,0|0,90
        W 250 × 32,7|32,7|258|146|6,1|9,1|1,07
        W 250 × 38,5|38,5|262|147|6,6|11,2|1,08
        W 250 × 44,8|44,8|266|148|7,6|13,0|1,09
        W 250 × 73,0|73,0|253|254|8,6|14,2|1,48
        W 250 × 80,0|80,0|256|255|9,4|15,6|1,49
        W 250 × 89,0|89,0|260|256|10,7|17,3|1,50
        W 250 × 101,0|101,0|264|257|11,9|19,6|1,51
        W 250 × 115,0|115,0|269|259|13,5|22,1|1,53
        W 310 × 21,0|21,0|303|101|5,1|5,7|0,98
        W 310 × 23,8|23,8|305|101|5,6|6,7|0,99
        W 310 × 28,3|28,3|309|102|6,0|8,9|1,00
        W 310 × 32,7|32,7|313|102|6,6|10,8|1,00
        W 310 × 38,7|38,7|310|165|5,8|9,7|1,25
        W 310 × 44,5|44,5|313|166|6,6|11,2|1,26
        W 310 × 52,0|52,0|317|167|7,6|13,2|1,27
        W 310 × 97,0|97,0|308|305|9,9|15,4|1,79
        W 310 × 107,0|107,0|311|306|10,9|17,0|1,80
        W 310 × 117,0|117,0|314|307|11,9|18,7|1,80
        W 360 × 32,9|32,9|349|127|5,8|8,5|1,17
        W 360 × 39,0|39,0|353|128|6,5|10,7|1,18
        W 360 × 44,6|44,6|352|171|6,9|9,8|1,35
        W 360 × 51,0|51,0|355|171|7,2|11,6|1,36
        W 360 × 58,0|58,0|358|172|7,9|13,1|1,37
        W 360 × 64,0|64,0|347|203|7,7|13,5|1,46
        W 360 × 72,0|72,0|350|204|8,6|15,1|1,47
        W 360 × 79,0|79,0|354|205|9,4|16,8|1,48
        W 360 × 91,0|91,0|353|254|9,5|16,4|1,68
        W 360 × 101,0|101,0|357|255|10,5|18,3|1,68
        W 360 × 110,0|110,0|360|256|11,4|19,9|1,69
        W 360 × 122,0|122,0|363|257|13,0|21,7|1,70
        W 410 × 38,8|38,8|399|140|6,4|8,8|1,32
        W 410 × 46,1|46,1|403|140|7,0|11,2|1,33
        W 410 × 53,0|53,0|403|177|7,5|10,9|1,48
        W 410 × 60,0|60,0|407|178|7,7|12,8|1,49
        W 410 × 67,0|67,0|410|179|8,8|14,4|1,50
        W 410 × 75,0|75,0|413|180|9,7|16,0|1,51
        W 410 × 85,0|85,0|417|181|10,9|18,2|1,52
        W 460 × 52,0|52,0|450|152|7,6|10,8|1,47
        W 460 × 60,0|60,0|455|153|8,0|13,3|1,49
        W 460 × 68,0|68,0|459|154|9,1|15,4|1,50
        W 460 × 74,0|74,0|457|190|9,0|14,5|1,64
        W 460 × 82,0|82,0|460|191|9,9|16,0|1,64
        W 460 × 89,0|89,0|463|192|10,5|17,7|1,65
        W 460 × 97,0|97,0|466|193|11,4|19,0|1,66
        W 460 × 106,0|106,0|469|194|12,6|20,6|1,67
        W 530 × 66,0|66,0|525|165|8,9|11,4|1,67
        W 530 × 72,0|72,0|524|207|9,0|10,9|1,84
        W 530 × 74,0|74,0|529|166|9,7|13,6|1,68
        W 530 × 82,0|82,0|528|209|9,5|13,3|1,85
        W 530 × 85,0|85,0|535|166|10,3|16,5|1,69
        W 530 × 92,0|92,0|533|209|10,2|15,6|1,86
        W 530 × 101,0|101,0|537|210|10,9|17,4|1,86
        W 530 × 109,0|109,0|539|211|11,6|18,8|1,87
        W 610 × 101,0|101,0|603|228|10,5|14,9|2,07
        W 610 × 113,0|113,0|608|228|11,2|17,3|2,08
        W 610 × 125,0|125,0|612|229|11,9|19,6|2,09
        W 610 × 140,0|140,0|617|230|13,1|22,2|2,10
        W 610 × 155,0|155,0|611|324|12,7|19,0|2,47
        W 610 × 174,0|174,0|616|325|14,0|21,6|2,48
    """.trimIndent().lines().map { it.split("|") }

    /** Gerdau, lâmina Cantoneiras de Abas Iguais: aba | espessura | kg/m. */
    private val gerdauCantoneira = """
        1/2" 1/8" 0.55; 5/8" 1/8" 0.71; 3/4" 1/8" 0.87; 7/8" 1/8" 1.04
        1" 1/8" 1.19; 1" 3/16" 1.73; 1" 1/4" 2.22
        1_1/4" 1/8" 1.50; 1_1/4" 3/16" 2.20; 1_1/4" 1/4" 2.86
        1_1/2" 1/8" 1.83; 1_1/2" 3/16" 2.68; 1_1/2" 1/4" 3.48
        1_3/4" 1/8" 2.14; 1_3/4" 3/16" 3.15; 1_3/4" 1/4" 4.12
        2" 1/8" 2.46; 2" 3/16" 3.63; 2" 1/4" 4.74; 2" 5/16" 5.83; 2" 3/8" 6.99
        2_1/2" 3/16" 4.57; 2_1/2" 1/4" 6.10; 2_1/2" 5/16" 7.44; 2_1/2" 3/8" 8.78
        3" 1/4" 7.29; 3" 5/16" 9.07; 3" 3/8" 10.71; 3" 1/2" 14.00
        4" 1/4" 9.81; 4" 5/16" 12.19; 4" 3/8" 14.57; 4" 1/2" 19.03
    """.trimIndent().split(";", "\n").map { it.trim().split(" ") }

    /** ArcelorMittal, Perfis e Barras (08/2017), a segunda fonte: mesmas linhas. */
    private val arcelorCantoneira = mapOf(
        "1/2\" × 1/8\"" to 0.55, "1\" × 1/8\"" to 1.19, "1\" × 3/16\"" to 1.73, "1 1/4\" × 1/8\"" to 1.53, "1 1/2\" × 3/16\"" to 2.69,
        "1 3/4\" × 1/4\"" to 4.14, "2\" × 1/4\"" to 4.75, "2 1/2\" × 5/16\"" to 7.45, "3\" × 5/16\"" to 9.07, "4\" × 1/4\"" to 9.82, "4\" × 1/2\"" to 19.05,
    )

    /** Gerdau, lâmina Perfil I e U; as almas grossas pelo Product Handbook (lb/pé × 1,48816). Altura | kg/m. */
    private val gerdauU = listOf(
        76.2 to 6.10, 76.2 to 7.44, 76.2 to 6.0 * LB_PE, 101.6 to 8.04, 101.6 to 9.30, 101.6 to 7.25 * LB_PE, 152.4 to 12.20, 152.4 to 15.62, 152.4 to 13.0 * LB_PE,
        203.2 to 17.10, 203.2 to 20.50, 203.2 to 18.75 * LB_PE, 254.0 to 22.77, 254.0 to 29.76, 305.0 to 30.80, 305.0 to 37.00,
    )

    /** Gerdau: I de 3" a 6" pela lâmina brasileira; 8", 10" e 12" pelo Product Handbook. Altura | mesa | alma | kg/m. */
    private val gerdauI = listOf(
        listOf(76.2, 59.18, 4.32, 8.48), listOf(101.6, 67.60, 4.90, 11.46), listOf(127.0, 76.30, 5.44, 14.88), listOf(152.4, 84.63, 5.89, 18.60),
        listOf(203.0, 102.0, 6.9, 27.4), listOf(254.0, 118.0, 7.9, 37.8), listOf(305.0, 127.0, 8.9, 47.3),
    )

    @Test fun perfisW() {
        val catalogo = gerdauW.associateBy { it[0] }
        assertEquals(81, catalogo.size)
        val app = linhas(Perfil.IW).filterKeys { it.startsWith("W") }
        assertEquals(39, app.size)
        for ((nome, b) in app) {
            val c = catalogo[nome]
            assertNotNull("$nome não está no catálogo", c)
            val n = c!!.drop(1).map { it.replace(',', '.').toDouble() }
            assertEquals(nome, n[0], b.kgM!!, 1e-9)
            assertEquals(nome, n.subList(1, 5), listOf("h", "b", "tw", "tf").map { b.medidas.getValue(it) })
            // O contorno do app contra a superfície por metro do catálogo (que desconta os raios).
            assertEquals("$nome m²/m", n[5], Perfil.IW.contorno(b.medidas)!! / 1000, n[5] * 0.04)
        }
    }

    @Test fun cantoneiras() {
        val app = linhas(Perfil.CantoneiraIguais)
        val catalogo = gerdauCantoneira.associate { (a, e, kg) -> "${a.replace('_', ' ')} × $e" to kg.toDouble() }
        assertEquals(catalogo.keys, app.keys)
        for ((nome, kg) in catalogo) assertEquals(nome, kg, app.getValue(nome).kgM!!, 1e-9)
        // Os dois fabricantes diferem no máximo 2%.
        for ((nome, kg) in arcelorCantoneira) assertEquals(nome, kg, app.getValue(nome).kgM!!, kg * 0.021)
    }

    @Test fun perfisU() {
        val app = bitolas.tabela(Perfil.ULaminado)!!.bitolas
        assertEquals(gerdauU.size, app.size)
        app.zip(gerdauU).forEach { (b, c) ->
            assertEquals(b.nome, c.first, b.medidas.getValue("h"), 1e-9)
            assertEquals(b.nome, c.second, b.kgM!!, 0.06)
        }
    }

    @Test fun perfisI() {
        val app = bitolas.tabela(Perfil.IW)!!.bitolas.filter { it.nome.startsWith("I") }
        assertEquals(gerdauI.size, app.size)
        app.zip(gerdauI).forEach { (b, c) -> assertEquals(b.nome, c, listOf("h", "b", "tw").map { b.medidas.getValue(it) } + b.kgM!!) }
    }

    /** Peso do catálogo e geometria da seção não podem se afastar muito: pega número trocado em qualquer linha. */
    @Test fun pesoCombinaComAsMedidas() {
        for (p in listOf(Perfil.CantoneiraIguais, Perfil.ULaminado, Perfil.IW, Perfil.T)) for (b in bitolas.tabela(p)!!.bitolas) {
            val geometria = Metal.kgPorMetro(p.area(b.medidas)!!, Metal.DENSIDADE_ACO)
            assertEquals("${p.id} ${b.nome}", b.kgM!!, geometria, b.kgM!! * 0.07)
            assertFalse(b.nome, b.naoConferida)
        }
    }

    @Test fun oQueNaoTemCatalogoFicaMarcado() {
        assertTrue(bitolas.tabela(Perfil.CantoneiraDesiguais)!!.bitolas.all { it.naoConferida && it.kgM == null })
    }

    /** Linhas que mudaram de nome continuam sendo achadas pelas peças salvas até a 0.2.1. */
    @Test fun nomesAntigosContinuamValendo() {
        for ((p, antigo, novo) in listOf(
            Triple(Perfil.IW, "W 360 × 44,0", "W 360 × 44,6"), Triple(Perfil.IW, "I 8\" × 27,38 kg/m", "I 8\" × 27,4 kg/m"),
            Triple(Perfil.IW, "I 12\" × 47,32 kg/m", "I 12\" × 47,3 kg/m"), Triple(Perfil.ULaminado, "U 12\" × 37,2 kg/m", "U 12\" × 37,0 kg/m"),
        )) assertEquals(novo, bitolas.bitola(p, "aco", antigo)?.nome)
        // Peça da 0.2.1, sem as medidas da mesa e da alma: o contorno vem da tabela.
        val antiga = Peca("i_w", "aco", 7850.0, bitola = "W 200 × 26,6", comprimento = 6.0, kgPorMetro = 26.6)
        assertEquals(0.92 * 6, Metal.pinturaPeca(antiga, bitolas.medidas(antiga))!!, 0.92 * 6 * 0.035)
    }

    private companion object { const val LB_PE = 1.48816 }
}
