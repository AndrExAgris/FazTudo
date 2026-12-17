package io.github.andrexagris.faztudo.logica

import kotlinx.serialization.Serializable
import kotlin.math.roundToLong

/** Dados de quem emite o documento. [logo] e [assinatura] são nomes de arquivo na pasta de imagens do app. */
@Serializable
data class DadosEmissor(
    val nome: String = "",
    val fantasia: String = "",
    val documento: String = "",
    val endereco: String = "",
    val cidadeUf: String = "",
    val telefone: String = "",
    val email: String = "",
    val pix: String = "",
    val logo: String? = null,
    val assinatura: String? = null,
) {
    val vazio: Boolean get() = nome.isBlank() && fantasia.isBlank()
    /** Nome principal: o fantasia, se houver; senão a razão social. */
    val nomeExibido: String get() = fantasia.ifBlank { nome }
}

@Serializable
data class DadosCliente(
    val nome: String = "",
    val documento: String = "",
    val telefone: String = "",
    val endereco: String = "",
)

@Serializable
data class Item(
    val descricao: String = "",
    val quantidade: Double = 1.0,
    val unidade: String = "un",
    val valorUnitario: Long = 0, // centavos
) {
    val total: Long get() = (quantidade * valorUnitario).roundToLong()
}

/** Seção de itens. Sem categorias, o orçamento tem uma só, com nome vazio. */
@Serializable
data class Categoria(val nome: String = "", val itens: List<Item> = emptyList()) {
    val subtotal: Long get() = itens.sumOf { it.total }
}

/** Desconto, taxa ou imposto: percentual sobre o subtotal ou valor fixo em centavos. */
@Serializable
data class Ajuste(
    val nome: String = "",
    val percentual: Boolean = true,
    val taxa: Double = 0.0, // em %
    val valor: Long = 0, // centavos
) {
    fun sobre(subtotal: Long): Long = if (percentual) (subtotal * taxa / 100).roundToLong() else valor
    val ativo: Boolean get() = if (percentual) taxa != 0.0 else valor != 0L
}

val UNIDADES = listOf("un", "m", "m²", "kg", "h", "vb")
val FORMAS_PAGAMENTO = listOf("Pix", "Dinheiro", "Cartão", "Boleto", "Parcelado")

@Serializable
data class Orcamento(
    val emissorId: Long? = null,
    val emissor: DadosEmissor = DadosEmissor(),
    val cliente: DadosCliente = DadosCliente(),
    val numero: Int = 1,
    val emissao: Long = 0, // epochDay
    val validadeDias: Int = 15,
    val inicio: Long? = null,
    val fim: Long? = null,
    val categorias: List<Categoria> = listOf(Categoria()),
    val desconto: Ajuste = Ajuste("Desconto"),
    val taxa: Ajuste = Ajuste("Deslocamento", percentual = false),
    val imposto: Ajuste = Ajuste("Imposto"),
    val pagamento: String = "",
    val observacoes: String = "",
) {
    /** Com categorias quando há mais de uma seção ou a única tem nome. */
    val comCategorias: Boolean get() = categorias.size > 1 || categorias.firstOrNull()?.nome?.isNotBlank() == true
    val itens: List<Item> get() = categorias.flatMap { it.itens }
    val subtotal: Long get() = categorias.sumOf { it.subtotal }
    val valorDesconto: Long get() = desconto.sobre(subtotal)
    val valorTaxa: Long get() = taxa.sobre(subtotal)
    /** Imposto: sempre percentual sobre o subtotal. */
    val valorImposto: Long get() = (subtotal * imposto.taxa / 100).roundToLong()
    val total: Long get() = subtotal - valorDesconto + valorTaxa + valorImposto
    val validoAte: Long get() = emissao + validadeDias

    /** "Orçamento nº 12: Portão (2 m²), Instalação…" usado no "referente a" do recibo. */
    fun resumoItens(max: Int = 4): String {
        val nomes = itens.map { it.descricao.trim() }.filter { it.isNotEmpty() }
        if (nomes.isEmpty()) return ""
        val mostra = nomes.take(max).joinToString(", ")
        return if (nomes.size > max) "$mostra e mais ${nomes.size - max}" else mostra
    }
}

@Serializable
data class Recibo(
    val emissorId: Long? = null,
    val emissor: DadosEmissor = DadosEmissor(),
    val pagador: DadosCliente = DadosCliente(),
    val numero: Int = 1,
    val valor: Long = 0,
    val extenso: String = "",
    /** true quando a pessoa editou o texto por extenso: aí ele não acompanha mais o valor. */
    val extensoEditado: Boolean = false,
    val referente: String = "",
    val pagamento: String = "",
    val dataPagamento: Long = 0,
    val periodo: String = "",
    val local: String = "",
    val dataEmissao: Long = 0,
    val observacoes: String = "",
    val assinaturaRecebedor: String? = null,
    val assinaturaPagador: String? = null,
    val rodape: Boolean = true,
    val orcamentoNumero: Int? = null,
) {
    companion object {
        /** Recibo a partir de um orçamento: emissor, cliente como pagador, total e referência. Tudo editável depois. */
        fun deOrcamento(o: Orcamento, numero: Int, hoje: Long, rodape: Boolean): Recibo {
            val resumo = o.resumoItens()
            return Recibo(
                emissorId = o.emissorId, emissor = o.emissor, pagador = o.cliente, numero = numero,
                valor = o.total, extenso = Extenso.reais(o.total),
                referente = "Orçamento nº ${o.numero}" + if (resumo.isNotEmpty()) ": $resumo" else "",
                pagamento = o.pagamento, dataPagamento = hoje, local = o.emissor.cidadeUf, dataEmissao = hoje,
                rodape = rodape, orcamentoNumero = o.numero,
            )
        }
    }
}
