package io.github.andrexagris.faztudo.dados

import android.util.Base64
import io.github.andrexagris.faztudo.logica.DadosCliente
import io.github.andrexagris.faztudo.logica.DadosEmissor
import io.github.andrexagris.faztudo.logica.ItemCatalogo
import io.github.andrexagris.faztudo.logica.Orcamento
import io.github.andrexagris.faztudo.logica.OrdemServico
import io.github.andrexagris.faztudo.logica.Peca
import io.github.andrexagris.faztudo.logica.PerfilCustomizado
import io.github.andrexagris.faztudo.logica.Recibo
import io.github.andrexagris.faztudo.logica.StatusOrcamento
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class Salvo<T>(val id: Long, val dados: T)
data class EmissorSalvo(val id: Long, val padrao: Boolean, val dados: DadosEmissor)

/** Linha das listas de orçamentos e recibos. */
data class ResumoDocumento(val id: Long, val numero: Int, val nome: String, val data: Long, val valor: Long, val busca: String, val status: StatusOrcamento? = null)

/** Linha da lista de ordens de serviço. */
data class ResumoOrdem(val id: Long, val numero: Int, val cliente: String, val data: Long, val andamento: String, val busca: String)

/**
 * Conteúdo do backup. Versão 1 (até a 0.2.1): um JSON só, com as imagens em base64 dentro. Versão 2: um ZIP com este JSON
 * (dados.json) e as imagens em arquivos, para não carregar todas as fotos na memória. As duas abrem.
 */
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
    /** Só na versão 1: nome do arquivo e PNG em base64. */
    val imagens: Map<String, String> = emptyMap(),
    val catalogo: List<ItemBackup<ItemCatalogo>> = emptyList(),
    val ordens: List<ItemBackup<OrdemServico>> = emptyList(),
)

@Serializable
data class ItemBackup<T>(val id: Long, val dados: T, val padrao: Boolean = false)

class Repositorio(private val dao: Acesso, val imagens: Imagens) {
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; coerceInputValues = true }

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
    val orcamentos: Flow<List<ResumoDocumento>> = dao.orcamentos().map { l -> l.map { ResumoDocumento(it.id, it.numero, it.cliente, it.emissao, it.total, it.busca, StatusOrcamento.deId(it.status)) } }
    suspend fun orcamento(id: Long): Orcamento? = dao.orcamento(id)?.let { json.decodeFromString(it.json) }
    private fun entidade(id: Long, o: Orcamento) = OrcamentoEntidade(
        id, o.emissorId, o.numero, o.cliente.nome, o.emissao, o.total,
        busca(o.numero.toString(), o.cliente.nome, o.emissor.nomeExibido, o.resumoItens(50)), System.currentTimeMillis(),
        json.encodeToString(Orcamento.serializer(), o), o.status.id,
    )
    suspend fun salvarOrcamento(id: Long?, o: Orcamento): Long = dao.salvarOrcamento(entidade(id ?: 0, o))
    suspend fun mudarStatus(id: Long, status: StatusOrcamento) { orcamento(id)?.let { salvarOrcamento(id, it.copy(status = status)) } }
    suspend fun excluirOrcamento(id: Long) = dao.excluirOrcamento(id)
    suspend fun proximoNumeroOrcamento(emissorId: Long?) = (dao.maiorNumeroOrcamento(emissorId) ?: 0) + 1

    // Recibos
    val recibos: Flow<List<ResumoDocumento>> = dao.recibos().map { l -> l.map { ResumoDocumento(it.id, it.numero, it.pagador, it.data, it.valor, it.busca) } }
    suspend fun recibo(id: Long): Recibo? = dao.recibo(id)?.let { json.decodeFromString(it.json) }
    private fun entidade(id: Long, r: Recibo) = ReciboEntidade(
        id, r.emissorId, r.numero, r.pagador.nome, r.dataEmissao, r.valor,
        busca(r.numero.toString(), r.pagador.nome, r.emissor.nomeExibido, r.referente), System.currentTimeMillis(),
        json.encodeToString(Recibo.serializer(), r),
    )
    suspend fun salvarRecibo(id: Long?, r: Recibo): Long = dao.salvarRecibo(entidade(id ?: 0, r))
    suspend fun excluirRecibo(id: Long) = dao.excluirRecibo(id)
    suspend fun proximoNumeroRecibo(emissorId: Long?) = (dao.maiorNumeroRecibo(emissorId) ?: 0) + 1

    // Ordens de serviço
    val ordens: Flow<List<ResumoOrdem>> = dao.ordens().map { l -> l.map { ResumoOrdem(it.id, it.numero, it.cliente, it.data, it.andamento, it.busca) } }
    suspend fun ordem(id: Long): OrdemServico? = dao.ordem(id)?.let { json.decodeFromString(it.json) }
    private fun entidade(id: Long, o: OrdemServico) = OrdemEntidade(
        id, o.emissorId, o.numero, o.cliente.nome, o.abertura, o.andamento,
        busca(o.numero.toString(), o.cliente.nome, o.emissor.nomeExibido, o.servico), System.currentTimeMillis(),
        json.encodeToString(OrdemServico.serializer(), o),
    )
    suspend fun salvarOrdem(id: Long?, o: OrdemServico): Long = dao.salvarOrdem(entidade(id ?: 0, o))
    suspend fun excluirOrdem(id: Long) = dao.excluirOrdem(id)
    suspend fun proximoNumeroOrdem(emissorId: Long?) = (dao.maiorNumeroOrdem(emissorId) ?: 0) + 1

    // Catálogo de itens e serviços
    val catalogo: Flow<List<Salvo<ItemCatalogo>>> = dao.catalogo().map { l -> l.map { Salvo(it.id, json.decodeFromString<ItemCatalogo>(it.json)) } }
    suspend fun itemCatalogo(id: Long) = dao.itemCatalogo(id)?.let { Salvo(it.id, json.decodeFromString<ItemCatalogo>(it.json)) }
    private fun entidade(id: Long, c: ItemCatalogo) = CatalogoEntidade(id, c.descricao, json.encodeToString(ItemCatalogo.serializer(), c))
    suspend fun salvarCatalogo(id: Long?, c: ItemCatalogo): Long = dao.salvarCatalogo(entidade(id ?: 0, c))
    suspend fun excluirCatalogo(id: Long) = dao.excluirCatalogo(id)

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
    private suspend fun reunir(criadoEm: String) = Backup(
        versao = VERSAO_BACKUP, criadoEm = criadoEm,
        emissores = dao.emissoresAgora().map { ItemBackup(it.id, json.decodeFromString<DadosEmissor>(it.json), it.padrao) },
        clientes = dao.clientesAgora().map { ItemBackup(it.id, json.decodeFromString<DadosCliente>(it.json)) },
        orcamentos = dao.orcamentosAgora().map { ItemBackup(it.id, json.decodeFromString<Orcamento>(it.json)) },
        recibos = dao.recibosAgora().map { ItemBackup(it.id, json.decodeFromString<Recibo>(it.json)) },
        perfis = dao.perfisAgora().map { ItemBackup(it.id, json.decodeFromString<PerfilCustomizado>(it.json)) },
        pecas = dao.pecasAgora().map { json.decodeFromString<Peca>(it.json) },
        catalogo = dao.catalogoAgora().map { ItemBackup(it.id, json.decodeFromString<ItemCatalogo>(it.json)) },
        ordens = dao.ordensAgora().map { ItemBackup(it.id, json.decodeFromString<OrdemServico>(it.json)) },
    )

    /** Grava o backup (ZIP) em [saida], uma imagem por vez. */
    suspend fun exportar(saida: OutputStream, criadoEm: String) = withContext(Dispatchers.IO) {
        val b = reunir(criadoEm)
        ZipOutputStream(saida.buffered()).use { zip ->
            zip.putNextEntry(ZipEntry(ENTRADA_DADOS))
            zip.write(json.encodeToString(Backup.serializer(), b).toByteArray())
            zip.closeEntry()
            for (nome in b.imagensUsadas()) {
                val f = imagens.arquivo(nome).takeIf { it.isFile } ?: continue
                zip.putNextEntry(ZipEntry(PASTA_IMAGENS + nome))
                f.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    /**
     * Substitui todos os dados pelos do arquivo (ZIP da versão 2 ou JSON da 1). Devolve o que entrou ou lança
     * [IllegalArgumentException] com a mensagem. Nenhum dado do aparelho muda antes de o arquivo inteiro ser lido e aceito.
     */
    suspend fun importar(entrada: InputStream): Backup = withContext(Dispatchers.IO) {
        val chegando = File(imagens.pasta.parentFile, "imagens-chegando").apply { deleteRecursively(); mkdirs() }
        try {
            val b = lerBackup(entrada.buffered(), chegando)
            // As imagens primeiro: sobrando, não atrapalham; faltando, o documento ficaria sem elas.
            chegando.listFiles()?.forEach { f -> f.copyTo(imagens.arquivo(f.name), overwrite = true) }
            dao.substituirTudo(
                b.emissores.map { EmissorEntidade(it.id, it.padrao, it.dados.nomeExibido, json.encodeToString(DadosEmissor.serializer(), it.dados)) },
                b.clientes.map { ClienteEntidade(it.id, it.dados.nome, json.encodeToString(DadosCliente.serializer(), it.dados)) },
                b.orcamentos.map { entidade(it.id, it.dados) },
                b.recibos.map { entidade(it.id, it.dados) },
                b.perfis.map { PerfilEntidade(it.id, it.dados.nome, json.encodeToString(PerfilCustomizado.serializer(), it.dados)) },
                b.pecas.mapIndexed { i, p -> PecaEntidade(0, i + 1L, json.encodeToString(Peca.serializer(), p)) },
                b.catalogo.map { entidade(it.id, it.dados) },
                b.ordens.map { entidade(it.id, it.dados) },
            )
            b
        } finally {
            chegando.deleteRecursively()
        }
    }

    private fun lerBackup(entrada: BufferedInputStream, imagensEm: File): Backup {
        entrada.mark(4)
        val zip = entrada.read() == 'P'.code && entrada.read() == 'K'.code
        entrada.reset()
        val b = try {
            if (zip) lerZip(entrada, imagensEm) else json.decodeFromString(Backup.serializer(), entrada.readBytes().decodeToString())
        } catch (e: Exception) {
            throw IllegalArgumentException(ARQUIVO_INVALIDO, e)
        } catch (e: OutOfMemoryError) {
            throw IllegalArgumentException("O arquivo é grande demais para este aparelho.", e)
        }
        if (b == null || b.app != "FazTudo") throw IllegalArgumentException(ARQUIVO_INVALIDO)
        if (b.versao > VERSAO_BACKUP) throw IllegalArgumentException("Este backup é de uma versão mais nova do Faz Tudo. Atualize o app para abrir.")
        for ((nome, dados) in b.imagens) if (Imagens.nomeValido(nome)) {
            val bytes = try { Base64.decode(dados, Base64.DEFAULT) } catch (e: IllegalArgumentException) { throw IllegalArgumentException(ARQUIVO_INVALIDO, e) }
            File(imagensEm, nome).writeBytes(bytes)
        }
        return b
    }

    private fun lerZip(entrada: InputStream, imagensEm: File): Backup? {
        var b: Backup? = null
        ZipInputStream(entrada).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                val nome = e.name.removePrefix(PASTA_IMAGENS)
                if (e.name == ENTRADA_DADOS) b = json.decodeFromString(Backup.serializer(), zip.readBytes().decodeToString())
                else if (e.name.startsWith(PASTA_IMAGENS) && Imagens.nomeValido(nome)) File(imagensEm, nome).outputStream().use { zip.copyTo(it) }
            }
        }
        return b
    }

    /** Apaga do aparelho as imagens que ficaram sem documento. */
    suspend fun limparImagens() = withContext(Dispatchers.IO) { imagens.limparSemUso(reunir("").imagensUsadas()) }

    private companion object {
        const val VERSAO_BACKUP = 2
        const val ENTRADA_DADOS = "dados.json"
        const val PASTA_IMAGENS = "imagens/"
        const val ARQUIVO_INVALIDO = "O arquivo não é um backup do Faz Tudo ou está incompleto."
    }
}

/** Todas as imagens citadas nos documentos e cadastros. */
fun Backup.imagensUsadas(): Set<String> = buildSet {
    fun doEmissor(e: DadosEmissor) { e.logo?.let(::add); e.assinatura?.let(::add) }
    emissores.forEach { doEmissor(it.dados) }
    orcamentos.forEach { o -> doEmissor(o.dados.emissor); o.dados.fotos.forEach { add(it.arquivo) } }
    recibos.forEach { r -> doEmissor(r.dados.emissor); r.dados.assinaturaRecebedor?.let(::add); r.dados.assinaturaPagador?.let(::add) }
    ordens.forEach { o -> doEmissor(o.dados.emissor); o.dados.assinaturaResponsavel?.let(::add); o.dados.assinaturaCliente?.let(::add) }
}
