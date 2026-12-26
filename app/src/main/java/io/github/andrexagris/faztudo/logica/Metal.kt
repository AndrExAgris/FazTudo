package io.github.andrexagris.faztudo.logica

import kotlinx.serialization.Serializable
import kotlin.math.PI
import kotlin.math.sqrt

/** Uma medida do formato, sempre em milímetros. [opcional]: pode ficar vazia (a tela soldada repete a abertura). */
data class Medida(val id: String, val nome: String, val opcional: Boolean = false)

/** Grupos da tela de escolha do formato. */
enum class Grupo(val nome: String) { Barras("Barras"), Tubos("Tubos"), Perfis("Perfis"), Chapas("Chapas e telas"), Outros("Outros") }

/**
 * Formatos do peso de metal. [area] recebe as medidas em mm e devolve a área da seção em mm² (barras, tubos e perfis);
 * [kgPorM2] devolve o kg/m² das chapas e telas ([superficie]). [catalogo]: perfis laminados, cuja tabela traz o kg/m do
 * catálogo do fabricante. [cartao]: nome curto no cartão, embaixo do título do grupo.
 */
enum class Perfil(
    val id: String,
    val nome: String,
    val cartao: String,
    val grupo: Grupo,
    val medidas: List<Medida>,
    val catalogo: Boolean = false,
    val superficie: Boolean = false,
) {
    BarraRedonda("barra_redonda", "Barra redonda", "Redonda", Grupo.Barras, listOf(Medida("d", "Diâmetro"))),
    BarraQuadrada("barra_quadrada", "Barra quadrada", "Quadrada", Grupo.Barras, listOf(Medida("a", "Lado"))),
    BarraChata("barra_chata", "Barra chata", "Chata", Grupo.Barras, listOf(Medida("l", "Largura"), Medida("e", "Espessura"))),
    BarraSextavada("barra_sextavada", "Barra sextavada", "Sextavada", Grupo.Barras, listOf(Medida("d", "Entre faces"))),
    TuboRedondo("tubo_redondo", "Tubo redondo", "Redondo", Grupo.Tubos, listOf(Medida("d", "Diâmetro externo"), Medida("e", "Parede"))),
    TuboQuadrado("tubo_quadrado", "Tubo quadrado (metalon)", "Quadrado", Grupo.Tubos, listOf(Medida("a", "Lado"), Medida("e", "Parede"))),
    TuboRetangular("tubo_retangular", "Tubo retangular (metalon)", "Retangular", Grupo.Tubos, listOf(Medida("l", "Largura"), Medida("h", "Altura"), Medida("e", "Parede"))),
    CantoneiraIguais("cantoneira_iguais", "Cantoneira de abas iguais", "Cantoneira", Grupo.Perfis, listOf(Medida("a", "Aba"), Medida("e", "Espessura")), catalogo = true),
    CantoneiraDesiguais("cantoneira_desiguais", "Cantoneira de abas desiguais", "Cantoneira desigual", Grupo.Perfis, listOf(Medida("a", "Aba maior"), Medida("b", "Aba menor"), Medida("e", "Espessura"))),
    UDobrado("u_dobrado", "Perfil U dobrado", "U dobrado", Grupo.Perfis, listOf(Medida("h", "Alma"), Medida("b", "Aba"), Medida("e", "Espessura"))),
    ULaminado("u_laminado", "Perfil U laminado", "U laminado", Grupo.Perfis, listOf(Medida("h", "Altura"), Medida("b", "Aba"), Medida("tw", "Alma"), Medida("tf", "Mesa")), catalogo = true),
    IW("i_w", "Perfil I / W", "I / W", Grupo.Perfis, listOf(Medida("h", "Altura"), Medida("b", "Mesa"), Medida("tw", "Alma"), Medida("tf", "Espessura da mesa")), catalogo = true),
    T("t", "Perfil T", "T", Grupo.Perfis, listOf(Medida("b", "Mesa"), Medida("h", "Altura"), Medida("e", "Espessura")), catalogo = true),
    Chapa("chapa", "Chapa lisa", "Chapa lisa", Grupo.Chapas, listOf(Medida("e", "Espessura")), superficie = true),
    ChapaXadrez("chapa_xadrez", "Chapa xadrez", "Chapa xadrez", Grupo.Chapas, listOf(Medida("e", "Espessura nominal")), catalogo = true, superficie = true),
    ChapaExpandida(
        "chapa_expandida", "Chapa expandida", "Chapa expandida", Grupo.Chapas,
        listOf(Medida("a", "Malha menor (de centro a centro)"), Medida("c", "Cordão"), Medida("e", "Espessura")), catalogo = true, superficie = true,
    ),
    TelaSoldada(
        "tela_soldada", "Tela soldada", "Tela metálica", Grupo.Chapas,
        listOf(Medida("d", "Diâmetro do fio"), Medida("a", "Abertura da malha"), Medida("b", "Abertura no outro sentido", opcional = true)), superficie = true,
    ),
    TelaOndulada("tela_ondulada", "Tela ondulada", "Tela metálica", Grupo.Chapas, listOf(Medida("d", "Diâmetro do fio"), Medida("a", "Abertura da malha")), superficie = true),
    Customizado("customizado", "Perfil customizado", "Perfil customizado", Grupo.Outros, emptyList());

    /** As duas telas aparecem num cartão só; a escolha entre soldada e ondulada fica no passo da medida. */
    val tela: Boolean get() = this == TelaSoldada || this == TelaOndulada

    /** Área da seção em mm², pelas medidas. Faltando medida ou com medida impossível, devolve null. */
    fun area(m: Map<String, Double>): Double? {
        fun v(id: String) = m[id]?.takeIf { it > 0 }
        return when (this) {
            BarraRedonda -> v("d")?.let { PI * it * it / 4 }
            BarraQuadrada -> v("a")?.let { it * it }
            BarraChata -> v("l")?.let { l -> v("e")?.let { l * it } }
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
            Chapa, ChapaXadrez, ChapaExpandida, TelaSoldada, TelaOndulada, Customizado -> null
        }
    }

    /**
     * Contorno externo da seção em mm, pelas medidas: o que o pincel alcança numa barra solta. Nos tubos, só o lado de
     * fora; cantos vivos, sem descontar raios. null se faltar medida ou se o formato não tiver contorno definido.
     */
    fun contorno(m: Map<String, Double>): Double? {
        fun v(id: String) = m[id]?.takeIf { it > 0 }
        fun soma(vararg partes: Pair<String, Int>): Double? {
            var total = 0.0
            for ((id, vezes) in partes) total += (v(id) ?: return null) * vezes
            return total.takeIf { it > 0 }
        }
        return when (this) {
            BarraRedonda, TuboRedondo -> v("d")?.let { PI * it }
            BarraQuadrada, TuboQuadrado -> soma("a" to 4)
            BarraChata -> soma("l" to 2, "e" to 2)
            BarraSextavada -> v("d")?.let { 2 * sqrt(3.0) * it }
            TuboRetangular -> soma("l" to 2, "h" to 2)
            CantoneiraIguais -> soma("a" to 4)
            CantoneiraDesiguais -> soma("a" to 2, "b" to 2)
            UDobrado -> soma("h" to 2, "b" to 4, "e" to -2)
            ULaminado, IW -> soma("h" to 2, "b" to 4, "tw" to -2)
            T -> soma("b" to 2, "h" to 2)
            Chapa, ChapaXadrez, ChapaExpandida, TelaSoldada, TelaOndulada, Customizado -> null
        }
    }

    /**
     * Superfície para pintar de cada m² de chapa ou tela: as duas faces na chapa lisa e na xadrez; nas telas e na chapa
     * expandida, o contorno dos fios ou cordões vezes o comprimento deles (o mesmo que entra no cálculo do peso).
     */
    fun pinturaPorM2(m: Map<String, Double>): Double? {
        fun v(id: String) = m[id]?.takeIf { it > 0 }
        // kg/m² com densidade 1000 = volume em mm (m³ de metal por mil m²).
        fun fios(contorno: Double, area: Double) = kgPorM2(m, 1000.0)?.let { it * contorno / area }
        return when (this) {
            Chapa, ChapaXadrez -> 2.0
            ChapaExpandida -> { val c = v("c") ?: return null; val e = v("e") ?: return null; fios(2 * (c + e), c * e) }
            TelaSoldada, TelaOndulada -> { val d = v("d") ?: return null; fios(PI * d, PI * d * d / 4) }
            else -> null
        }
    }

    /**
     * kg/m² das chapas e telas pela geometria (medidas em mm, densidade em kg/m³). A chapa xadrez depende da tabela do
     * fabricante (ver [Metal.xadrezKgM2]) e devolve null aqui, como os formatos que não são de superfície.
     */
    fun kgPorM2(m: Map<String, Double>, densidade: Double): Double? {
        fun v(id: String) = m[id]?.takeIf { it > 0 }
        if (densidade <= 0) return null
        return when (this) {
            Chapa -> v("e")?.let { it * densidade / 1000 }
            ChapaExpandida -> {
                // Cada losango tem dois cordões de largura c e espessura e a cada passo a da malha menor.
                val a = v("a") ?: return null; val c = v("c") ?: return null; val e = v("e") ?: return null
                if (2 * c >= a) null else 2 * c * e / a * densidade / 1000
            }
            TelaSoldada -> {
                // Fios retos nos dois sentidos: (1000 / passo) fios por metro, passo = abertura + fio.
                val d = v("d") ?: return null; val a = v("a") ?: return null; val b = v("b") ?: a
                PI * d * d / 4 * densidade / 1000 * (1 / (a + d) + 1 / (b + d))
            }
            TelaOndulada -> {
                // Haver & Boecker, tela tecida de aço: G = 12,7 × d² ÷ (abertura + d), já com a ondulação dos fios.
                val d = v("d") ?: return null; val a = v("a") ?: return null
                Metal.FATOR_TELA_TECIDA * d * d / (a + d) * densidade / Metal.DENSIDADE_ACO
            }
            else -> null
        }
    }

    companion object { fun deId(id: String) = entries.firstOrNull { it.id == id } }
}

/** Material, com a densidade em kg/m³ e a fonte (lidos do bitolas.json). */
@Serializable
data class Material(val id: String, val nome: String, val densidade: Double, val fonte: String = "") {
    companion object {
        const val ACO = "aco"
        /** Densidade digitada pela pessoa. */
        const val OUTRO = "outro"
    }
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
        val tipos = listOf("retangulo" to "Retângulo", "circulo" to "Círculo", "tubo" to "Tubo", "triangulo" to "Triângulo")
        fun nomeTipo(t: String) = tipos.firstOrNull { it.first == t }?.second ?: t
        fun nomesMedidas(t: String): Pair<String, String?> = when (t) {
            "retangulo" -> "Largura" to "Altura"
            "circulo" -> "Diâmetro" to null
            "tubo" -> "Diâmetro externo" to "Parede"
            else -> "Base" to "Altura"
        }
    }
}

/** Perímetro externo da forma, em mm. */
private fun Forma.perimetro(): Double = when (tipo) {
    "retangulo" -> 2 * (a + b)
    "circulo", "tubo" -> PI * a
    "triangulo" -> a + 2 * sqrt(a * a / 4 + b * b) // isósceles, como na prévia
    else -> 0.0
}

/** Perfil customizado salvo com nome. */
@Serializable
data class PerfilCustomizado(val nome: String, val formas: List<Forma>) {
    /** Soma das formas, descontando as que subtraem. */
    fun area(): Double = formas.sumOf { if (it.subtrai) -it.area() else it.area() }

    /** Contorno externo em mm quando há uma só forma cheia; com várias, elas podem se encostar e o app não adivinha (null). */
    fun contorno(): Double? = formas.filter { !it.subtrai }.singleOrNull()?.perimetro()?.takeIf { it > 0 }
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
    /** Chapas e telas: largura da peça em metros (o comprimento fica em [comprimento]) e o kg/m². */
    val largura: Double? = null,
    val kgPorM2: Double? = null,
) {
    val pesoPeca: Double get() = kgPorMetro * comprimento
    val subtotal: Double get() = pesoPeca * quantidade
    val superficie: Boolean get() = Perfil.deId(perfil)?.superficie == true

    /** Largura em metros; nas chapas salvas antes da versão 0.2 ela estava em medidas["l"], em mm. */
    val larguraM: Double? get() = largura ?: medidas["l"]?.takeIf { superficie }?.div(1000)
    val kgM2: Double? get() = kgPorM2 ?: larguraM?.takeIf { it > 0 }?.let { kgPorMetro / it }
}

object Metal {
    const val DENSIDADE_ACO = 7850.0

    /** Constante da fórmula de peso de tela tecida de aço da Haver & Boecker (kg/m², fio e abertura em mm). */
    const val FATOR_TELA_TECIDA = 12.7

    /**
     * kg/m² da chapa xadrez pela espessura nominal [e] (mm), a partir da tabela do fabricante ([pontos]: espessura → kg/m²).
     * Entre duas linhas, interpola; fora da tabela, soma à chapa lisa o relevo da linha mais próxima.
     */
    fun xadrezKgM2(e: Double, pontos: List<Pair<Double, Double>>, densidadeBase: Double): Double? {
        if (e <= 0 || pontos.isEmpty()) return null
        val p = pontos.sortedBy { it.first }
        fun lisa(x: Double) = x * densidadeBase / 1000
        fun comRelevo(ref: Pair<Double, Double>) = lisa(e) + ref.second - lisa(ref.first)
        if (e <= p.first().first) return comRelevo(p.first())
        if (e >= p.last().first) return comRelevo(p.last())
        val i = p.indexOfFirst { it.first >= e }
        val (e0, k0) = p[i - 1]; val (e1, k1) = p[i]
        return k0 + (k1 - k0) * (e - e0) / (e1 - e0)
    }

    /** A peça como item de orçamento: descrição, quantidade e peso. O valor fica para a pessoa digitar. */
    fun paraItem(p: Peca, nome: String, material: String): Item {
        val l = p.larguraM
        val tamanho = if (p.superficie && l != null) "${Formatos.numeroCurto(l)} × ${Formatos.numeroCurto(p.comprimento)} m" else "${Formatos.numeroCurto(p.comprimento)} m"
        return Item("$nome, ${material.replaceFirstChar { it.lowercase() }}, $tamanho", p.quantidade.toDouble(), "un", 0, p.pesoPeca)
    }

    /** Superfície para pintura da lista: o total em m² e as peças que ficaram fora da conta. */
    data class Pintura(val m2: Double, val fora: List<Peca>)

    /** m² para pintar em cada peça ([medidas] completas), ou null quando não dá para saber o contorno. */
    fun pinturaPeca(p: Peca, medidas: Map<String, Double>): Double? {
        val perfil = Perfil.deId(p.perfil) ?: return null
        if (perfil.superficie) {
            val largura = p.larguraM ?: return null
            return perfil.pinturaPorM2(medidas)?.let { it * largura * p.comprimento }
        }
        val contorno = if (perfil == Perfil.Customizado) p.customizado?.contorno() else perfil.contorno(medidas)
        return contorno?.let { it / 1000 * p.comprimento }
    }

    fun pintura(pecas: List<Peca>, medidas: (Peca) -> Map<String, Double>): Pintura {
        var total = 0.0
        val fora = mutableListOf<Peca>()
        for (p in pecas) pinturaPeca(p, medidas(p))?.let { total += it * p.quantidade } ?: fora.add(p)
        return Pintura(total, fora)
    }

    /**
     * Comprimento de cada peça, em metros, para que [quantidade] peças somem [pesoTotal] kg. [kgPorMetro] é o peso de um
     * metro da peça (nas chapas, já vezes a largura).
     */
    fun comprimentoPeloPeso(pesoTotal: Double, kgPorMetro: Double, quantidade: Int): Double? =
        if (pesoTotal > 0 && kgPorMetro > 0 && quantidade > 0) pesoTotal / (kgPorMetro * quantidade) else null

    /** kg/m a partir da área em mm² e da densidade em kg/m³ (1 mm² × 1 m = 1e-6 m³). */
    fun kgPorMetro(areaMm2: Double, densidade: Double) = areaMm2 * densidade / 1_000_000

    /** kg/m de catálogo (aço) ajustado para outro material pela razão das densidades. */
    fun kgPorMetroCatalogo(kgAco: Double, densidade: Double) = kgAco * densidade / DENSIDADE_ACO

    fun total(pecas: List<Peca>) = pecas.sumOf { it.subtotal }

    /** "1.234,56 kg" ou, acima de 1.000 kg, "1,235 t (1.234,56 kg)". */
    fun formatarPeso(kg: Double): String =
        if (kg >= 1000) "${Formatos.numero(kg / 1000, 3)} t (${Formatos.numero(kg, 2)} kg)" else "${Formatos.numero(kg, 2)} kg"

    /** "3,978 kg/m" ou, nas chapas e telas, "27,00 kg/m²". */
    fun taxa(valor: Double, superficie: Boolean) = if (superficie) "${Formatos.numero(valor, 2)} kg/m²" else "${Formatos.numero(valor, 3)} kg/m"

    /** "2 × 6 m · 3,978 kg/m" ou, nas chapas e telas, "2 peças de 1,2 × 3 m · 27,00 kg/m²". */
    fun detalhe(p: Peca): String {
        val l = p.larguraM
        val k = p.kgM2
        return if (p.superficie && l != null && k != null) {
            "${p.quantidade} peça${if (p.quantidade == 1) "" else "s"} de ${Formatos.numeroCurto(l)} × ${Formatos.numeroCurto(p.comprimento)} m · ${taxa(k, true)}"
        } else "${p.quantidade} × ${Formatos.numeroCurto(p.comprimento)} m · ${taxa(p.kgPorMetro, false)}"
    }

    /** Resumo em texto para compartilhar, com a superfície para pintura quando houver. */
    fun resumo(pecas: List<Peca>, nomeBitola: (Peca) -> String, nomeMaterial: (Peca) -> String, pintura: Pintura? = null): String = buildString {
        appendLine("Peso de metal (Faz Tudo)")
        appendLine()
        pecas.forEachIndexed { i, p ->
            appendLine("${i + 1}. ${nomeBitola(p)}, ${nomeMaterial(p)}")
            appendLine("   ${detalhe(p)} = ${formatarPeso(p.subtotal)}")
        }
        appendLine()
        appendLine("Total: ${formatarPeso(total(pecas))}")
        if (pintura != null && pintura.m2 > 0) appendLine("Superfície para pintura: cerca de ${Formatos.numero(pintura.m2, 2)} m² (sem descontar soldas e encontros)")
        append("Estimativa: o peso real varia com a tolerância de fabricação.")
    }
}
