package io.github.andrexagris.faztudo.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import io.github.andrexagris.faztudo.FazTudoApp
import io.github.andrexagris.faztudo.pdf.DesenhoAndroid
import io.github.andrexagris.faztudo.pdf.Medidor
import io.github.andrexagris.faztudo.pdf.Pagina
import java.io.File
import java.io.OutputStream
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

@Composable
fun app(): FazTudoApp = LocalContext.current.applicationContext as FazTudoApp

fun hoje(): Long = LocalDate.now().toEpochDay()

/** Nome de arquivo sem caracteres problemáticos. */
fun nomeArquivo(t: String) = t.replace(Regex("[^A-Za-z0-9À-ú _.-]"), "").trim().replace(' ', '-').ifBlank { "documento" }

/** O Android derruba o app se o estado guardado passar de 1 MB; um documento desse tamanho não é guardado. */
private const val MAX_RASCUNHO = 100_000

/** Guarda um rascunho de documento em JSON, para ele voltar igual quando o Android fecha o app e a pessoa volta. */
fun <T : Any> guardarEmJson(tipo: KSerializer<T>): Saver<T?, String> {
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    return Saver({ v -> v?.let { json.encodeToString(tipo, it) }?.takeIf { it.length <= MAX_RASCUNHO } }, { json.decodeFromString(tipo, it) })
}

/**
 * Monta o PDF com o medidor do Android, grava no cache e abre a folha de compartilhar. O trabalho pesado fica fora da
 * linha da tela. Devolve false se der erro.
 */
suspend fun compartilharPdf(contexto: Context, nome: String, montar: (Medidor) -> List<Pagina>): Boolean = try {
    val arquivo = withContext(Dispatchers.IO) {
        val app = contexto.applicationContext as FazTudoApp
        val desenho = DesenhoAndroid(app.repositorio.imagens.pasta)
        val paginas = montar(desenho)
        arquivoParaCompartilhar(contexto, nomeArquivo(nome) + ".pdf") { desenho.gravar(paginas, it) }
    }
    compartilharArquivo(contexto, nome, arquivo, "application/pdf")
    true
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    false
} catch (e: OutOfMemoryError) {
    false
}

/** Compartilha uma imagem PNG, com um texto junto. Devolve false se der erro. */
suspend fun compartilharImagem(contexto: Context, nome: String, imagem: Bitmap, texto: String): Boolean = try {
    val arquivo = withContext(Dispatchers.IO) {
        arquivoParaCompartilhar(contexto, nomeArquivo(nome) + ".png") { imagem.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    compartilharArquivo(contexto, nome, arquivo, "image/png", texto)
    true
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    false
}

private fun arquivoParaCompartilhar(contexto: Context, nome: String, gravar: (OutputStream) -> Unit): File {
    val pasta = File(contexto.cacheDir, "compartilhar").apply { mkdirs() }
    pasta.listFiles()?.forEach { it.delete() }
    return File(pasta, nome).also { f -> f.outputStream().use(gravar) }
}

private fun compartilharArquivo(contexto: Context, titulo: String, arquivo: File, tipo: String, texto: String? = null) {
    val uri = FileProvider.getUriForFile(contexto, contexto.packageName + ".arquivos", arquivo)
    val envio = Intent(Intent.ACTION_SEND).apply {
        type = tipo
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, titulo)
        if (texto != null) putExtra(Intent.EXTRA_TEXT, texto)
        clipData = ClipData.newRawUri(titulo, uri) // deixa a folha de compartilhar mostrar a prévia
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    contexto.startActivity(Intent.createChooser(envio, "Compartilhar $titulo").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

fun copiar(contexto: Context, rotulo: String, texto: String) {
    contexto.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(rotulo, texto))
}

fun compartilharTexto(contexto: Context, titulo: String, texto: String) {
    val envio = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, titulo)
        putExtra(Intent.EXTRA_TEXT, texto)
    }
    try {
        contexto.startActivity(Intent.createChooser(envio, titulo).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
    }
}
