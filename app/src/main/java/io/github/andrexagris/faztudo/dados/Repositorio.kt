package io.github.andrexagris.faztudo.dados

import android.util.Base64
import io.github.andrexagris.faztudo.logica.DadosCliente
import io.github.andrexagris.faztudo.logica.DadosEmissor
import io.github.andrexagris.faztudo.logica.Orcamento
import io.github.andrexagris.faztudo.logica.Peca
import io.github.andrexagris.faztudo.logica.PerfilCustomizado
import io.github.andrexagris.faztudo.logica.Recibo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

data class Salvo<T>(val id: Long, val dados: T)
data class EmissorSalvo(val id: Long, val padrao: Boolean, val dados: DadosEmissor)

/** Linha das listas de orçamentos e recibos. */
data class ResumoDocumento(val id: Long, val numero: Int, val nome: String, val data: Long, val valor: Long, val busca: String)

@Serializable
data class Backup(
    val app: String = "FazTudo",
    val versao: Int = 1,
    val criadoEm: String = "",
    val emissores: List<ItemBackup<DadosEmissor>> = emptyList(),
    val clientes: List<ItemBackup<DadosCliente>> = emptyList(),
    val orcamentos: List<ItemBackup<Orcamento>> = emptyList(),
    val recibos: List<ItemBackup<Recibo>> = emptyList(),
    val perfis: List<ItemBackup<PerfilCustomizado>> = emptyList(),
    val pecas: List<Peca> = emptyList(),
    /** Logos e assinaturas: nome do arquivo → PNG em base64. */
    val imagens: Map<String, String> = emptyMap(),
)

@Serializable
data class ItemBackup<T>(val id: Long, val dados: T, val padrao: Boolean = false)

class Repositorio(private val dao: Acesso, val imagens: Imagens) {
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private fun busca(vararg partes: String) = partes.joinToString(" ").lowercase()

    // Emissores
    val emissores: Flow<List<EmissorSalvo>> = dao.emissores().map { l -> l.map { EmissorSalvo(it.id, it.padrao, json.decodeFromString(it.json)) } }
    suspend fun emissoresAgora() = dao.emissoresAgora().map { EmissorSalvo(it.id, it.padrao, json.decodeFromString(it.json)) }
    suspend fun emissor(id: Long) = dao.emissor(id)?.let { EmissorSalvo(it.id, it.padrao, json.decodeFromString(it.json)) }
    suspend fun salvarEmissor(id: Long?, dados: DadosEmissor, padrao: Boolean): Long {
        val primeiro = dao.emissoresAgora().none { it.id != id }
        val novo = dao.salvarEmissor(EmissorEntidade(id ?: 0, padrao || primeiro, dados.nomeExibido, json.encodeToString(DadosEmissor.serializer(), dados)))
        if (padrao || primeiro) dao.tirarPadrao(novo)
        return novo
    }
    suspend fun excluirEmissor(id: Long) {
        val era = dao.emissor(id)?.padrao == true
        dao.excluirEmissor(id)
        if (era) dao.emissoresAgora().firstOrNull()?.let { dao.salvarEmissor(it.copy(padrao = true)) }
    }

    // Clientes
    val clientes: Flow<List<Salvo<DadosCliente>>> = dao.clientes().map { l -> l.map { Salvo(it.id, json.decodeFromString<DadosCliente>(it.json)) } }
    suspend fun cliente(id: Long) = dao.cliente(id)?.let { Salvo(it.id, json.decodeFromString<DadosCliente>(it.json)) }
    suspend fun salvarCliente(id: Long?, c: DadosCliente): Long =
        dao.salvarCliente(ClienteEntidade(id ?: 0, c.nome, json.encodeToString(DadosCliente.serializer(), c)))
    suspend fun excluirCliente(id: Long) = dao.excluirCliente(id)

    // Orçamentos
    val orcamentos: Flow<List<ResumoDocumento>> = dao.orcamentos().map { l -> l.map { ResumoDocumento(it.id, it.numero, it.cliente, it.emissao, it.total, it.busca) } }
    suspend fun orcamento(id: Long): Orcamento? = dao.orcamento(id)?.let { json.decodeFromString(it.json) }
    suspend fun salvarOrcamento(id: Long?, o: Orcamento): Long = dao.salvarOrcamento(
        OrcamentoEntidade(
            id ?: 0, o.emissorId, o.numero, o.cliente.nome, o.emissao, o.total,
            busca(o.numero.toString(), o.cliente.nome, o.emissor.nomeExibido, o.resumoItens(50)), System.currentTimeMillis(),
            json.encodeToString(Orcamento.serializer(), o),
        ),
    )
    suspend fun excluirOrcamento(id: Long) = dao.excluirOrcamento(id)
    suspend fun proximoNumeroOrcamento(emissorId: Long?) = (dao.maiorNumeroOrcamento(emissorId) ?: 0) + 1

    // Recibos
    val recibos: Flow<List<ResumoDocumento>> = dao.recibos().map { l -> l.map { ResumoDocumento(it.id, it.numero, it.pagador, it.data, it.valor, it.busca) } }
    suspend fun recibo(id: Long): Recibo? = dao.recibo(id)?.let { json.decodeFromString(it.json) }
    suspend fun salvarRecibo(id: Long?, r: Recibo): Long = dao.salvarRecibo(
        ReciboEntidade(
            id ?: 0, r.emissorId, r.numero, r.pagador.nome, r.dataEmissao, r.valor,
            busca(r.numero.toString(), r.pagador.nome, r.emissor.nomeExibido, r.referente), System.currentTimeMillis(),
            json.encodeToString(Recibo.serializer(), r),
        ),
    )
    suspend fun excluirRecibo(id: Long) = dao.excluirRecibo(id)
    suspend fun proximoNumeroRecibo(emissorId: Long?) = (dao.maiorNumeroRecibo(emissorId) ?: 0) + 1

    // Perfis customizados
    val perfis: Flow<List<Salvo<PerfilCustomizado>>> = dao.perfis().map { l -> l.map { Salvo(it.id, json.decodeFromString<PerfilCustomizado>(it.json)) } }
    suspend fun perfil(id: Long) = dao.perfil(id)?.let { Salvo(it.id, json.decodeFromString<PerfilCustomizado>(it.json)) }
    suspend fun salvarPerfil(id: Long?, p: PerfilCustomizado) = dao.salvarPerfil(PerfilEntidade(id ?: 0, p.nome, json.encodeToString(PerfilCustomizado.serializer(), p)))
    suspend fun excluirPerfil(id: Long) = dao.excluirPerfil(id)

    // Lista de peças
    val pecas: Flow<List<Salvo<Peca>>> = dao.pecas().map { l -> l.map { Salvo(it.id, json.decodeFromString<Peca>(it.json)) } }
    suspend fun adicionarPeca(p: Peca) = dao.inserirPeca(PecaEntidade(0, dao.maiorOrdem() + 1, json.encodeToString(Peca.serializer(), p)))
    suspend fun excluirPeca(id: Long) = dao.excluirPeca(id)
    suspend fun peca(id: Long) = dao.peca(id)?.let { Salvo(it.id, json.decodeFromString<Peca>(it.json)) }
    suspend fun atualizarPeca(id: Long, p: Peca) = dao.atualizarPeca(id, json.encodeToString(Peca.serializer(), p))
    suspend fun limparPecas() = dao.limparPecas()

    // Backup
    suspend fun exportar(criadoEm: String): String {
        val emissores = dao.emissoresAgora().map { ItemBackup(it.id, json.decodeFromString<DadosEmissor>(it.json), it.padrao) }
        val recibos = dao.recibosAgora().map { ItemBackup(it.id, json.decodeFromString<Recibo>(it.json)) }
        val orcamentos = dao.orcamentosAgora().map { ItemBackup(it.id, json.decodeFromString<Orcamento>(it.json)) }
        val nomesImagens = buildSet {
            emissores.forEach { e -> e.dados.logo?.let(::add); e.dados.assinatura?.let(::add) }
            orcamentos.forEach { o -> o.dados.emissor.logo?.let(::add); o.dados.emissor.assinatura?.let(::add) }
            recibos.forEach { r ->
                r.dados.emissor.logo?.let(::add); r.dados.assinaturaRecebedor?.let(::add); r.dados.assinaturaPagador?.let(::add)
            }
        }
        val b = Backup(
            criadoEm = criadoEm,
            emissores = emissores,
            clientes = dao.clientesAgora().map { ItemBackup(it.id, json.decodeFromString<DadosCliente>(it.json)) },
            orcamentos = orcamentos,
            recibos = recibos,
            perfis = dao.perfisAgora().map { ItemBackup(it.id, json.decodeFromString<PerfilCustomizado>(it.json)) },
            pecas = dao.pecasAgora().map { json.decodeFromString<Peca>(it.json) },
            imagens = nomesImagens.mapNotNull { n -> imagens.bytes(n)?.let { n to Base64.encodeToString(it, Base64.NO_WRAP) } }.toMap(),
        )
        return json.encodeToString(Backup.serializer(), b)
    }

    /** Substitui todos os dados pelos do arquivo. Devolve o resumo do que entrou ou lança erro com a mensagem. */
    suspend fun importar(texto: String): Backup {
        val b = try {
            json.decodeFromString(Backup.serializer(), texto)
        } catch (e: Exception) {
            throw IllegalArgumentException("O arquivo não é um backup do Faz Tudo.")
        }
        if (b.app != "FazTudo") throw IllegalArgumentException("O arquivo não é um backup do Faz Tudo.")
        b.imagens.forEach { (nome, dados) -> imagens.gravarBytes(nome, Base64.decode(dados, Base64.DEFAULT)) }
        var ordem = 0L
        dao.substituirTudo(
            b.emissores.map { EmissorEntidade(it.id, it.padrao, it.dados.nomeExibido, json.encodeToString(DadosEmissor.serializer(), it.dados)) },
            b.clientes.map { ClienteEntidade(it.id, it.dados.nome, json.encodeToString(DadosCliente.serializer(), it.dados)) },
            b.orcamentos.map {
                val o = it.dados
                OrcamentoEntidade(it.id, o.emissorId, o.numero, o.cliente.nome, o.emissao, o.total,
                    busca(o.numero.toString(), o.cliente.nome, o.emissor.nomeExibido, o.resumoItens(50)), System.currentTimeMillis(),
                    json.encodeToString(Orcamento.serializer(), o))
            },
            b.recibos.map {
                val r = it.dados
                ReciboEntidade(it.id, r.emissorId, r.numero, r.pagador.nome, r.dataEmissao, r.valor,
                    busca(r.numero.toString(), r.pagador.nome, r.emissor.nomeExibido, r.referente), System.currentTimeMillis(),
                    json.encodeToString(Recibo.serializer(), r))
            },
            b.perfis.map { PerfilEntidade(it.id, it.dados.nome, json.encodeToString(PerfilCustomizado.serializer(), it.dados)) },
            b.pecas.map { PecaEntidade(0, ++ordem, json.encodeToString(Peca.serializer(), it)) },
        )
        return b
    }
}
