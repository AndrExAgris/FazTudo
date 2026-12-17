package io.github.andrexagris.faztudo

import io.github.andrexagris.faztudo.logica.Extenso
import org.junit.Assert.assertEquals
import org.junit.Test

class ExtensoTest {
    @Test fun exemplosDoPlano() {
        assertEquals("mil duzentos e cinquenta reais e cinquenta centavos", Extenso.reais(125050))
        assertEquals("um real", Extenso.reais(100))
        assertEquals("noventa centavos", Extenso.reais(90))
    }

    @Test fun casosEspeciais() {
        assertEquals("cem reais", Extenso.reais(10000))
        assertEquals("cento e um reais", Extenso.reais(10100))
        assertEquals("mil e duzentos reais", Extenso.reais(120000))
        assertEquals("mil e cinquenta reais", Extenso.reais(105000))
        assertEquals("dois mil reais", Extenso.reais(200000))
        assertEquals("um centavo", Extenso.reais(1))
        assertEquals("dezesseis reais e quinze centavos", Extenso.reais(1615))
        assertEquals("zero real", Extenso.reais(0))
    }

    @Test fun milhoesEBilhoes() {
        assertEquals("um milhão de reais", Extenso.reais(1_000_000_00))
        assertEquals("dois bilhões de reais", Extenso.reais(2_000_000_000_00))
        assertEquals("um milhão e quinhentos mil reais", Extenso.reais(1_500_000_00))
        assertEquals(
            "um milhão, duzentos e trinta e quatro mil quinhentos e sessenta e sete reais e oitenta e nove centavos",
            Extenso.reais(1_234_567_89),
        )
        assertEquals(
            "novecentos e noventa e nove bilhões, novecentos e noventa e nove milhões, novecentos e noventa e nove mil novecentos e noventa e nove reais",
            Extenso.reais(999_999_999_999_00),
        )
    }
}
