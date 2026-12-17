package io.github.andrexagris.faztudo

import io.github.andrexagris.faztudo.logica.Bitolas
import io.github.andrexagris.faztudo.logica.Forma
import io.github.andrexagris.faztudo.logica.Material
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

class MetalTest {
    private val aco = Material.Aco.densidade
    private val bitolas = Bitolas.ler(File("src/main/assets/bitolas.json").readText())

    @Test fun barraRedondaDeUmaPolegada() {
        val kg = Metal.kgPorMetro(Perfil.BarraRedonda.area(mapOf("d" to 25.4))!!, aco)
        assertEquals(3.97, kg, 0.01)
        val b = bitolas.tabela(Perfil.BarraRedonda)!!.bitolas.first { it.nome.startsWith("1\"") }
        assertEquals(3.97, Bitolas.kgPorMetro(Perfil.BarraRedonda, b, emptyMap(), aco)!!, 0.01)
    }

    @Test fun areasDasSecoes() {
        assertEquals(400.0, Perfil.BarraQuadrada.area(mapOf("a" to 20.0))!!, 1e-9)
        assertEquals(20.0 * 20 - 17.0 * 17, Perfil.TuboQuadrado.area(mapOf("a" to 20.0, "e" to 1.5))!!, 1e-9)
        assertEquals(40.0 * 20 - 37.0 * 17, Perfil.TuboRetangular.area(mapOf("l" to 40.0, "h" to 20.0, "e" to 1.5))!!, 1e-9)
        assertEquals(PI / 4 * (25.4 * 25.4 - 22.4 * 22.4), Perfil.TuboRedondo.area(mapOf("d" to 25.4, "e" to 1.5))!!, 1e-9)
        assertEquals(3.0 * (2 * 50 - 3), Perfil.CantoneiraIguais.area(mapOf("a" to 50.0, "e" to 3.0))!!, 1e-9)
        assertEquals(3.0 * (100 + 2 * 40 - 6), Perfil.UDobrado.area(mapOf("h" to 100.0, "b" to 40.0, "e" to 3.0))!!, 1e-9)
        assertNull(Perfil.TuboQuadrado.area(mapOf("a" to 20.0, "e" to 10.0)))
        assertNull(Perfil.BarraChata.area(mapOf("l" to 20.0)))
        // Chapa 1000 mm × 3 mm: 23,55 kg por metro de comprimento
        assertEquals(23.55, Metal.kgPorMetro(Perfil.Chapa.area(mapOf("l" to 1000.0, "e" to 3.0))!!, aco), 1e-9)
    }

    @Test fun catalogoEMateriais() {
        val w = bitolas.tabela(Perfil.IW)!!.bitolas.first { it.nome == "W 200 × 26,6" }
        assertEquals(26.6, Bitolas.kgPorMetro(Perfil.IW, w, emptyMap(), aco)!!, 1e-9)
        // Alumínio pesa 2700/7850 do aço
        assertEquals(26.6 * 2700 / 7850, Bitolas.kgPorMetro(Perfil.IW, w, emptyMap(), Material.Aluminio.densidade)!!, 1e-9)
        // Toda bitola do arquivo dá um kg/m (chapa precisa da largura digitada)
        for (t in bitolas.arquivo.tabelas) {
            val perfil = Perfil.deId(t.perfil)!!
            assertTrue(t.fonte.isNotBlank())
            for (b in t.bitolas) {
                val extra = if (perfil == Perfil.Chapa) mapOf("l" to 1000.0) else emptyMap()
                assertNotNull("${t.perfil} ${b.nome}", Bitolas.kgPorMetro(perfil, b, extra, aco))
            }
        }
    }

    @Test fun perfilCustomizadoEPecas() {
        // Tubo quadrado 50 × 3 montado com retângulos
        val p = PerfilCustomizado("Tubo", listOf(Forma("retangulo", a = 50.0, b = 50.0), Forma("retangulo", subtrai = true, a = 44.0, b = 44.0)))
        assertEquals(Perfil.TuboQuadrado.area(mapOf("a" to 50.0, "e" to 3.0))!!, p.area(), 1e-9)
        assertEquals(PI * 100.0 / 4, Forma("circulo", a = 10.0).area(), 1e-9)
        assertEquals(50.0, Forma("triangulo", a = 10.0, b = 10.0).area(), 1e-9)

        val pecas = listOf(
            Peca("barra_redonda", "aco", aco, comprimento = 6.0, quantidade = 10, kgPorMetro = 3.978),
            Peca("chapa", "aco", aco, comprimento = 2.0, quantidade = 1, kgPorMetro = 23.55),
        )
        assertEquals(3.978 * 60 + 47.1, Metal.total(pecas), 1e-9)
        assertEquals("285,78 kg", Metal.formatarPeso(Metal.total(pecas)))
        assertEquals("1,500 t (1.500,00 kg)", Metal.formatarPeso(1500.0))
        assertTrue(Metal.resumo(pecas) { it.perfil }.contains("Total: 285,78 kg"))
    }
}
