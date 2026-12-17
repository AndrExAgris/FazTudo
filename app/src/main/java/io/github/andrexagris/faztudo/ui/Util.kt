package io.github.andrexagris.faztudo.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import io.github.andrexagris.faztudo.FazTudoApp
import io.github.andrexagris.faztudo.pdf.DesenhoAndroid
import io.github.andrexagris.faztudo.pdf.Medidor
import io.github.andrexagris.faztudo.pdf.Pagina
import java.io.File
import java.time.LocalDate

@Composable
fun app(): FazTudoApp = LocalContext.current.applicationContext as FazTudoApp

fun hoje(): Long = LocalDate.now().toEpochDay()

/** Nome de arquivo sem caracteres problemáticos. */
fun nomeArquivo(t: String) = t.replace(Regex("[^A-Za-z0-9À-ú _.-]"), "").trim().replace(' ', '-').ifBlank { "documento" }

/**
 * Monta o PDF com o medidor do Android, grava no cache e abre a folha de compartilhar.
 * Devolve false se der erro.
 */
fun compartilharPdf(contexto: Context, nome: String, montar: (Medidor) -> List<Pagina>): Boolean = try {
    val app = contexto.applicationContext as FazTudoApp
    val desenho = DesenhoAndroid(app.repositorio.imagens.pasta)
    val paginas = montar(desenho)
    val pasta = File(contexto.cacheDir, "compartilhar").apply { mkdirs() }
    pasta.listFiles()?.forEach { it.delete() }
    val arquivo = File(pasta, nomeArquivo(nome) + ".pdf")
    arquivo.outputStream().use { desenho.gravar(paginas, it) }
    val uri = FileProvider.getUriForFile(contexto, contexto.packageName + ".arquivos", arquivo)
    val envio = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, nome)
        clipData = ClipData.newRawUri(nome, uri) // deixa a folha de compartilhar mostrar a prévia
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    contexto.startActivity(Intent.createChooser(envio, "Compartilhar $nome").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (e: Exception) {
    false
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
