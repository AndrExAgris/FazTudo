package io.github.andrexagris.faztudo

import io.github.andrexagris.faztudo.pdf.CompactarPdf
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

/** O PDF de exemplo foi feito pelo Skia, a mesma biblioteca que grava o PdfDocument do Android. */
class CompactarPdfTest {
    private val original = javaClass.getResource("/fotos-skia.pdf")!!.readBytes()
    private val codificador = CompactarPdf.Codificador { rgb, largura, altura ->
        val img = BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB)
        for (i in 0 until largura * altura) img.setRGB(i % largura, i / largura, ((rgb[i * 3].toInt() and 255) shl 16) or ((rgb[i * 3 + 1].toInt() and 255) shl 8) or (rgb[i * 3 + 2].toInt() and 255))
        ByteArrayOutputStream().also { ImageIO.write(img, "jpg", it) }.toByteArray()
    }
    private fun texto(b: ByteArray) = String(b, Charsets.ISO_8859_1)

    @Test fun trocaAsFotosPorJpegEMantemOArquivoValido() {
        val novo = CompactarPdf.compactar(original, codificador)
        assertTrue("${original.size} para ${novo.size}", novo.size < original.size / 2)
        val t = texto(novo)
        // Cada posição da tabela aponta para o objeto certo.
        val xref = t.substringAfterLast("startxref\n").lines().first().toInt()
        val linhas = t.substring(xref).lines()
        assertEquals("xref", linhas[0])
        val n = linhas[1].split(' ')[1].toInt()
        for (i in 1 until n) if (linhas[2 + i].contains(" n")) assertTrue("objeto $i", t.startsWith("$i 0 obj", linhas[2 + i].take(10).toInt()))
        // E as fotos abrem.
        val fotos = Regex("/Filter /DCTDecode").findAll(t).toList()
        assertTrue(fotos.isNotEmpty())
        for (f in fotos) {
            val inicio = t.indexOf("stream\n", f.range.first) + 7
            val tamanho = Regex("/Length (\\d+)").find(t.substring(t.lastIndexOf(" 0 obj", f.range.first), inicio))!!.groupValues[1].toInt()
            assertEquals("\nendstream", t.substring(inicio + tamanho, inicio + tamanho + 10))
            assertTrue(ImageIO.read(ByteArrayInputStream(novo, inicio, tamanho)).width > 100)
        }
        System.getProperty("fotos").orEmpty().takeIf { it.isNotEmpty() }?.let { java.io.File(it).apply { mkdirs() }.resolve("compactado.pdf").writeBytes(novo) }
    }

    @Test fun naDuvidaDevolveOOriginal() {
        assertSame(original, CompactarPdf.compactar(original) { _, _, _ -> null })
        assertSame(original, CompactarPdf.compactar(original) { _, _, _ -> error("falhou") })
        assertSame(original, CompactarPdf.compactar(original) { _, _, _ -> throw OutOfMemoryError() })
        for (ruim in listOf(ByteArray(0), "não é pdf".toByteArray(), original.copyOf(original.size / 2), original.copyOf(original.size - 30))) assertArrayEquals(ruim, CompactarPdf.compactar(ruim, codificador))
    }
}
