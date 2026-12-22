package io.github.andrexagris.faztudo

import io.github.andrexagris.faztudo.logica.Bitola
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

class MetalTest {
    private val bitolas = Bitolas.ler(File("src/main/assets/bitolas.json").readText())
    private val aco = bitolas.material("aco")!!.densidade
    private val aluminio = bitolas.material("aluminio")!!.densidade

    private fun calc(p: Perfil, b: Bitola?, m: Map<String, Double> = emptyMap(), dens: Double = aco, material: String = "aco") =
        bitolas.calcular(p, material, b, m, dens)

    @Test fun barraRedondaDeUmaPolegada() {
        val kg = Metal.kgPorMetro(Perfil.BarraRedonda.area(mapOf("d" to 25.4))!!, aco)
        assertEquals(3.97, kg, 0.01)
        val b = bitolas.tabela(Perfil.BarraRedonda)!!.bitolas.first { it.nome.startsWith("1\"") }
        assertEquals(3.97, calc(Perfil.BarraRedonda, b)!!, 0.01)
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
        // Chapa lisa de 3 mm: 23,55 kg/m²
        assertEquals(23.55, Perfil.Chapa.kgPorM2(mapOf("e" to 3.0), aco)!!, 1e-9)
    }

    @Test fun catalogoEMateriais() {
        val w = bitolas.tabela(Perfil.IW)!!.bitolas.first { it.nome == "W 200 × 26,6" }
        assertEquals(26.6, calc(Perfil.IW, w)!!, 1e-9)
        // Alumínio pesa 2700/7850 do aço
        assertEquals(26.6 * 2700 / 7850, calc(Perfil.IW, w, dens = aluminio, material = "aluminio")!!, 1e-9)
        // Toda bitola do arquivo dá um peso, no material da tabela e em inox
        for (t in bitolas.arquivo.tabelas) {
            val perfil = Perfil.deId(t.perfil)!!
            assertTrue(t.fonte.isNotBlank())
            val m = t.material ?: "aco"
            for (b in t.bitolas) {
                assertNotNull("${t.perfil} ${b.nome}", calc(perfil, b, dens = bitolas.material(m)!!.densidade, material = m))
                assertNotNull("${t.perfil} ${b.nome} inox", calc(perfil, b, dens = 7930.0, material = "inox"))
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
        assertTrue(Metal.resumo(pecas, { it.perfil }, { it.material }).contains("Total: 285,78 kg"))
    }

    @Test fun materiaisComFonte() {
        for (id in listOf("aco", "galvanizado", "inox", "inox316", "aluminio", "latao", "cobre", "bronze", "ferro_fundido")) {
            val m = bitolas.material(id)
            assertNotNull(id, m)
            assertTrue(id, m!!.fonte.isNotBlank() && m.densidade > 1000)
        }
        assertEquals(8000.0, bitolas.material("inox316")!!.densidade, 0.0)
        assertEquals(7200.0, bitolas.material("ferro_fundido")!!.densidade, 0.0)
        // Todo formato tem materiais comuns que existem na lista
        for (p in Perfil.entries) assertTrue(p.id, bitolas.comuns(p).isNotEmpty())
        assertEquals(listOf("aco", "aluminio"), bitolas.comuns(Perfil.ChapaXadrez).map { it.id })
    }

    /** Fábrica do Projeto, Tabela de Chapa Xadrez – Chapa Piso; F.H. Brundle, alumínio 5 barras. */
    @Test fun chapaXadrez() {
        val tabela = bitolas.tabela(Perfil.ChapaXadrez, "aco")!!
        val esperado = mapOf(3.0 to 27.0, 4.75 to 41.0, 6.3 to 54.0, 8.0 to 68.0, 9.5 to 81.0)
        for ((e, kg) in esperado) {
            val b = tabela.bitolas.first { it.medidas["e"] == e }
            assertEquals("bitola $e", kg, calc(Perfil.ChapaXadrez, b)!!, 1e-9)
            // A medida livre na mesma espessura dá o mesmo valor da tabela
            assertEquals("livre $e", kg, calc(Perfil.ChapaXadrez, null, mapOf("e" to e))!!, 1e-9)
        }
        // O relevo pesa a mais que a chapa lisa
        assertTrue(calc(Perfil.ChapaXadrez, null, mapOf("e" to 3.0))!! > Perfil.Chapa.kgPorM2(mapOf("e" to 3.0), aco)!!)
        // Entre 3,00 (27) e 4,75 (41): interpolado
        assertEquals(27.0 + 14.0 * (4.0 - 3.0) / 1.75, calc(Perfil.ChapaXadrez, null, mapOf("e" to 4.0))!!, 1e-9)
        // Abaixo da tabela: chapa lisa mais o relevo da primeira linha (27 − 23,55 = 3,45)
        assertEquals(2.65 * 7.85 + 3.45, calc(Perfil.ChapaXadrez, null, mapOf("e" to 2.65))!!, 1e-9)
        // SINAPI: chapa xadrez de 6,30 mm, 54,53 kg/m²
        assertEquals(54.53, calc(Perfil.ChapaXadrez, null, mapOf("e" to 6.3))!!, 0.6)

        // Alumínio tem tabela própria, sem ajuste pela densidade: 3 mm → 17,44 kg na chapa de 2 × 1 m
        val al = bitolas.tabela(Perfil.ChapaXadrez, "aluminio")!!
        assertEquals("aluminio", al.material)
        val al3 = al.bitolas.first { it.medidas["e"] == 3.0 }
        assertEquals(17.44 / 2.0, calc(Perfil.ChapaXadrez, al3, dens = aluminio, material = "aluminio")!!, 1e-9)
        assertEquals(27.25 / (2.5 * 1.25), calc(Perfil.ChapaXadrez, null, mapOf("e" to 3.0), aluminio, "aluminio")!!, 0.01)
        // Galvanizado usa a tabela do aço
        assertEquals(41.0, calc(Perfil.ChapaXadrez, null, mapOf("e" to 4.75), aco, "galvanizado")!!, 1e-9)
    }

    /** Fábrica do Projeto, Tabela de Chapa Expandida EXP / GME (kg/m² aproximado, aço). */
    @Test fun chapaExpandida() {
        val tabela = bitolas.tabela(Perfil.ChapaExpandida)!!
        val esperado = mapOf("EXP-12B" to 3.87, "EXP-20A" to 4.25, "GME-3" to 10.3, "GME-5" to 22.3, "GME-6A" to 23.1)
        for ((codigo, kg) in esperado) {
            val b = tabela.bitolas.first { it.nome.startsWith("$codigo ") }
            assertEquals(codigo, kg, calc(Perfil.ChapaExpandida, b)!!, 1e-9)
        }
        // A medida livre (2 × cordão × espessura ÷ malha × densidade) fica perto do catálogo em todas as linhas
        for (b in tabela.bitolas) {
            val livre = Perfil.ChapaExpandida.kgPorM2(b.medidas, aco)!!
            assertEquals(b.nome, b.kgM2!!, livre, b.kgM2!! * 0.12)
        }
        // GME-3: malha 34, cordão 4,7, chapa 4,75 → 10,31 kg/m² (catálogo 10,3)
        assertEquals(10.3, Perfil.ChapaExpandida.kgPorM2(mapOf("a" to 34.0, "c" to 4.7, "e" to 4.75), aco)!!, 0.05)
        // Em alumínio, o catálogo do aço vezes 2700/7850
        val gme3 = tabela.bitolas.first { it.nome.startsWith("GME-3 ") }
        assertEquals(10.3 * 2700 / 7850, calc(Perfil.ChapaExpandida, gme3, dens = aluminio, material = "aluminio")!!, 1e-9)
        assertNull(Perfil.ChapaExpandida.kgPorM2(mapOf("a" to 10.0, "c" to 6.0, "e" to 2.0), aco))
    }

    /** Gerdau, Catálogo Construção Civil, Tela Soldada Nervurada (série Q): catálogo até 2% acima do fio puro. */
    @Test fun telaSoldada() {
        val tabela = bitolas.tabela(Perfil.TelaSoldada)!!
        val catalogo = mapOf("Q 61" to 0.97, "Q 92" to 1.48, "Q 138" to 2.20, "Q 196" to 3.11, "Q 283" to 4.48)
        for ((nome, kg) in catalogo) {
            val b = tabela.bitolas.first { it.nome.startsWith("$nome ") }
            val calculado = calc(Perfil.TelaSoldada, b)!!
            assertTrue("$nome: $calculado", calculado <= kg && calculado >= kg * 0.97)
        }
        // Q 138 pela medida livre: fio 4,2, abertura 95,8 (passo 100) nos dois sentidos
        assertEquals(2.175, calc(Perfil.TelaSoldada, null, mapOf("d" to 4.2, "a" to 95.8))!!, 0.001)
        // Malha retangular (T 138 da Gerdau: 30 × 10 cm, fio 4,2; catálogo 1,49)
        val t138 = calc(Perfil.TelaSoldada, null, mapOf("d" to 4.2, "a" to 295.8, "b" to 95.8))!!
        assertEquals(1.49, t138, 1.49 * 0.03)
    }

    /** Midwestern Wire Cloth Book 2021, tela quadrada de aço (lb/100 ft² × 0,048824 = kg/m²). */
    @Test fun telaOndulada() {
        val lb100 = 0.048824
        // malha 1" (passo 25,4), fio 0,250" (6,35 mm): 412,4 lb/100 ft²
        assertEquals(412.4 * lb100, calc(Perfil.TelaOndulada, null, mapOf("d" to 6.35, "a" to 19.05))!!, 412.4 * lb100 * 0.03)
        // malha 1", fio 0,192" (4,88 mm): 240,3
        assertEquals(240.3 * lb100, calc(Perfil.TelaOndulada, null, mapOf("d" to 4.88, "a" to 20.52))!!, 240.3 * lb100 * 0.03)
        // malha 3/4" (passo 19,05), fio 0,120" (3,05 mm): 124,4
        assertEquals(124.4 * lb100, calc(Perfil.TelaOndulada, null, mapOf("d" to 3.05, "a" to 16.0))!!, 124.4 * lb100 * 0.03)
        // A ondulada pesa um pouco mais que a soldada de mesmo fio e abertura (fio ondulado é mais comprido)
        val m = mapOf("d" to 4.1, "a" to 12.7)
        assertTrue(calc(Perfil.TelaOndulada, null, m)!! > calc(Perfil.TelaSoldada, null, m)!!)
        // Os atalhos da tabela dão peso
        for (b in bitolas.tabela(Perfil.TelaOndulada)!!.bitolas) assertNotNull(b.nome, calc(Perfil.TelaOndulada, b))
    }

    @Test fun pecaDeChapa() {
        // Chapa xadrez 1/4" de 1,2 × 3 m: 54 kg/m² × 3,6 m²
        val p = Peca("chapa_xadrez", "aco", aco, comprimento = 3.0, quantidade = 2, kgPorMetro = 54.0 * 1.2, largura = 1.2, kgPorM2 = 54.0)
        assertEquals(54.0 * 3.6, p.pesoPeca, 1e-9)
        assertEquals("2 peças de 1,2 × 3 m · 54,00 kg/m²", Metal.detalhe(p))
        // Chapa salva antes da 0.2: largura em medidas["l"] (mm)
        val antiga = Peca("chapa", "aco", aco, medidas = mapOf("l" to 1000.0, "e" to 3.0), comprimento = 2.0, kgPorMetro = 23.55)
        assertEquals(1.0, antiga.larguraM!!, 1e-9)
        assertEquals(23.55, antiga.kgM2!!, 1e-9)
    }
}
