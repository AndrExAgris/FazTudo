package io.github.andrexagris.faztudo.logica

import kotlinx.serialization.Serializable
import kotlin.math.PI
import kotlin.math.sqrt

/** Uma medida da seção de um perfil, sempre em milímetros. */
data class Medida(val id: String, val nome: String)

/**
 * Perfis do peso de metal. [area] recebe as medidas em mm e devolve a área da seção em mm².
 * [catalogo]: perfis laminados, cuja tabela traz o kg/m do catálogo do fabricante (aço carbono).
 */
enum class Perfil(val id: String, val nome: String, val medidas: List<Medida>, val catalogo: Boolean = false) {
    BarraRedonda("barra_redonda", "Barra redonda", listOf(Medida("d", "Diâmetro"))),
    BarraQuadrada("barra_quadrada", "Barra quadrada", listOf(Medida("a", "Lado"))),
    BarraChata("barra_chata", "Barra chata", listOf(Medida("l", "Largura"), Medida("e", "Espessura"))),
    BarraSextavada("barra_sextavada", "Barra sextavada", listOf(Medida("d", "Entre faces"))),
    TuboRedondo("tubo_redondo", "Tubo redondo", listOf(Medida("d", "Diâmetro externo"), Medida("e", "Parede"))),
    TuboQuadrado("tubo_quadrado", "Tubo quadrado (metalon)", listOf(Medida("a", "Lado"), Medida("e", "Parede"))),
    TuboRetangular("tubo_retangular", "Tubo retangular (metalon)", listOf(Medida("l", "Largura"), Medida("h", "Altura"), Medida("e", "Parede"))),
    CantoneiraIguais("cantoneira_iguais", "Cantoneira de abas iguais", listOf(Medida("a", "Aba"), Medida("e", "Espessura")), catalogo = true),
    CantoneiraDesiguais("cantoneira_desiguais", "Cantoneira de abas desiguais", listOf(Medida("a", "Aba maior"), Medida("b", "Aba menor"), Medida("e", "Espessura"))),
    UDobrado("u_dobrado", "Perfil U dobrado", listOf(Medida("h", "Alma"), Medida("b", "Aba"), Medida("e", "Espessura"))),
    ULaminado("u_laminado", "Perfil U laminado", listOf(Medida("h", "Altura"), Medida("b", "Aba"), Medida("tw", "Alma"), Medida("tf", "Mesa")), catalogo = true),
    IW("i_w", "Perfil I / W", listOf(Medida("h", "Altura"), Medida("b", "Mesa"), Medida("tw", "Alma"), Medida("tf", "Espessura da mesa")), catalogo = true),
    T("t", "Perfil T", listOf(Medida("b", "Mesa"), Medida("h", "Altura"), Medida("e", "Espessura")), catalogo = true),
    Chapa("chapa", "Chapa", listOf(Medida("l", "Largura"), Medida("e", "Espessura"))),
    Customizado("customizado", "Perfil customizado", emptyList());

    /** Área da seção em mm², pelas medidas. Faltando medida ou com medida impossível, devolve null. */
    fun area(m: Map<String, Double>): Double? {
        fun v(id: String) = m[id]?.takeIf { it > 0 }
        return when (this) {
            BarraRedonda -> v("d")?.let { PI * it * it / 4 }
            BarraQuadrada -> v("a")?.let { it * it }
            BarraChata, Chapa -> v("l")?.let { l -> v("e")?.let { l * it } }
            BarraSextavada -> v("d")?.let { sqrt(3.0) / 2 * it * it }
            TuboRedondo -> { val d = v("d") ?: return null; val e = v("e") ?: return null; if (2 * e >= d) null else PI / 4 * (d * d - (d - 2 * e) * (d - 2 * e)) }
            TuboQuadrado -> { val a = v("a") ?: return null; val e = v("e") ?: return null; if (2 * e >= a) null else a * a - (a - 2 * e) * (a - 2 * e) }
            TuboRetangular -> {
                val l = v("l") ?: return null; val h = v("h") ?: return null; val e = v("e") ?: return null
                if (2 * e >= l || 2 * e >= h) null else l * h - (l - 2 * e) * (h - 2 * e)
            }
            CantoneiraIguais -> { val a = v("a") ?: return null; val e = v("e") ?: return null; if (e >= a) null else e * (2 * a - e) }
            CantoneiraDesiguais -> {
                val a = v("a") ?: return null; val b = v("b") ?: return null; val e = v("e") ?: return null
                if (e >= a || e >= b) null else e * (a + b - e)
            }
            UDobrado -> {
                val h = v("h") ?: return null; val b = v("b") ?: return null; val e = v("e") ?: return null
                if (2 * e >= h || e >= b) null else e * (h + 2 * b - 2 * e)
            }
            ULaminado -> {
                val h = v("h") ?: return null; val b = v("b") ?: return null; val tw = v("tw") ?: return null; val tf = v("tf") ?: return null
                if (2 * tf >= h || tw >= b) null else h * tw + 2 * (b - tw) * tf
            }
            IW -> {
                val h = v("h") ?: return null; val b = v("b") ?: return null; val tw = v("tw") ?: return null; val tf = v("tf") ?: return null
                if (2 * tf >= h || tw >= b) null else 2 * b * tf + (h - 2 * tf) * tw
            }
            T -> { val b = v("b") ?: return null; val h = v("h") ?: return null; val e = v("e") ?: return null; if (e >= h || e >= b) null else b * e + (h - e) * e }
            Customizado -> null
        }
    }

    companion object { fun deId(id: String) = entries.firstOrNull { it.id == id } }
}

/** Materiais, com a densidade em kg/m³. */
enum class Material(val id: String, val nome: String, val densidade: Double) {
    Aco("aco", "Aço carbono", 7850.0),
    Inox("inox", "Inox 304", 7930.0),
    Aluminio("aluminio", "Alumínio", 2700.0),
    Latao("latao", "Latão", 8500.0),
    Cobre("cobre", "Cobre", 8960.0),
    Outro("outro", "Outra densidade", 0.0);

    companion object { fun deId(id: String) = entries.firstOrNull { it.id == id } ?: Aco }
}

/** Forma usada para montar um perfil customizado. Medidas em mm; [x] e [y] posicionam o centro na prévia. */
@Serializable
data class Forma(
    val tipo: String, // retangulo, circulo, tubo, triangulo
    val subtrai: Boolean = false,
    val a: Double = 0.0, // largura, diâmetro ou diâmetro externo, base do triângulo
    val b: Double = 0.0, // altura, parede do tubo, altura do triângulo
    val x: Double = 0.0,
    val y: Double = 0.0,
) {
    fun area(): Double = when (tipo) {
        "retangulo" -> a * b
        "circulo" -> PI * a * a / 4
        "tubo" -> if (2 * b >= a) 0.0 else PI / 4 * (a * a - (a - 2 * b) * (a - 2 * b))
        "triangulo" -> a * b / 2
        else -> 0.0
    }

    companion object {
        val tipos = listOf("retangulo" to "Retângulo", "circulo" to "Círculo", "tubo" to "Tubo redondo", "triangulo" to "Triângulo")
        fun nomeTipo(t: String) = tipos.firstOrNull { it.first == t }?.second ?: t
        fun nomesMedidas(t: String): Pair<String, String?> = when (t) {
            "retangulo" -> "Largura" to "Altura"
            "circulo" -> "Diâmetro" to null
            "tubo" -> "Diâmetro externo" to "Parede"
            else -> "Base" to "Altura"
        }
    }
}

/** Perfil customizado salvo com nome. */
@Serializable
data class PerfilCustomizado(val nome: String, val formas: List<Forma>) {
    /** Soma das formas, descontando as que subtraem. */
    fun area(): Double = formas.sumOf { if (it.subtrai) -it.area() else it.area() }
}

/** Uma peça da lista do peso de metal. */
@Serializable
data class Peca(
    val perfil: String,
    val material: String,
    val densidade: Double,
    /** Nome da bitola escolhida, ou null para medidas livres. */
    val bitola: String? = null,
    val medidas: Map<String, Double> = emptyMap(),
    /** Comprimento de cada peça em metros. */
    val comprimento: Double = 6.0,
    val quantidade: Int = 1,
    val kgPorMetro: Double,
    val customizado: PerfilCustomizado? = null,
) {
    val pesoPeca: Double get() = kgPorMetro * comprimento
    val subtotal: Double get() = pesoPeca * quantidade
}

object Metal {
    const val DENSIDADE_ACO = 7850.0

    /** kg/m a partir da área em mm² e da densidade em kg/m³ (1 mm² × 1 m = 1e-6 m³). */
    fun kgPorMetro(areaMm2: Double, densidade: Double) = areaMm2 * densidade / 1_000_000

    /** kg/m de catálogo (aço) ajustado para outro material pela razão das densidades. */
    fun kgPorMetroCatalogo(kgAco: Double, densidade: Double) = kgAco * densidade / DENSIDADE_ACO

    fun total(pecas: List<Peca>) = pecas.sumOf { it.subtotal }

    /** "1.234,56 kg" ou, acima de 1.000 kg, "1,235 t (1.234,56 kg)". */
    fun formatarPeso(kg: Double): String =
        if (kg >= 1000) "${Formatos.numero(kg / 1000, 3)} t (${Formatos.numero(kg, 2)} kg)" else "${Formatos.numero(kg, 2)} kg"

    /** Resumo em texto para compartilhar. */
    fun resumo(pecas: List<Peca>, nomeBitola: (Peca) -> String): String = buildString {
        appendLine("Peso de metal (Faz Tudo)")
        appendLine()
        pecas.forEachIndexed { i, p ->
            val material = Material.deId(p.material).let { if (it == Material.Outro) "${Formatos.numeroCurto(p.densidade, 0)} kg/m³" else it.nome }
            appendLine("${i + 1}. ${nomeBitola(p)} — $material")
            appendLine("   ${p.quantidade} × ${Formatos.numeroCurto(p.comprimento)} m · ${Formatos.numero(p.kgPorMetro, 3)} kg/m = ${formatarPeso(p.subtotal)}")
        }
        appendLine()
        appendLine("Total: ${formatarPeso(total(pecas))}")
        append("Estimativa: o peso real varia com a tolerância de fabricação.")
    }
}
