package io.github.andrexagris.faztudo.logica

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToLong

/** Formatos brasileiros: R$ 1.234,56, 1.234,5 e dd/mm/aaaa. Sem depender do Locale do aparelho. */
object Formatos {
    private val formatoData = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    /** Agrupa os milhares com ponto: 1234567 → "1.234.567". */
    fun milhares(n: Long): String {
        val s = abs(n).toString()
        val sb = StringBuilder()
        s.forEachIndexed { i, ch ->
            if (i > 0 && (s.length - i) % 3 == 0) sb.append('.')
            sb.append(ch)
        }
        return (if (n < 0) "-" else "") + sb
    }

    /** Centavos para "R$ 1.234,56". */
    fun moeda(centavos: Long): String = "R$ " + moedaSemSimbolo(centavos)

    /** Centavos para "1.234,56". */
    fun moedaSemSimbolo(centavos: Long): String {
        val sinal = if (centavos < 0) "-" else ""
        val a = abs(centavos)
        return sinal + milhares(a / 100) + "," + (a % 100).toString().padStart(2, '0')
    }

    /** Número com [casas] decimais fixas: 1234.5 → "1.234,50". */
    fun numero(valor: Double, casas: Int = 2): String {
        if (valor.isNaN() || valor.isInfinite()) return "-"
        val fator = Math.pow(10.0, casas.toDouble())
        val arredondado = (abs(valor) * fator).roundToLong()
        val inteiro = arredondado / fator.toLong()
        val frac = arredondado % fator.toLong()
        val sinal = if (valor < 0 && arredondado != 0L) "-" else ""
        return sinal + milhares(inteiro) + if (casas > 0) "," + frac.toString().padStart(casas, '0') else ""
    }

    /** Número com até [casas] decimais, sem zeros sobrando: 2.50 → "2,5"; 3.0 → "3". */
    fun numeroCurto(valor: Double, casas: Int = 3): String {
        val s = numero(valor, casas)
        if (!s.contains(',')) return s
        return s.trimEnd('0').trimEnd(',')
    }

    fun data(dia: LocalDate): String = dia.format(formatoData)
    fun data(epochDay: Long): String = data(LocalDate.ofEpochDay(epochDay))

    /** Lê "dd/mm/aaaa"; null se inválida. */
    fun lerData(texto: String): LocalDate? = try {
        LocalDate.parse(texto.trim(), formatoData)
    } catch (e: Exception) {
        null
    }

    /**
     * Lê um número digitado no padrão brasileiro ou com ponto decimal: "1.234,56", "1234,56", "1234.56", "0,5".
     * Regra: havendo vírgula, ela é a decimal e os pontos são de milhar; sem vírgula, um único ponto seguido de
     * 1, 2 ou mais de 3 dígitos é decimal, e pontos que separam grupos de 3 são de milhar.
     */
    fun lerNumero(texto: String): Double? {
        var t = texto.trim().replace(" ", "").replace("\u00A0", "").removePrefix("R$")
        if (t.isEmpty()) return null
        t = if (t.contains(',')) t.replace(".", "").replace(',', '.')
        else {
            val pontos = t.count { it == '.' }
            when {
                pontos == 0 -> t
                pontos == 1 && t.substringAfter('.').length != 3 -> t
                pontos == 1 && t.startsWith("0.") -> t
                Regex("^-?\\d{1,3}(\\.\\d{3})+$").matches(t) -> t.replace(".", "")
                pontos == 1 -> t
                else -> return null
            }
        }
        return t.toDoubleOrNull()
    }

    /** Lê um valor em reais e devolve centavos. */
    fun lerMoeda(texto: String): Long? = lerNumero(texto)?.let { (it * 100).roundToLong() }
}
