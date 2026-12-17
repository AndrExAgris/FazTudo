package io.github.andrexagris.faztudo.dados

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import java.io.File
import java.util.UUID

/** Logos e assinaturas: PNG na pasta files/imagens, referenciados pelo nome do arquivo. */
class Imagens(contexto: Context) {
    private val resolver = contexto.contentResolver
    val pasta: File = File(contexto.filesDir, "imagens").apply { mkdirs() }

    fun arquivo(nome: String) = File(pasta, nome)

    /** Lê uma imagem escolhida (PNG, JPG ou WebP), reduz para no máximo [lado] px e guarda em PNG. Devolve o nome ou null. */
    fun importar(uri: Uri, lado: Int = 800): String? = try {
        val bmp = if (Build.VERSION.SDK_INT >= 28) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { dec, info, _ ->
                val maior = maxOf(info.size.width, info.size.height)
                if (maior > lado) {
                    val f = lado.toFloat() / maior
                    dec.setTargetSize((info.size.width * f).toInt().coerceAtLeast(1), (info.size.height * f).toInt().coerceAtLeast(1))
                }
                dec.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }?.let { reduzir(it, lado) }
        }
        bmp?.let { salvar(it) }
    } catch (e: Exception) {
        null
    }

    fun salvar(bmp: Bitmap): String {
        val nome = "img-" + UUID.randomUUID().toString().take(12) + ".png"
        arquivo(nome).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return nome
    }

    fun carregar(nome: String?): Bitmap? = nome?.let { arquivo(it) }?.takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }

    fun bytes(nome: String): ByteArray? = arquivo(nome).takeIf { it.exists() }?.readBytes()

    fun gravarBytes(nome: String, dados: ByteArray) {
        if (nome.contains('/') || nome.contains("..")) return
        arquivo(nome).writeBytes(dados)
    }

    private fun reduzir(b: Bitmap, lado: Int): Bitmap {
        val maior = maxOf(b.width, b.height)
        if (maior <= lado) return b
        val f = lado.toFloat() / maior
        return Bitmap.createScaledBitmap(b, (b.width * f).toInt().coerceAtLeast(1), (b.height * f).toInt().coerceAtLeast(1), true)
    }
}
