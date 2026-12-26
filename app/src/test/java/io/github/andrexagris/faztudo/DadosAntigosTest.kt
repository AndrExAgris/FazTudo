package io.github.andrexagris.faztudo

import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import io.github.andrexagris.faztudo.dados.Backup
import io.github.andrexagris.faztudo.dados.Repositorio
import io.github.andrexagris.faztudo.logica.Categoria
import io.github.andrexagris.faztudo.logica.DadosCliente
import io.github.andrexagris.faztudo.logica.Etapa
import io.github.andrexagris.faztudo.logica.Foto
import io.github.andrexagris.faztudo.logica.Item
import io.github.andrexagris.faztudo.logica.ItemCatalogo
import io.github.andrexagris.faztudo.logica.Orcamento
import io.github.andrexagris.faztudo.logica.OrdemServico
import io.github.andrexagris.faztudo.logica.StatusOrcamento
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * O que a versão 0.2.1 gravou precisa continuar abrindo. O backup-v0.2.1.json foi escrito pelo código da própria 0.2.1
 * (tag v0.2.1), e o banco antigo é montado com o esquema 1 exportado pelo Room.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DadosAntigosTest {
    private val app get() = RuntimeEnvironment.getApplication() as FazTudoApp
    private val antigo = javaClass.getResource("/backup-v0.2.1.json")!!.readText()

    private fun bancoAntigo() {
        val esquema = Json.parseToJsonElement(File("schemas/io.github.andrexagris.faztudo.dados.Banco/1.json").readText()).jsonObject["database"]!!.jsonObject
        val arquivo = app.getDatabasePath("faztudo.db").apply { parentFile!!.mkdirs() }
        val dados = Json.parseToJsonElement(antigo).jsonObject
        SQLiteDatabase.openOrCreateDatabase(arquivo, null).use { db ->
            for (e in esquema["entities"]!!.jsonArray) {
                val tabela = e.jsonObject["tableName"]!!.jsonPrimitive.content
                db.execSQL(e.jsonObject["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", tabela))
            }
            esquema["setupQueries"]!!.jsonArray.forEach { db.execSQL(it.jsonPrimitive.content) }
            fun itens(nome: String) = dados[nome]!!.jsonArray.map { it.jsonObject }
            fun JsonElement.campo(vararg nomes: String): String = nomes.fold(this) { x, n -> x.jsonObject[n]!! }.jsonPrimitive.content
            for (i in itens("emissores")) db.execSQL("INSERT INTO emissores VALUES(?,?,?,?)", arrayOf<Any?>(i.campo("id"), if (i.campo("padrao") == "true") 1 else 0, "x", i["dados"].toString()))
            for (i in itens("clientes")) db.execSQL("INSERT INTO clientes VALUES(?,?,?)", arrayOf<Any?>(i.campo("id"), i.campo("dados", "nome"), i["dados"].toString()))
            for (i in itens("orcamentos")) db.execSQL("INSERT INTO orcamentos VALUES(?,?,?,?,?,?,?,?,?)", arrayOf<Any?>(i.campo("id"), 3, 7, "Maria Souza", 20804, 134100, "7 maria souza", 1, i["dados"].toString()))
            for (i in itens("recibos")) db.execSQL("INSERT INTO recibos VALUES(?,?,?,?,?,?,?,?,?)", arrayOf<Any?>(i.campo("id"), 3, 4, "Maria Souza", 20821, 134100, "4 maria souza", 1, i["dados"].toString()))
            for (i in itens("perfis")) db.execSQL("INSERT INTO perfis VALUES(?,?,?)", arrayOf<Any?>(i.campo("id"), "Trilho", i["dados"].toString()))
            dados["pecas"]!!.jsonArray.forEachIndexed { n, p -> db.execSQL("INSERT INTO pecas VALUES(?,?,?)", arrayOf<Any?>(n + 1, n, p.toString())) }
            db.version = 1
        }
    }

    private fun conferir(r: Repositorio) = runBlocking {
        val lista = r.orcamentos.first().single()
        assertEquals(listOf<Any?>(9L, 7, "Maria Souza", 134100L, StatusOrcamento.Rascunho), listOf(lista.id, lista.numero, lista.nome, lista.valor, lista.status))
        val o = r.orcamento(9)!!
        assertEquals(134100L, o.total)
        assertEquals(listOf("Fabricação", "Instalação"), o.categorias.map { it.nome })
        assertEquals("Pintura preta.", o.observacoes)
        assertTrue(o.fotos.isEmpty() && o.pagamentos().isEmpty() && o.itens.all { it.peso == null })
        assertEquals("img-pagador.png", r.recibo(8)!!.assinaturaPagador)
        assertEquals(134100L, r.recibo(8)!!.valor)
        assertEquals(listOf(3L), r.emissoresAgora().filter { it.padrao }.map { it.id })
        assertEquals("Maria Souza", r.cliente(2)!!.dados.nome)
        assertEquals(2, r.perfil(1)!!.dados.formas.size)
        val pecas = r.pecas.first().map { it.dados }
        assertEquals(listOf("i_w", "barra_redonda", "chapa", "customizado"), pecas.map { it.perfil })
        assertEquals(44.0, pecas[0].kgPorMetro, 0.0) // o peso já calculado não muda sozinho
        assertEquals("W 360 × 44,6", app.bitolas.bitola(io.github.andrexagris.faztudo.logica.Perfil.IW, "aco", pecas[0].bitola)?.nome)
        assertTrue(app.bitolas.medidas(pecas[0]).isNotEmpty())
        assertTrue(r.ordens.first().isEmpty() && r.catalogo.first().isEmpty())
    }

    @Test fun bancoDa021AbreComTudo() {
        bancoAntigo()
        conferir(app.repositorio)
        runBlocking {
            // E o que é novo funciona em cima dele.
            app.repositorio.mudarStatus(9, StatusOrcamento.Aprovado)
            assertEquals(StatusOrcamento.Aprovado, app.repositorio.orcamentos.first().single().status)
            assertEquals(8, app.repositorio.proximoNumeroOrcamento(3))
            app.repositorio.salvarOrdem(null, OrdemServico.deOrcamento(app.repositorio.orcamento(9)!!, 1, 0))
            app.repositorio.salvarCatalogo(null, ItemCatalogo("Pintura"))
        }
    }

    @Test fun backupDa021Restaura() {
        runBlocking { app.repositorio.importar(antigo.byteInputStream()) }
        conferir(app.repositorio)
        for (n in listOf("img-logo.png", "img-ass.png", "img-pagador.png")) assertTrue(n, app.repositorio.imagens.arquivo(n).length() > 50)
    }

    private fun exportar(): ByteArray = ByteArrayOutputStream().also { runBlocking { app.repositorio.exportar(it, "agora") } }.toByteArray()

    private suspend fun encher() {
        val r = app.repositorio
        r.imagens.arquivo("foto-1.jpg").writeBytes(ByteArray(3000) { it.toByte() })
        r.imagens.arquivo("img-ass.png").writeBytes(byteArrayOf(1, 2, 3))
        r.salvarOrcamento(null, Orcamento(cliente = DadosCliente("Ana"), numero = 1, categorias = listOf(Categoria(itens = listOf(Item("Grade", 2.0, "un", 5000, 12.5)))), status = StatusOrcamento.Enviado, fotos = listOf(Foto("foto-1.jpg", "Frente"))))
        r.salvarOrdem(null, OrdemServico(cliente = DadosCliente("Ana"), etapas = listOf(Etapa("Medir", true)), assinaturaCliente = "img-ass.png"))
        r.salvarCatalogo(null, ItemCatalogo("Pintura", "m²", 3500))
    }

    @Test fun backupNovoVaiEVolta() = runBlocking {
        encher()
        val r = app.repositorio
        val zip = exportar()
        val o = r.orcamento(1)
        r.excluirOrcamento(1); r.excluirOrdem(1); r.excluirCatalogo(1); r.imagens.arquivo("foto-1.jpg").delete()
        r.salvarCliente(null, DadosCliente("Some"))
        r.importar(ByteArrayInputStream(zip))
        assertEquals(o, r.orcamento(1))
        assertEquals(StatusOrcamento.Enviado, r.orcamentos.first().single().status)
        assertEquals("Todas as etapas feitas", r.ordens.first().single().andamento)
        assertEquals("Pintura", r.catalogo.first().single().dados.descricao)
        assertTrue(r.clientes.first().isEmpty())
        assertArrayEquals(ByteArray(3000) { it.toByte() }, r.imagens.arquivo("foto-1.jpg").readBytes())
    }

    @Test fun arquivoRuimNaoMudaNada() = runBlocking {
        encher()
        val r = app.repositorio
        val antes = r.json.encodeToString(Orcamento.serializer(), r.orcamento(1)!!)
        val bom = exportar()
        fun zip(vararg e: Pair<String, String>) = ByteArrayOutputStream().also { s -> ZipOutputStream(s).use { z -> e.forEach { (n, t) -> z.putNextEntry(ZipEntry(n)); z.write(t.toByteArray()); z.closeEntry() } } }.toByteArray()
        val ruins = mapOf(
            "vazio" to ByteArray(0), "texto" to "oi".toByteArray(), "json de outro app" to "{\"app\":\"Outro\"}".toByteArray(), "lista" to "[1]".toByteArray(),
            "pela metade" to bom.copyOf(bom.size / 3), "json cortado" to antigo.toByteArray().copyOf(1500), "zip sem dados" to zip("a.txt" to "x"), "zip de outro" to zip("dados.json" to "{}x"),
            "só PK" to "PK".toByteArray(), "imagem ruim" to antigo.replace("iVBOR", "%%%%%").toByteArray(), "foto" to ByteArray(5000) { (it * 7).toByte() },
        )
        for ((nome, b) in ruins) {
            val e = assertThrows(nome, IllegalArgumentException::class.java) { runBlocking { r.importar(ByteArrayInputStream(b)) } }
            assertTrue("$nome: ${e.message}", e.message!!.startsWith("O arquivo não é um backup"))
            assertEquals(nome, antes, r.json.encodeToString(Orcamento.serializer(), r.orcamento(1)!!))
        }
        val novo = assertThrows(IllegalArgumentException::class.java) { runBlocking { r.importar("{\"app\":\"FazTudo\",\"versao\":99}".byteInputStream()) } }
        assertTrue(novo.message!!, "versão mais nova" in novo.message!!)
        assertFalse(File(r.imagens.pasta.parentFile, "imagens-chegando").exists())
    }

    @Test fun nomeDeImagemComCaminhoEIgnorado() = runBlocking {
        val r = app.repositorio
        val b = Backup(versao = 1, imagens = mapOf("../fora.png" to "AAAA", "ok.png" to "AAAA"))
        r.importar(r.json.encodeToString(Backup.serializer(), b).byteInputStream())
        assertFalse(File(r.imagens.pasta.parentFile, "fora.png").exists())
        assertTrue(r.imagens.arquivo("ok.png").exists())
    }

    @Test fun limpezaSoApagaImagemVelhaESemUso() = runBlocking {
        encher()
        val r = app.repositorio
        val velho = System.currentTimeMillis() - 30L * 24 * 3600 * 1000
        val sobra = r.imagens.arquivo("foto-sobra.jpg").apply { writeText("x"); setLastModified(velho) }
        val recente = r.imagens.arquivo("foto-nova.jpg").apply { writeText("x") }
        r.imagens.arquivo("foto-1.jpg").setLastModified(velho); r.imagens.arquivo("img-ass.png").setLastModified(velho)
        r.limparImagens()
        assertFalse(sobra.exists())
        assertTrue(recente.exists() && r.imagens.arquivo("foto-1.jpg").exists() && r.imagens.arquivo("img-ass.png").exists())
        assertNotNull(r.orcamento(1))
    }

    @Test fun fotoDaCameraFicaPequenaEArquivoRuimNaoEntra() {
        val im = app.repositorio.imagens
        fun arquivo(nome: String, l: Int, a: Int, f: Bitmap.CompressFormat, fundo: Int) = File(app.cacheDir, nome).also { f2 ->
            val b = Bitmap.createBitmap(l, a, Bitmap.Config.ARGB_8888); b.eraseColor(fundo); f2.outputStream().use { b.compress(f, 95, it) }
        }
        val foto = im.arquivo(im.importarFoto(Uri.fromFile(arquivo("a.jpg", 4000, 3000, Bitmap.CompressFormat.JPEG, Color.BLUE)))!!)
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }.also { BitmapFactory.decodeFile(foto.path, it) }
        assertEquals(1600 to 1200, o.outWidth to o.outHeight)
        assertTrue(foto.length() < 500_000)
        // PNG transparente vira fundo branco, não preto.
        val png = im.arquivo(im.importarFoto(Uri.fromFile(arquivo("b.png", 100, 50, Bitmap.CompressFormat.PNG, Color.TRANSPARENT)))!!)
        assertTrue(Color.red(BitmapFactory.decodeFile(png.path).getPixel(50, 25)) > 250)
        val antes = im.pasta.list()!!.size
        assertEquals(null, im.importarFoto(Uri.fromFile(File(app.cacheDir, "c.jpg").apply { writeText("não é imagem") })))
        assertEquals(null, im.importarFoto(Uri.fromFile(File(app.cacheDir, "sumiu.jpg"))))
        assertEquals(antes, im.pasta.list()!!.size)
    }
}
