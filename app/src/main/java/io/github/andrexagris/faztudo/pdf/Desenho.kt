package io.github.andrexagris.faztudo.pdf

/**
 * Os PDFs são montados como uma lista de operações de desenho por página, em pontos (1/72 de polegada), com a origem
 * no canto superior esquerdo. A montagem é Kotlin puro (testada); o desenho no PdfDocument fica em DesenhoAndroid.kt.
 */
enum class Alinhar { Esquerda, Centro, Direita }

sealed interface Op
/** Texto com a linha de base em [y]. Para Centro, [x] é o centro; para Direita, a borda direita. */
data class OpTexto(val x: Float, val y: Float, val texto: String, val tamanho: Float, val negrito: Boolean = false, val alinhar: Alinhar = Alinhar.Esquerda, val cor: Long = PRETO) : Op
data class OpLinha(val x1: Float, val y1: Float, val x2: Float, val y2: Float, val espessura: Float = 0.6f, val cor: Long = CINZA) : Op
data class OpRetangulo(val x: Float, val y: Float, val largura: Float, val altura: Float, val preenchimento: Long? = null, val borda: Long? = null) : Op
/** Imagem do arquivo [arquivo], encaixada na caixa sem distorcer, no topo; na horizontal, conforme [alinhar]. */
data class OpImagem(val arquivo: String, val x: Float, val y: Float, val largura: Float, val altura: Float, val alinhar: Alinhar = Alinhar.Esquerda) : Op

data class Pagina(val largura: Float, val altura: Float, val ops: List<Op>) {
    val textos: List<String> get() = ops.filterIsInstance<OpTexto>().map { it.texto }
}

const val PRETO = 0xFF1A1A1A
const val CINZA = 0xFF9A9A9A
const val CINZA_TEXTO = 0xFF555555
const val FUNDO_TABELA = 0xFFEDEDED

/** Mede a largura de um texto em pontos. */
fun interface Medidor {
    fun largura(texto: String, tamanho: Float, negrito: Boolean): Float
}

/** Medidor aproximado (testes): 0,5 do tamanho por caractere, 0,55 em negrito. */
val medidorAproximado = Medidor { t, tam, neg -> t.length * tam * if (neg) 0.55f else 0.5f }

object Tamanhos {
    const val MM = 72f / 25.4f
    val A4 = 210 * MM to 297 * MM
    /** 1/3 de A4 deitado: 210 × 99 mm. */
    val BLOQUINHO = 210 * MM to 99 * MM
    val A5_DEITADO = 210 * MM to 148 * MM
}

/** Quebra o texto em linhas que cabem em [largura]; respeita as quebras de linha digitadas. */
fun Medidor.quebrar(texto: String, largura: Float, tamanho: Float, negrito: Boolean = false): List<String> {
    val linhas = mutableListOf<String>()
    for (paragrafo in texto.split('\n')) {
        var atual = ""
        for (palavra in paragrafo.split(' ').filter { it.isNotEmpty() }) {
            val tentativa = if (atual.isEmpty()) palavra else "$atual $palavra"
            if (largura(tentativa, tamanho, negrito) <= largura) { atual = tentativa; continue }
            if (atual.isNotEmpty()) linhas += atual
            // palavra maior que a linha: corta
            var resto = palavra
            while (largura(resto, tamanho, negrito) > largura && resto.length > 1) {
                var n = resto.length - 1
                while (n > 1 && largura(resto.substring(0, n), tamanho, negrito) > largura) n--
                linhas += resto.substring(0, n)
                resto = resto.substring(n)
            }
            atual = resto
        }
        linhas += atual
    }
    return linhas
}
