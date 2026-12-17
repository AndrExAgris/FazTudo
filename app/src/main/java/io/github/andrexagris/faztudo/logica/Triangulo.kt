package io.github.andrexagris.faztudo.logica

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Triângulo retângulo com o ângulo reto embaixo à esquerda: altura (cateto vertical), base (cateto horizontal),
 * hipotenusa e o ângulo da base (entre a base e a hipotenusa, oposto à altura). A inclinação é tan(ângulo) × 100.
 */
object Triangulo {

    data class Entrada(
        val altura: Double? = null,
        val base: Double? = null,
        val hipotenusa: Double? = null,
        val angulo: Double? = null,
        val inclinacao: Double? = null,
    ) {
        val preenchidos: Int get() = listOf(altura, base, hipotenusa, angulo, inclinacao).count { it != null }
    }

    /** Uma linha do passo a passo: fórmula, valores substituídos e resultado. */
    data class Passo(val titulo: String, val formula: String, val conta: String, val resultado: String)

    data class Resultado(
        val altura: Double,
        val base: Double,
        val hipotenusa: Double,
        /** Ângulo da base, em graus. */
        val angulo: Double,
        /** Ângulo do topo (90° − ângulo da base). */
        val anguloTopo: Double,
        /** Inclinação em %. */
        val inclinacao: Double,
        /** Razão 1:x (para cada 1 de altura, x de base). */
        val razao: Double,
        val area: Double,
        val perimetro: Double,
        val passos: List<Passo>,
    )

    sealed interface Saida
    data class Ok(val resultado: Resultado) : Saida
    data class Erro(val mensagem: String) : Saida

    private fun rad(g: Double) = Math.toRadians(g)
    private fun graus(r: Double) = Math.toDegrees(r)

    /** 16.6992 → "16°41'57\"" */
    fun grausMinutos(g: Double): String {
        var totalSeg = (abs(g) * 3600).roundToInt()
        val gg = totalSeg / 3600
        totalSeg %= 3600
        val mm = totalSeg / 60
        val ss = totalSeg % 60
        return "$gg°${mm.toString().padStart(2, '0')}'${ss.toString().padStart(2, '0')}\""
    }

    private fun n(v: Double) = Formatos.numeroCurto(v, 4)

    fun resolver(e: Entrada, u: String = ""): Saida {
        val sufixo = if (u.isEmpty()) "" else " $u"
        listOf(e.altura, e.base, e.hipotenusa).forEach { if (it != null && it <= 0) return Erro("Os lados precisam ser maiores que zero.") }
        if (e.angulo != null && (e.angulo <= 0 || e.angulo >= 90)) return Erro("O ângulo precisa ficar entre 0° e 90°.")
        if (e.inclinacao != null && e.inclinacao <= 0) return Erro("A inclinação precisa ser maior que zero.")
        if (e.preenchidos < 2) return Erro("Preencha dois valores, com pelo menos um lado.")
        if (e.altura == null && e.base == null && e.hipotenusa == null) return Erro("Preencha pelo menos um lado: só ângulo e inclinação não definem o tamanho.")
        if (e.angulo != null && e.inclinacao != null) {
            val doAngulo = tan(rad(e.angulo)) * 100
            if (abs(doAngulo - e.inclinacao) > 0.01 * maxOf(1.0, e.inclinacao)) return Erro("O ângulo e a inclinação não batem: ${n(e.angulo)}° dá ${n(doAngulo)}%.")
        }
        val c = e.hipotenusa
        if (c != null && e.altura != null && c <= e.altura) return Erro("A hipotenusa precisa ser maior que a altura.")
        if (c != null && e.base != null && c <= e.base) return Erro("A hipotenusa precisa ser maior que a base.")

        val passos = mutableListOf<Passo>()
        // Ângulo da base, se veio pela inclinação.
        var ang = e.angulo
        if (ang == null && e.inclinacao != null) {
            ang = graus(atan(e.inclinacao / 100))
            passos += Passo("Ângulo da base", "ângulo = arctan(inclinação ÷ 100)", "arctan(${n(e.inclinacao)} ÷ 100)", "${n(ang)}°")
        }

        val a: Double
        val b: Double
        val h: Double
        when {
            e.altura != null && e.base != null -> {
                a = e.altura; b = e.base
                h = sqrt(a * a + b * b)
                passos += Passo("Hipotenusa (Pitágoras)", "hipotenusa = √(altura² + base²)", "√(${n(a)}² + ${n(b)}²)", n(h) + sufixo)
            }
            e.altura != null && c != null -> {
                a = e.altura; h = c
                b = sqrt(h * h - a * a)
                passos += Passo("Base (Pitágoras)", "base = √(hipotenusa² − altura²)", "√(${n(h)}² − ${n(a)}²)", n(b) + sufixo)
            }
            e.base != null && c != null -> {
                b = e.base; h = c
                a = sqrt(h * h - b * b)
                passos += Passo("Altura (Pitágoras)", "altura = √(hipotenusa² − base²)", "√(${n(h)}² − ${n(b)}²)", n(a) + sufixo)
            }
            e.altura != null -> {
                a = e.altura
                val t = rad(ang!!)
                b = a / tan(t)
                h = a / sin(t)
                passos += Passo("Base (tangente)", "base = altura ÷ tan(ângulo)", "${n(a)} ÷ tan(${n(ang)}°)", n(b) + sufixo)
                passos += Passo("Hipotenusa (seno)", "hipotenusa = altura ÷ sen(ângulo)", "${n(a)} ÷ sen(${n(ang)}°)", n(h) + sufixo)
            }
            e.base != null -> {
                b = e.base
                val t = rad(ang!!)
                a = b * tan(t)
                h = b / cos(t)
                passos += Passo("Altura (tangente)", "altura = base × tan(ângulo)", "${n(b)} × tan(${n(ang)}°)", n(a) + sufixo)
                passos += Passo("Hipotenusa (cosseno)", "hipotenusa = base ÷ cos(ângulo)", "${n(b)} ÷ cos(${n(ang)}°)", n(h) + sufixo)
            }
            else -> {
                h = c!!
                val t = rad(ang!!)
                a = h * sin(t)
                b = h * cos(t)
                passos += Passo("Altura (seno)", "altura = hipotenusa × sen(ângulo)", "${n(h)} × sen(${n(ang)}°)", n(a) + sufixo)
                passos += Passo("Base (cosseno)", "base = hipotenusa × cos(ângulo)", "${n(h)} × cos(${n(ang)}°)", n(b) + sufixo)
            }
        }

        // Conferir valores extras que vieram junto (mais de dois preenchidos).
        fun confere(dado: Double?, calc: Double, nome: String): String? =
            if (dado != null && abs(dado - calc) > 0.005 * calc) "Os valores não batem: com os outros dados, $nome daria ${n(calc)}$sufixo." else null
        confere(e.altura, a, "a altura")?.let { return Erro(it) }
        confere(e.base, b, "a base")?.let { return Erro(it) }
        confere(e.hipotenusa, h, "a hipotenusa")?.let { return Erro(it) }

        val angulo = ang ?: run {
            val v = graus(atan(a / b))
            when {
                e.altura != null && e.base != null ->
                    passos += Passo("Ângulo da base (arco tangente)", "ângulo = arctan(altura ÷ base)", "arctan(${n(a)} ÷ ${n(b)})", "${n(v)}°")
                e.altura != null ->
                    passos += Passo("Ângulo da base (arco seno)", "ângulo = arcsen(altura ÷ hipotenusa)", "arcsen(${n(a)} ÷ ${n(h)})", "${n(graus(asin(a / h)))}°")
                else ->
                    passos += Passo("Ângulo da base (arco cosseno)", "ângulo = arccos(base ÷ hipotenusa)", "arccos(${n(b)} ÷ ${n(h)})", "${n(graus(acos(b / h)))}°")
            }
            v
        }
        if (e.angulo != null) {
            val v = graus(atan(a / b))
            if (abs(v - e.angulo) > 0.05) return Erro("Os valores não batem: com os lados dados, o ângulo da base daria ${n(v)}°.")
        }
        val topo = 90 - angulo
        passos += Passo("Ângulo do topo", "topo = 90° − ângulo da base", "90° − ${n(angulo)}°", "${n(topo)}°")
        val inclinacao = a / b * 100
        if (e.inclinacao == null) passos += Passo("Inclinação", "inclinação = altura ÷ base × 100", "${n(a)} ÷ ${n(b)} × 100", "${n(inclinacao)}%")
        val razao = b / a
        passos += Passo("Razão", "1 : (base ÷ altura)", "1 : (${n(b)} ÷ ${n(a)})", "1 : ${n(razao)}")
        val area = a * b / 2
        passos += Passo("Área", "área = altura × base ÷ 2", "${n(a)} × ${n(b)} ÷ 2", n(area) + if (u.isEmpty()) "" else " $u²")
        val perimetro = a + b + h
        passos += Passo("Perímetro", "perímetro = altura + base + hipotenusa", "${n(a)} + ${n(b)} + ${n(h)}", n(perimetro) + sufixo)
        return Ok(Resultado(a, b, h, angulo, topo, inclinacao, razao, area, perimetro, passos))
    }
}
