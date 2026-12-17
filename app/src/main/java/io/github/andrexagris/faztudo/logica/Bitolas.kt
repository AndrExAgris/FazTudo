package io.github.andrexagris.faztudo.logica

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Bitola(
    val nome: String,
    val medidas: Map<String, Double> = emptyMap(),
    /** kg/m de catálogo para aço carbono; null = calcular pela geometria. */
    val kgM: Double? = null,
)

@Serializable
data class TabelaBitolas(val perfil: String, val fonte: String, val bitolas: List<Bitola>)

@Serializable
data class ArquivoBitolas(val versao: Int, val observacao: String = "", val tabelas: List<TabelaBitolas>)

/** As tabelas de bitolas (assets/bitolas.json). */
class Bitolas(val arquivo: ArquivoBitolas) {
    fun tabela(perfil: Perfil): TabelaBitolas? = arquivo.tabelas.firstOrNull { it.perfil == perfil.id }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        fun ler(texto: String) = Bitolas(json.decodeFromString(ArquivoBitolas.serializer(), texto))

        /**
         * kg/m de uma peça: com bitola de catálogo, o kg/m do catálogo ajustado ao material; senão, a área da seção
         * (medidas da bitola mais as digitadas) vezes a densidade. null se faltar medida.
         */
        fun kgPorMetro(perfil: Perfil, bitola: Bitola?, medidasDigitadas: Map<String, Double>, densidade: Double): Double? {
            if (densidade <= 0) return null
            bitola?.kgM?.let { return Metal.kgPorMetroCatalogo(it, densidade) }
            val area = perfil.area(medidasDigitadas + (bitola?.medidas ?: emptyMap())) ?: return null
            return Metal.kgPorMetro(area, densidade)
        }
    }
}
