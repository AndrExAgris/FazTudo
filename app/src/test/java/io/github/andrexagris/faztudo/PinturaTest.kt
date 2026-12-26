package io.github.andrexagris.faztudo

import io.github.andrexagris.faztudo.logica.Bitolas
import io.github.andrexagris.faztudo.logica.Forma
import io.github.andrexagris.faztudo.logica.Metal
import io.github.andrexagris.faztudo.logica.Peca
import io.github.andrexagris.faztudo.logica.Perfil
import io.github.andrexagris.faztudo.logica.PerfilCustomizado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.PI

class PinturaTest {
    private val bitolas = Bitolas.ler(File("src/main/assets/bitolas.json").readText())
    private fun peca(perfil: Perfil, medidas: Map<String, Double> = emptyMap(), bitola: String? = null, comprimento: Double = 6.0, qtd: Int = 1, largura: Double? = null, c: PerfilCustomizado? = null) =
        Peca(perfil.id, "aco", 7850.0, bitola, medidas, comprimento, qtd, 1.0, c, largura)
    private fun m2(vararg p: Peca) = Metal.pintura(p.toList(), bitolas::medidas)

    @Test fun contornoVezesComprimento() {
        assertEquals(4 * 0.05 * 6, m2(peca(Perfil.TuboQuadrado, mapOf("a" to 50.0, "e" to 3.0))).m2, 1e-9)
        assertEquals(PI * 0.0254 * 6 * 3, m2(peca(Perfil.BarraRedonda, mapOf("d" to 25.4), qtd = 3)).m2, 1e-9)
        assertEquals((2 * 0.0381 + 2 * 0.00635) * 2, m2(peca(Perfil.BarraChata, mapOf("l" to 38.1, "e" to 6.35), comprimento = 2.0)).m2, 1e-9)
    }

    @Test fun chapasContamAsDuasFaces() {
        assertEquals(2 * 1.2 * 3 * 2, m2(peca(Perfil.Chapa, mapOf("e" to 3.0), comprimento = 3.0, qtd = 2, largura = 1.2)).m2, 1e-9)
        // Tela soldada: fio de 2 mm com abertura de 48 mm = 20 fios por metro em cada sentido, 40 m de fio por m².
        assertEquals(40 * PI * 0.002, m2(peca(Perfil.TelaSoldada, mapOf("d" to 2.0, "a" to 48.0), comprimento = 1.0, largura = 1.0)).m2, 1e-9)
    }

    @Test fun oQueNaoTemContornoFicaDeForaENaoSomeDaLista() {
        val misto = PerfilCustomizado("Dois", listOf(Forma("retangulo", a = 10.0, b = 10.0), Forma("retangulo", a = 10.0, b = 10.0)))
        val um = PerfilCustomizado("Furado", listOf(Forma("retangulo", a = 50.0, b = 10.0), Forma("circulo", true, a = 5.0)))
        val r = m2(peca(Perfil.Customizado, c = misto), peca(Perfil.Customizado, c = um, comprimento = 1.0))
        assertEquals(0.12, r.m2, 1e-9)
        assertEquals("Dois", r.fora.single().customizado!!.nome)
        assertEquals(0.0, m2().m2, 0.0)
    }

    @Test fun todaBitolaDasTabelasTemSuperficie() {
        for (t in bitolas.arquivo.tabelas) for (b in t.bitolas) {
            val p = peca(Perfil.deId(t.perfil)!!, bitola = b.nome, largura = 1.0)
            assertNotNull("${t.perfil} ${b.nome}", Metal.pinturaPeca(p, bitolas.medidas(p)))
        }
    }

    @Test fun comprimentoPeloPeso() {
        assertEquals(6.0, Metal.comprimentoPeloPeso(3.973 * 6 * 4, 3.973, 4)!!, 1e-9)
        assertNull(Metal.comprimentoPeloPeso(0.0, 3.0, 1))
        assertNull(Metal.comprimentoPeloPeso(10.0, 0.0, 1))
        assertNull(Metal.comprimentoPeloPeso(10.0, 3.0, 0))
    }

    @Test fun pecaViraItemSemValor() {
        val i = Metal.paraItem(peca(Perfil.BarraRedonda, mapOf("d" to 25.4), qtd = 3).copy(kgPorMetro = 3.973), "Barra redonda 1\"", "Aço carbono")
        assertEquals("Barra redonda 1\", aço carbono, 6 m", i.descricao)
        assertEquals(3.0, i.quantidade, 0.0)
        assertEquals(0L, i.valorUnitario)
        assertEquals(3.973 * 18, i.peso!!, 1e-9)
        val c = Metal.paraItem(peca(Perfil.Chapa, mapOf("e" to 3.0), comprimento = 3.0, largura = 1.2), "Chapa lisa 3 mm", "Inox 304")
        assertTrue(c.descricao, c.descricao.endsWith("inox 304, 1,2 × 3 m"))
    }
}
