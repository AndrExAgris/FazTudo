package io.github.andrexagris.faztudo.logica

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate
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
    /** Peso de cada unidade em kg, quando o item veio do Peso de metal. */
    val pesoUnitario: Double? = null,
) {
    val total: Long get() = (quantidade * valorUnitario).roundToLong()
    val peso: Double? get() = pesoUnitario?.takeIf { it > 0 }?.let { it * quantidade }
}

/** Item ou serviço guardado para usar de novo nos orçamentos. */
@Serializable
data class ItemCatalogo(val descricao: String = "", val unidade: String = "un", val valorUnitario: Long = 0) {
    fun paraItem(quantidade: Double = 1.0) = Item(descricao, quantidade, unidade, valorUnitario)
}

/** Situação do orçamento. O id vai no banco e no backup: não mude. */
@Serializable
enum class StatusOrcamento(val id: String, val nome: String, val plural: String) {
    @SerialName("rascunho") Rascunho("rascunho", "Rascunho", "Rascunhos"),
    @SerialName("enviado") Enviado("enviado", "Enviado", "Enviados"),
    @SerialName("aprovado") Aprovado("aprovado", "Aprovado", "Aprovados"),
    @SerialName("recusado") Recusado("recusado", "Recusado", "Recusados"),
    @SerialName("concluido") Concluido("concluido", "Concluído", "Concluídos");

    companion object { fun deId(id: String?) = entries.firstOrNull { it.id == id } ?: Rascunho }
}

/** Foto do orçamento: nome do arquivo na pasta de imagens e uma legenda opcional. */
@Serializable
data class Foto(val arquivo: String, val legenda: String = "")

/** Limite de fotos por orçamento, para o PDF caber em mensagem e na memória do aparelho. */
const val MAX_FOTOS = 12
const val MAX_PARCELAS = 60

/** Sinal e parcelas: o sinal é percentual do total ou valor fixo; o que sobra se divide nas parcelas, uma por mês. */
@Serializable
data class CondicaoPagamento(
    val sinal: Ajuste = Ajuste("Sinal"),
    val dataSinal: Long? = null, // epochDay
    /** Quantidade de parcelas do que falta depois do sinal; 0 = sem parcelas. */
    val parcelas: Int = 0,
    /** Vencimento da primeira; as outras caem no mesmo dia dos meses seguintes. */
    val primeira: Long? = null,
) {
    val ativa: Boolean get() = sinal.ativo || parcelas > 0
}

/** Um pagamento combinado, já com o valor em centavos. */
data class Parcela(val nome: String, val valor: Long, val vencimento: Long?)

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
    val status: StatusOrcamento = StatusOrcamento.Rascunho,
    val condicao: CondicaoPagamento = CondicaoPagamento(),
    val fotos: List<Foto> = emptyList(),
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

    val valorSinal: Long get() = condicao.sinal.sobre(total).coerceIn(0, total.coerceAtLeast(0))

    /**
     * O que foi combinado: sinal e parcelas, que somam exatamente o total. Os centavos que não dividem ficam na
     * primeira parcela. Vazio quando não há sinal nem parcelas.
     */
    fun pagamentos(): List<Parcela> {
        if (!condicao.ativa || total <= 0) return emptyList()
        val entrada = valorSinal
        val resto = total - entrada
        val lista = mutableListOf<Parcela>()
        if (entrada > 0) lista += Parcela("Sinal", entrada, condicao.dataSinal)
        val n = condicao.parcelas.coerceIn(0, MAX_PARCELAS).toLong().coerceAtMost(resto).toInt()
        if (resto > 0 && n <= 1) lista += Parcela(if (entrada > 0) "Restante" else "Pagamento único", resto, condicao.primeira)
        else if (resto > 0) for (i in 0 until n) {
            val valor = resto / n + if (i == 0) resto % n else 0
            lista += Parcela("Parcela ${i + 1} de $n", valor, condicao.primeira?.let { LocalDate.ofEpochDay(it).plusMonths(i.toLong()).toEpochDay() })
        }
        return lista
    }

    /** Põe os itens no fim da última categoria (ou da tabela única). */
    fun comItens(novos: List<Item>): Orcamento {
        val base = categorias.ifEmpty { listOf(Categoria()) }
        return copy(categorias = base.dropLast(1) + base.last().let { it.copy(itens = it.itens + novos) })
    }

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

/** Uma etapa da ordem de serviço. */
@Serializable
data class Etapa(val texto: String = "", val feita: Boolean = false)

/** Ordem de serviço: o que fazer, para quem, em quais etapas, e a assinatura de quem recebeu o serviço. Sem valores. */
@Serializable
data class OrdemServico(
    val emissorId: Long? = null,
    val emissor: DadosEmissor = DadosEmissor(),
    val cliente: DadosCliente = DadosCliente(),
    val numero: Int = 1,
    val orcamentoNumero: Int? = null,
    val abertura: Long = 0, // epochDay
    val inicio: Long? = null,
    val fim: Long? = null,
    /** O que será feito, em texto livre; vindo do orçamento, uma linha por item. */
    val servico: String = "",
    val etapas: List<Etapa> = emptyList(),
    val observacoes: String = "",
    val assinaturaResponsavel: String? = null,
    val assinaturaCliente: String? = null,
    /** Dia em que o cliente assinou. */
    val dataAssinatura: Long? = null,
) {
    val feitas: Int get() = etapas.count { it.feita }

    /** "2 de 5 etapas", "Todas as etapas feitas" ou vazio, sem etapas. */
    val andamento: String get() = when {
        etapas.isEmpty() -> ""
        feitas == etapas.size -> "Todas as etapas feitas"
        else -> "$feitas de ${etapas.size} etapa" + if (etapas.size == 1) "" else "s"
    }

    companion object {
        /** Copia emissor, cliente, prazo e itens (sem valores). As etapas saem das categorias ou, sem elas, dos itens. */
        fun deOrcamento(o: Orcamento, numero: Int, hoje: Long): OrdemServico {
            val comNome = o.itens.filter { it.descricao.isNotBlank() }
            val etapas = if (o.comCategorias) o.categorias.map { it.nome } else comNome.map { it.descricao }
            return OrdemServico(
                emissorId = o.emissorId, emissor = o.emissor, cliente = o.cliente, numero = numero, orcamentoNumero = o.numero,
                abertura = hoje, inicio = o.inicio, fim = o.fim,
                servico = o.categorias.filter { c -> c.itens.any { it.descricao.isNotBlank() } }.joinToString("\n") { c ->
                    val itens = c.itens.filter { it.descricao.isNotBlank() }.joinToString("\n") { "${Formatos.numeroCurto(it.quantidade)} ${it.unidade}: ${it.descricao.trim()}" }
                    if (o.comCategorias && c.nome.isNotBlank()) "${c.nome.trim()}\n$itens" else itens
                },
                etapas = etapas.map { it.trim() }.filter { it.isNotEmpty() }.map { Etapa(it) },
                assinaturaResponsavel = o.emissor.assinatura,
            )
        }
    }
}
