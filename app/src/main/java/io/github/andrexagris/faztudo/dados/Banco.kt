package io.github.andrexagris.faztudo.dados

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/*
 * Cada registro guarda o documento inteiro em JSON (coluna json) e, ao lado, as colunas usadas nas listas e buscas.
 * Assim o backup é só juntar os JSON, e campos novos não pedem migração.
 */

@Entity(tableName = "emissores")
data class EmissorEntidade(@PrimaryKey(autoGenerate = true) val id: Long = 0, val padrao: Boolean, val nome: String, val json: String)

@Entity(tableName = "clientes")
data class ClienteEntidade(@PrimaryKey(autoGenerate = true) val id: Long = 0, val nome: String, val json: String)

@Entity(tableName = "orcamentos")
data class OrcamentoEntidade(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val emissorId: Long?,
    val numero: Int,
    val cliente: String,
    val emissao: Long,
    val total: Long,
    val busca: String,
    val atualizado: Long,
    val json: String,
)

@Entity(tableName = "recibos")
data class ReciboEntidade(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val emissorId: Long?,
    val numero: Int,
    val pagador: String,
    val data: Long,
    val valor: Long,
    val busca: String,
    val atualizado: Long,
    val json: String,
)

@Entity(tableName = "perfis")
data class PerfilEntidade(@PrimaryKey(autoGenerate = true) val id: Long = 0, val nome: String, val json: String)

@Entity(tableName = "pecas")
data class PecaEntidade(@PrimaryKey(autoGenerate = true) val id: Long = 0, val ordem: Long, val json: String)

@Dao
interface Acesso {
    @Query("SELECT * FROM emissores ORDER BY padrao DESC, nome COLLATE NOCASE") fun emissores(): Flow<List<EmissorEntidade>>
    @Query("SELECT * FROM emissores ORDER BY padrao DESC, nome COLLATE NOCASE") suspend fun emissoresAgora(): List<EmissorEntidade>
    @Query("SELECT * FROM emissores WHERE id = :id") suspend fun emissor(id: Long): EmissorEntidade?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun salvarEmissor(e: EmissorEntidade): Long
    @Query("UPDATE emissores SET padrao = 0 WHERE id != :id") suspend fun tirarPadrao(id: Long)
    @Query("DELETE FROM emissores WHERE id = :id") suspend fun excluirEmissor(id: Long)

    @Query("SELECT * FROM clientes ORDER BY nome COLLATE NOCASE") fun clientes(): Flow<List<ClienteEntidade>>
    @Query("SELECT * FROM clientes ORDER BY nome COLLATE NOCASE") suspend fun clientesAgora(): List<ClienteEntidade>
    @Query("SELECT * FROM clientes WHERE id = :id") suspend fun cliente(id: Long): ClienteEntidade?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun salvarCliente(c: ClienteEntidade): Long
    @Query("DELETE FROM clientes WHERE id = :id") suspend fun excluirCliente(id: Long)

    @Query("SELECT * FROM orcamentos ORDER BY emissao DESC, numero DESC") fun orcamentos(): Flow<List<OrcamentoEntidade>>
    @Query("SELECT * FROM orcamentos") suspend fun orcamentosAgora(): List<OrcamentoEntidade>
    @Query("SELECT * FROM orcamentos WHERE id = :id") suspend fun orcamento(id: Long): OrcamentoEntidade?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun salvarOrcamento(o: OrcamentoEntidade): Long
    @Query("DELETE FROM orcamentos WHERE id = :id") suspend fun excluirOrcamento(id: Long)
    @Query("SELECT MAX(numero) FROM orcamentos WHERE emissorId IS :emissorId") suspend fun maiorNumeroOrcamento(emissorId: Long?): Int?

    @Query("SELECT * FROM recibos ORDER BY data DESC, numero DESC") fun recibos(): Flow<List<ReciboEntidade>>
    @Query("SELECT * FROM recibos") suspend fun recibosAgora(): List<ReciboEntidade>
    @Query("SELECT * FROM recibos WHERE id = :id") suspend fun recibo(id: Long): ReciboEntidade?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun salvarRecibo(r: ReciboEntidade): Long
    @Query("DELETE FROM recibos WHERE id = :id") suspend fun excluirRecibo(id: Long)
    @Query("SELECT MAX(numero) FROM recibos WHERE emissorId IS :emissorId") suspend fun maiorNumeroRecibo(emissorId: Long?): Int?

    @Query("SELECT * FROM perfis ORDER BY nome COLLATE NOCASE") fun perfis(): Flow<List<PerfilEntidade>>
    @Query("SELECT * FROM perfis") suspend fun perfisAgora(): List<PerfilEntidade>
    @Query("SELECT * FROM perfis WHERE id = :id") suspend fun perfil(id: Long): PerfilEntidade?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun salvarPerfil(p: PerfilEntidade): Long
    @Query("DELETE FROM perfis WHERE id = :id") suspend fun excluirPerfil(id: Long)

    @Query("SELECT * FROM pecas ORDER BY ordem") fun pecas(): Flow<List<PecaEntidade>>
    @Query("SELECT * FROM pecas ORDER BY ordem") suspend fun pecasAgora(): List<PecaEntidade>
    @Insert suspend fun inserirPeca(p: PecaEntidade): Long
    @Query("DELETE FROM pecas WHERE id = :id") suspend fun excluirPeca(id: Long)
    @Query("SELECT * FROM pecas WHERE id = :id") suspend fun peca(id: Long): PecaEntidade?
    @Query("UPDATE pecas SET json = :json WHERE id = :id") suspend fun atualizarPeca(id: Long, json: String)
    @Query("DELETE FROM pecas") suspend fun limparPecas()
    @Query("SELECT COALESCE(MAX(ordem), 0) FROM pecas") suspend fun maiorOrdem(): Long

    @Query("DELETE FROM emissores") suspend fun apagarEmissores()
    @Query("DELETE FROM clientes") suspend fun apagarClientes()
    @Query("DELETE FROM orcamentos") suspend fun apagarOrcamentos()
    @Query("DELETE FROM recibos") suspend fun apagarRecibos()
    @Query("DELETE FROM perfis") suspend fun apagarPerfis()

    @Transaction
    suspend fun substituirTudo(
        emissores: List<EmissorEntidade>, clientes: List<ClienteEntidade>, orcamentos: List<OrcamentoEntidade>,
        recibos: List<ReciboEntidade>, perfis: List<PerfilEntidade>, pecas: List<PecaEntidade>,
    ) {
        apagarEmissores(); apagarClientes(); apagarOrcamentos(); apagarRecibos(); apagarPerfis(); limparPecas()
        emissores.forEach { salvarEmissor(it) }
        clientes.forEach { salvarCliente(it) }
        orcamentos.forEach { salvarOrcamento(it) }
        recibos.forEach { salvarRecibo(it) }
        perfis.forEach { salvarPerfil(it) }
        pecas.forEach { inserirPeca(it) }
    }
}

@Database(
    entities = [EmissorEntidade::class, ClienteEntidade::class, OrcamentoEntidade::class, ReciboEntidade::class, PerfilEntidade::class, PecaEntidade::class],
    version = 1,
)
abstract class Banco : RoomDatabase() {
    abstract fun dao(): Acesso

    companion object {
        fun abrir(contexto: Context): Banco = Room.databaseBuilder(contexto, Banco::class.java, "faztudo.db").build()
    }
}
