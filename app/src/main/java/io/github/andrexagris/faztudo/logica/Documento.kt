package io.github.andrexagris.faztudo.logica

/** CPF e CNPJ: validação dos dígitos verificadores e formatação. Campo vazio é aceito. */
object Documento {
    fun soDigitos(t: String) = t.filter { it.isDigit() }

    fun cpfValido(t: String): Boolean {
        val d = soDigitos(t).map { it - '0' }
        if (d.size != 11 || d.distinct().size == 1) return false
        fun dv(n: Int): Int {
            val soma = (0 until n).sumOf { d[it] * (n + 1 - it) }
            val r = soma * 10 % 11
            return if (r == 10) 0 else r
        }
        return dv(9) == d[9] && dv(10) == d[10]
    }

    fun cnpjValido(t: String): Boolean = digitosCnpjValidos(soDigitos(t).map { it - '0' })

    /** CNPJ novo, com letras nas 12 primeiras posições: no cálculo, cada caractere vale o código ASCII menos 48. */
    fun cnpjAlfanumericoValido(t: String): Boolean {
        val s = t.filter { it.isLetterOrDigit() }.uppercase()
        return Regex("[0-9A-Z]{12}[0-9]{2}").matches(s) && digitosCnpjValidos(s.map { it.code - 48 })
    }

    private fun digitosCnpjValidos(d: List<Int>): Boolean {
        if (d.size != 14 || d.distinct().size == 1) return false
        val p1 = listOf(5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2)
        val p2 = listOf(6) + p1
        fun dv(pesos: List<Int>): Int {
            val r = pesos.indices.sumOf { d[it] * pesos[it] } % 11
            return if (r < 2) 0 else 11 - r
        }
        return dv(p1) == d[12] && dv(p2) == d[13]
    }

    /** null se estiver tudo certo (ou vazio); senão, a mensagem de erro. */
    fun erro(t: String): String? {
        val n = soDigitos(t).length
        return when {
            t.isBlank() -> null
            n == 11 -> if (cpfValido(t)) null else "CPF inválido: confira os números"
            n == 14 -> if (cnpjValido(t)) null else "CNPJ inválido: confira os números"
            else -> "Digite 11 números (CPF) ou 14 (CNPJ)"
        }
    }

    /** "12345678909" → "123.456.789-09"; CNPJ → "12.345.678/0001-95"; outros ficam como estão. */
    fun formatar(t: String): String {
        val d = soDigitos(t)
        return when (d.length) {
            11 -> "${d.substring(0, 3)}.${d.substring(3, 6)}.${d.substring(6, 9)}-${d.substring(9)}"
            14 -> "${d.substring(0, 2)}.${d.substring(2, 5)}.${d.substring(5, 8)}/${d.substring(8, 12)}-${d.substring(12)}"
            else -> t.trim()
        }
    }

    /** "CPF" ou "CNPJ" pelo número de dígitos. */
    fun tipo(t: String): String = if (soDigitos(t).length == 14) "CNPJ" else "CPF"
}
