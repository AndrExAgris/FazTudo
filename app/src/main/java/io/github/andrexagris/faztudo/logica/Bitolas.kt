package io.github.andrexagris.faztudo.logica

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Bitola(
    val nome: String,
    val medidas: Map<String, Double> = emptyMap(),
    /** kg/m de catálogo; null = calcular pela geometria. */
    val kgM: Double? = null,
    /** kg/m² de catálogo (chapas e telas); null = calcular pela geometria. */
    val kgM2: Double? = null,
    /** Nomes desta linha em versões anteriores: as peças salvas guardam o nome. */
    val nomesAntigos: List<String> = emptyList(),
    /** true quando a linha não pôde ser conferida com o catálogo de um fabricante (o app avisa). */
    val naoConferida: Boolean = false,
    /** true quando o peso é de catálogo, mas a mesa e a alma vêm de uma tabela que não é de fabricante: a superfície para pintura é menos certa. */
    val contornoNaoConferido: Boolean = false,
)

/**
 * Tabela de um formato. Sem [material], vale para aço carbono e os valores de catálogo se ajustam a outro material pela
 * razão das densidades; com [material], vale só para ele.
 */
@Serializable
data class TabelaBitolas(val perfil: String, val fonte: String, val material: String? = null, val bitolas: List<Bitola>)

@Serializable
data class ArquivoBitolas(
    val versao: Int,
    val observacao: String = "",
    val materiais: List<Material> = emptyList(),
    /** Materiais comuns de cada formato, pelo id do formato. */
    val comuns: Map<String, List<String>> = emptyMap(),
    val tabelas: List<TabelaBitolas>,
)

/** As tabelas de bitolas e os materiais (assets/bitolas.json). */
class Bitolas(val arquivo: ArquivoBitolas) {
    val materiais: List<Material> get() = arquivo.materiais

    fun material(id: String): Material? = arquivo.materiais.firstOrNull { it.id == id }

    /** Os materiais comuns do formato; sem lista no arquivo, todos. */
    fun comuns(perfil: Perfil): List<Material> =
        arquivo.comuns[perfil.id]?.mapNotNull(::material)?.takeIf { it.isNotEmpty() } ?: materiais

    /** A tabela do formato para o material: a própria do material, se houver, senão a geral (aço). */
    fun tabela(perfil: Perfil, material: String? = null): TabelaBitolas? {
        val doFormato = arquivo.tabelas.filter { it.perfil == perfil.id }
        return doFormato.firstOrNull { material != null && it.material == material } ?: doFormato.firstOrNull { it.material == null }
    }

    /** A linha da tabela com esse nome, atual ou de uma versão anterior. */
    fun bitola(perfil: Perfil, material: String?, nome: String?): Bitola? {
        val lista = nome?.let { tabela(perfil, material)?.bitolas } ?: return null
        return lista.firstOrNull { it.nome == nome } ?: lista.firstOrNull { nome in it.nomesAntigos }
    }

    /** As medidas da peça, completadas pela tabela: peças salvas antes da 0.3 não guardavam a mesa e a alma dos perfis I, W e U. */
    fun medidas(p: Peca): Map<String, Double> =
        Perfil.deId(p.perfil)?.let { bitola(it, p.material, p.bitola) }?.medidas.orEmpty() + p.medidas

    /** A superfície para pintura desta peça usa medidas que não vieram do catálogo de um fabricante? */
    fun contornoNaoConferido(p: Peca): Boolean = Perfil.deId(p.perfil)?.let { bitola(it, p.material, p.bitola) }?.contornoNaoConferido == true

    /** Densidade do material para o qual a tabela foi feita. */
    fun densidadeBase(t: TabelaBitolas?): Double = t?.material?.let { material(it)?.densidade } ?: Metal.DENSIDADE_ACO

    /**
     * Peso por unidade do formato: kg/m nas barras, tubos e perfis; kg/m² nas chapas e telas. Com bitola de catálogo,
     * o valor do catálogo ajustado ao material; senão, a geometria (medidas da bitola ou as digitadas). null se faltar
     * medida ou se a medida for impossível.
     */
    fun calcular(perfil: Perfil, material: String?, bitola: Bitola?, medidasLivres: Map<String, Double>, densidade: Double): Double? {
        if (densidade <= 0 || perfil == Perfil.Customizado) return null
        val t = tabela(perfil, material)
        val fator = densidade / densidadeBase(t)
        val medidas = bitola?.medidas?.takeIf { it.isNotEmpty() } ?: medidasLivres
        if (perfil.superficie) {
            bitola?.kgM2?.let { return it * fator }
            if (perfil == Perfil.ChapaXadrez) {
                val pontos = t?.bitolas?.mapNotNull { b -> b.medidas["e"]?.let { e -> b.kgM2?.let { e to it } } }.orEmpty()
                return medidas["e"]?.let { Metal.xadrezKgM2(it, pontos, densidadeBase(t)) }?.times(fator)
            }
            return perfil.kgPorM2(medidas, densidade)
        }
        bitola?.kgM?.let { return it * fator }
        val area = perfil.area(medidasLivres + (bitola?.medidas ?: emptyMap())) ?: return null
        return Metal.kgPorMetro(area, densidade)
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        fun ler(texto: String) = Bitolas(json.decodeFromString(ArquivoBitolas.serializer(), texto))
    }
}
