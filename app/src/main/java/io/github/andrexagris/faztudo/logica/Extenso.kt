package io.github.andrexagris.faztudo.logica

/**
 * Valor em reais por extenso, de centavos até bilhões.
 * 125050 → "mil duzentos e cinquenta reais e cinquenta centavos"; 100 → "um real"; 90 → "noventa centavos".
 */
object Extenso {
    private val unidades = listOf(
        "", "um", "dois", "três", "quatro", "cinco", "seis", "sete", "oito", "nove", "dez", "onze", "doze", "treze",
        "quatorze", "quinze", "dezesseis", "dezessete", "dezoito", "dezenove",
    )
    private val dezenas = listOf("", "", "vinte", "trinta", "quarenta", "cinquenta", "sessenta", "setenta", "oitenta", "noventa")
    private val centenas = listOf(
        "", "cento", "duzentos", "trezentos", "quatrocentos", "quinhentos", "seiscentos", "setecentos", "oitocentos", "novecentos",
    )

    /** De 1 a 999. */
    fun ate999(n: Int): String {
        require(n in 0..999)
        if (n == 0) return "zero"
        if (n == 100) return "cem"
        val partes = mutableListOf<String>()
        val c = n / 100
        val resto = n % 100
        if (c > 0) partes += centenas[c]
        if (resto in 1..19) partes += unidades[resto]
        else if (resto >= 20) {
            partes += dezenas[resto / 10]
            if (resto % 10 > 0) partes += unidades[resto % 10]
        }
        return partes.joinToString(" e ")
    }

    /** Número inteiro por extenso (0 a 999.999.999.999). */
    fun inteiro(n: Long): String {
        require(n in 0..999_999_999_999L)
        if (n == 0L) return "zero"
        val grupos = listOf(
            (n / 1_000_000_000).toInt() to ("bilhão" to "bilhões"),
            (n / 1_000_000 % 1000).toInt() to ("milhão" to "milhões"),
            (n / 1000 % 1000).toInt() to ("mil" to "mil"),
            (n % 1000).toInt() to ("" to ""),
        )
        val partes = mutableListOf<Pair<Int, String>>() // valor do grupo e texto
        grupos.forEachIndexed { i, (v, nomes) ->
            if (v == 0) return@forEachIndexed
            val texto = when {
                i == 2 && v == 1 -> "mil"
                i == 3 -> ate999(v)
                else -> ate999(v) + " " + if (v == 1) nomes.first else nomes.second
            }
            partes += v to texto
        }
        val sb = StringBuilder(partes[0].second)
        for (k in 1 until partes.size) {
            val (v, texto) = partes[k]
            val ultimo = k == partes.size - 1
            // "mil e duzentos", "mil e cinquenta", mas "mil duzentos e cinquenta".
            val separador = when {
                ultimo && (v < 100 || v % 100 == 0) -> " e "
                partes[k - 1].second.endsWith("mil") -> " "
                else -> ", "
            }
            sb.append(separador).append(texto)
        }
        return sb.toString()
    }

    /** Centavos para o valor em reais por extenso. */
    fun reais(centavos: Long): String {
        require(centavos >= 0) { "Valor negativo" }
        val r = centavos / 100
        val c = (centavos % 100).toInt()
        if (r == 0L && c == 0) return "zero real"
        val partes = mutableListOf<String>()
        if (r > 0) {
            val texto = inteiro(r)
            // "um milhão de reais", "dois bilhões de reais"
            val de = if (r % 1_000_000 == 0L) " de" else ""
            partes += texto + de + if (r == 1L) " real" else " reais"
        }
        if (c > 0) partes += ate999(c) + if (c == 1) " centavo" else " centavos"
        return partes.joinToString(" e ")
    }
}
