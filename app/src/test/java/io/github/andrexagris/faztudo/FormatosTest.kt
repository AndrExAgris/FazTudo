package io.github.andrexagris.faztudo

import io.github.andrexagris.faztudo.logica.Documento
import io.github.andrexagris.faztudo.logica.Formatos
import io.github.andrexagris.faztudo.logica.Polegada
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatosTest {
    @Test fun moeda() {
        assertEquals("R$ 1.234,56", Formatos.moeda(123456))
        assertEquals("R$ 0,05", Formatos.moeda(5))
        assertEquals("R$ 1.000.000,00", Formatos.moeda(100_000_000))
        assertEquals("-R$ 10,00".removePrefix("-"), Formatos.moeda(1000))
    }

    @Test fun numeros() {
        assertEquals("1.234,50", Formatos.numero(1234.5, 2))
        assertEquals("2,5", Formatos.numeroCurto(2.5))
        assertEquals("3", Formatos.numeroCurto(3.0))
        assertEquals(1234.56, Formatos.lerNumero("1.234,56")!!, 1e-9)
        assertEquals(1234.56, Formatos.lerNumero("1234.56")!!, 1e-9)
        assertEquals(0.5, Formatos.lerNumero("0,5")!!, 1e-9)
        assertEquals(1234.0, Formatos.lerNumero("1.234")!!, 1e-9)
        assertEquals(12.5, Formatos.lerNumero("R$ 12,50")!!, 1e-9)
        assertNull(Formatos.lerNumero("abc"))
        assertEquals(125050L, Formatos.lerMoeda("1.250,50"))
    }

    @Test fun datas() {
        assertEquals("05/03/2026", Formatos.data(java.time.LocalDate.of(2026, 3, 5)))
        assertEquals(java.time.LocalDate.of(2026, 12, 31), Formatos.lerData("31/12/2026"))
        assertNull(Formatos.lerData("31/02/2026x"))
    }

    @Test fun cpfECnpj() {
        assertTrue(Documento.cpfValido("529.982.247-25"))
        assertFalse(Documento.cpfValido("529.982.247-24"))
        assertFalse(Documento.cpfValido("111.111.111-11"))
        assertTrue(Documento.cnpjValido("11.222.333/0001-81"))
        assertFalse(Documento.cnpjValido("11.222.333/0001-80"))
        assertNull(Documento.erro(""))
        assertNull(Documento.erro("52998224725"))
        assertEquals("529.982.247-25", Documento.formatar("52998224725"))
        assertEquals("11.222.333/0001-81", Documento.formatar("11222333000181"))
        assertTrue(Documento.erro("123") != null)
    }

    @Test fun polegadas() {
        assertEquals("1\"", Polegada.fracao(Polegada.mmParaPol(25.4)).texto())
        assertEquals("3/8\"", Polegada.fracao(Polegada.mmParaPol(9.525)).texto())
        assertEquals("1 1/2\"", Polegada.fracao(1.5).texto())
        assertEquals("1/64\"", Polegada.fracao(1.0 / 64).texto())
        // 10 mm = 0,3937" → 25/64" (0,390625")
        assertEquals("25/64\"", Polegada.fracao(Polegada.mmParaPol(10.0)).texto())
        assertEquals(1.375, Polegada.lerFracao("1 3/8\"")!!, 1e-9)
        assertEquals(0.75, Polegada.lerFracao("3/4")!!, 1e-9)
        assertEquals(1.375, Polegada.lerFracao("1-3/8")!!, 1e-9)
        assertEquals(2.0, Polegada.lerFracao("2")!!, 1e-9)
        assertNull(Polegada.lerFracao("1/0"))
        val tabela = Polegada.tabela()
        assertEquals(32, tabela.size)
        assertEquals("1/16\"", tabela.first().first.texto())
        assertEquals("2\"", tabela.last().first.texto())
        assertEquals(50.8, tabela.last().second, 1e-9)
    }
}
