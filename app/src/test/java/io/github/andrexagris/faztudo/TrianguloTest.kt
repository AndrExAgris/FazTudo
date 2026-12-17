package io.github.andrexagris.faztudo

import io.github.andrexagris.faztudo.logica.Triangulo
import io.github.andrexagris.faztudo.logica.Triangulo.Entrada
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrianguloTest {
    private fun ok(e: Entrada) = (Triangulo.resolver(e, "m") as Triangulo.Ok).resultado
    private fun erro(e: Entrada) = (Triangulo.resolver(e) as Triangulo.Erro).mensagem

    @Test fun triangulo345() {
        val r = ok(Entrada(altura = 3.0, base = 4.0))
        assertEquals(5.0, r.hipotenusa, 1e-9)
        assertEquals(36.8699, r.angulo, 1e-4)
        assertEquals(53.1301, r.anguloTopo, 1e-4)
        assertEquals(75.0, r.inclinacao, 1e-9)
        assertEquals(6.0, r.area, 1e-9)
        assertEquals(12.0, r.perimetro, 1e-9)
        assertEquals(4.0 / 3, r.razao, 1e-9)
        assertTrue(r.passos.first().formula.contains("√"))
        // Os mesmos lados por outros pares
        assertEquals(4.0, ok(Entrada(altura = 3.0, hipotenusa = 5.0)).base, 1e-9)
        assertEquals(3.0, ok(Entrada(base = 4.0, hipotenusa = 5.0)).altura, 1e-9)
        assertEquals(3.0, ok(Entrada(base = 4.0, inclinacao = 75.0)).altura, 1e-9)
        assertEquals(4.0, ok(Entrada(hipotenusa = 5.0, angulo = 36.86989765)).base, 1e-6)
        assertEquals(5.0, ok(Entrada(altura = 3.0, angulo = 36.86989765)).hipotenusa, 1e-6)
    }

    @Test fun inclinacao30PorCento() {
        val r = ok(Entrada(base = 10.0, inclinacao = 30.0))
        assertEquals(16.7, r.angulo, 0.01)
        assertEquals(3.0, r.altura, 1e-9)
        assertEquals("16°41'57\"", Triangulo.grausMinutos(r.angulo))
    }

    @Test fun validacoes() {
        assertTrue(erro(Entrada(altura = 3.0)).contains("dois"))
        assertTrue(erro(Entrada(angulo = 30.0, inclinacao = 57.735)).contains("lado"))
        assertTrue(erro(Entrada(altura = 5.0, hipotenusa = 4.0)).contains("maior"))
        assertTrue(erro(Entrada(base = 5.0, hipotenusa = 5.0)).contains("maior"))
        assertTrue(erro(Entrada(base = 5.0, angulo = 90.0)).contains("90"))
        assertTrue(erro(Entrada(base = 5.0, angulo = 0.0)).contains("0°"))
        assertTrue(erro(Entrada(base = -1.0, altura = 2.0)).contains("maiores"))
        assertTrue(erro(Entrada(base = 4.0, angulo = 30.0, inclinacao = 75.0)).contains("não batem"))
        assertTrue(erro(Entrada(altura = 3.0, base = 4.0, hipotenusa = 6.0)).contains("não batem"))
        // Três valores coerentes passam
        assertEquals(5.0, ok(Entrada(altura = 3.0, base = 4.0, hipotenusa = 5.0)).hipotenusa, 1e-9)
    }
}
