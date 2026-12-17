package io.github.andrexagris.faztudo.logica

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

/** Conversão mm ↔ polegada, com a fração mais próxima até 1/64. */
object Polegada {
    const val MM = 25.4

    data class Fracao(val inteiro: Long, val numerador: Long, val denominador: Long) {
        val valor: Double get() = inteiro + if (denominador == 0L) 0.0 else numerador.toDouble() / denominador

        /** 1 3/8", 3/4", 2" */
        fun texto(): String = when {
            numerador == 0L -> "$inteiro\""
            inteiro == 0L -> "$numerador/$denominador\""
            else -> "$inteiro $numerador/$denominador\""
        }
    }

    fun mmParaPol(mm: Double) = mm / MM
    fun polParaMm(pol: Double) = pol * MM

    private fun mdc(a: Long, b: Long): Long = if (b == 0L) a else mdc(b, a % b)

    /** Fração mais próxima com denominador até [maxDen] (potência de 2), simplificada. */
    fun fracao(pol: Double, maxDen: Long = 64): Fracao {
        val neg = pol < 0
        val p = abs(pol)
        var inteiro = floor(p).toLong()
        var num = ((p - inteiro) * maxDen).roundToLong()
        var den = maxDen
        if (num == den) { inteiro += 1; num = 0 }
        if (num == 0L) return Fracao(if (neg) -inteiro else inteiro, 0, 1)
        val g = mdc(num, den)
        num /= g; den /= g
        return Fracao(if (neg) -inteiro else inteiro, num, den)
    }

    /**
     * Lê polegada fracionária: "1 3/8", "1-3/8", "3/4", "2", "1.5", com ou sem aspas.
     * Devolve null se não entender.
     */
    fun lerFracao(texto: String): Double? {
        val t = texto.trim().removeSuffix("\"").removeSuffix("''").trim().replace('-', ' ')
        if (t.isEmpty()) return null
        val partes = t.split(Regex("\\s+"))
        fun frac(s: String): Double? {
            if (!s.contains('/')) return Formatos.lerNumero(s)
            val (a, b) = s.split('/', limit = 2)
            val n = a.toDoubleOrNull() ?: return null
            val d = b.toDoubleOrNull() ?: return null
            if (d == 0.0) return null
            return n / d
        }
        return when (partes.size) {
            1 -> frac(partes[0])
            2 -> {
                val i = partes[0].toLongOrNull() ?: return null
                val f = frac(partes[1]) ?: return null
                if (!partes[1].contains('/')) return null
                i + f
            }
            else -> null
        }
    }

    /** Frações comuns de 1/16" a 2", para a tabela rápida. */
    fun tabela(): List<Pair<Fracao, Double>> {
        val lista = mutableListOf<Pair<Fracao, Double>>()
        var k = 1L
        while (k <= 32) { // de 1/16 em 1/16 até 2"
            val f = fracao(k / 16.0, 16)
            lista += f to polParaMm(f.valor)
            k++
        }
        return lista
    }
}
