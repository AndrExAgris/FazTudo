package io.github.andrexagris.faztudo.dados

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import java.io.File
import java.util.UUID

/** Logos e assinaturas (PNG) e fotos (JPEG) pasta files/imagens, referenciados pelo nome do arquivo. */
class Imagens(contexto: Context) {
    private val resolver = contexto.contentResolver
    val pasta: File = File(contexto.filesDir, "imagens").apply { mkdirs() }

    fun arquivo(nome: String) = File(pasta, nome)

    /** Lê uma imagem escolhida (PNG, JPG ou WebP), reduz para no máximo [lado] px e guarda em PNG. Devolve o nome ou null. */
    fun importar(uri: Uri, lado: Int = 800): String? = try {
        val bmp = if (Build.VERSION.SDK_INT >= 28) decodificar(uri, lado) else decodificarAntigo(uri, lado)
        bmp?.let { salvar(it) }
    } catch (e: Exception) {
        null
    } catch (e: OutOfMemoryError) {
        null
    }

    /**
     * Foto do orçamento: em pé (pela orientação da câmera), com no máximo [lado] px e em JPEG. Fica com algumas centenas
     * de KB, seja qual for o tamanho da original. Devolve o nome ou null se não der para abrir.
     */
    fun importarFoto(uri: Uri, lado: Int = 1600): String? = try {
        val bmp = if (Build.VERSION.SDK_INT >= 28) decodificar(uri, lado) else decodificarAntigo(uri, lado)
        bmp?.let { original ->
            // O JPEG não tem transparência: o fundo de um PNG vira branco.
            val plana = if (!original.hasAlpha()) original else Bitmap.createBitmap(original.width, original.height, Bitmap.Config.ARGB_8888).also {
                Canvas(it).apply { drawColor(Color.WHITE); drawBitmap(original, 0f, 0f, null) }
            }
            val nome = "foto-" + UUID.randomUUID().toString().take(12) + ".jpg"
            arquivo(nome).outputStream().use { plana.compress(Bitmap.CompressFormat.JPEG, 82, it) }
            nome
        }
    } catch (e: Exception) {
        null
    } catch (e: OutOfMemoryError) {
        null
    }

    @RequiresApi(28)
    private fun decodificar(uri: Uri, lado: Int): Bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { dec, info, _ ->
        val maior = maxOf(info.size.width, info.size.height)
        if (maior > lado) {
            val f = lado.toFloat() / maior
            dec.setTargetSize((info.size.width * f).toInt().coerceAtLeast(1), (info.size.height * f).toInt().coerceAtLeast(1))
        }
        dec.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    }

    /** Android 8: lê já reduzida e gira conforme a câmera gravou. */
    private fun decodificarAntigo(uri: Uri, lado: Int): Bitmap? {
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, limites) }
        val opcoes = BitmapFactory.Options().apply { inSampleSize = amostra(limites.outWidth, limites.outHeight, lado) }
        val lida = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opcoes) } ?: return null
        val reduzida = reduzir(lida, lado)
        val graus = resolver.openInputStream(uri)?.use {
            when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
        return if (graus == 0f) reduzida else Bitmap.createBitmap(reduzida, 0, 0, reduzida.width, reduzida.height, Matrix().apply { postRotate(graus) }, true)
    }

    fun salvar(bmp: Bitmap): String {
        val nome = "img-" + UUID.randomUUID().toString().take(12) + ".png"
        arquivo(nome).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return nome
    }


    /** Carrega com o lado maior perto de [lado] px, sem ler a imagem inteira para a memória. */
    fun miniatura(nome: String?, lado: Int): Bitmap? = nome?.let { arquivo(it) }?.takeIf { it.exists() }?.let { lerReduzida(it, lado) }

    /**
     * Apaga imagens que nenhum documento usa e que estão paradas há mais de uma semana. O prazo protege uma edição que
     * ainda não foi salva.
     */
    fun limparSemUso(emUso: Set<String>, agora: Long = System.currentTimeMillis()) {
        pasta.listFiles()?.forEach { if (it.isFile && it.name !in emUso && agora - it.lastModified() > SEMANA_MS) it.delete() }
    }

    companion object {
        private const val SEMANA_MS = 7L * 24 * 60 * 60 * 1000

        /** Nome de imagem do app, sem pasta nem caminho: o backup vem de fora. */
        fun nomeValido(nome: String) = Regex("[A-Za-z0-9_-]{1,60}\\.(png|jpg)").matches(nome)

        /** Divisor (potência de 2) que ainda deixa o lado maior com pelo menos [lado] px. */
        fun amostra(largura: Int, altura: Int, lado: Int): Int {
            var n = 1
            while (maxOf(largura, altura) / (n * 2) >= lado) n *= 2
            return n
        }

        fun lerReduzida(arquivo: File, lado: Int): Bitmap? {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(arquivo.path, o)
            if (o.outWidth <= 0) return null
            return BitmapFactory.decodeFile(arquivo.path, BitmapFactory.Options().apply { inSampleSize = amostra(o.outWidth, o.outHeight, lado) })
        }
    }

    private fun reduzir(b: Bitmap, lado: Int): Bitmap {
        val maior = maxOf(b.width, b.height)
        if (maior <= lado) return b
        val f = lado.toFloat() / maior
        return Bitmap.createScaledBitmap(b, (b.width * f).toInt().coerceAtLeast(1), (b.height * f).toInt().coerceAtLeast(1), true)
    }
}
