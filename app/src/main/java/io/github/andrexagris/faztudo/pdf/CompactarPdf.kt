package io.github.andrexagris.faztudo.pdf

import java.io.ByteArrayOutputStream
import java.util.zip.Inflater

/**
 * O PdfDocument do Android grava toda foto sem perda, e um orçamento com poucas fotos passa de 10 MB. Aqui cada imagem
 * colorida e sem transparência do arquivo pronto é trocada pela mesma imagem em JPEG. Logos e assinaturas com
 * transparência ficam como estão. Qualquer coisa fora do esperado devolve o arquivo original, que é um PDF válido.
 */
object CompactarPdf {
    /** Recebe os pixels em RGB (3 bytes cada), a largura e a altura; devolve o JPEG ou null. */
    fun interface Codificador { fun jpeg(rgb: ByteArray, largura: Int, altura: Int): ByteArray? }

    fun compactar(pdf: ByteArray, codificador: Codificador): ByteArray = try {
        refazer(pdf, codificador)?.takeIf { it.size < pdf.size } ?: pdf
    } catch (e: Exception) {
        pdf
    } catch (e: OutOfMemoryError) {
        pdf
    }

    private class Trecho(val numero: Int, val inicio: Int, val fim: Int)

    private fun refazer(pdf: ByteArray, codificador: Codificador): ByteArray? {
        val inicioTabela = inteiroDepois(pdf, ultimo(pdf, "startxref"), "startxref") ?: return null
        val trailer = achar(pdf, "trailer", inicioTabela).takeIf { it > 0 } ?: return null
        val fimTrailer = achar(pdf, "startxref", trailer).takeIf { it > 0 } ?: return null
        val textoTrailer = latin(pdf, trailer, fimTrailer)
        if ("/Prev" in textoTrailer || "/Encrypt" in textoTrailer) return null

        // Tabela de referências com uma seção só: "xref", "0 N" e N linhas "posição geração n|f".
        val linhas = latin(pdf, inicioTabela, trailer).lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (linhas.firstOrNull() != "xref") return null
        val (primeiro, quantos) = linhas[1].split(' ').map { it.toInt() }
        if (primeiro != 0 || linhas.size != quantos + 2) return null
        val posicoes = (1 until quantos).mapNotNull { n ->
            val campos = linhas[n + 2].split(' ')
            if (campos[2] == "n") n to campos[0].toInt() else null
        }.sortedBy { it.second }
        if (posicoes.isEmpty()) return null
        val trechos = posicoes.mapIndexed { i, (n, p) -> Trecho(n, p, posicoes.getOrNull(i + 1)?.second ?: inicioTabela) }

        val saida = ByteArrayOutputStream(pdf.size / 2)
        saida.write(pdf, 0, trechos.first().inicio)
        val novas = IntArray(quantos)
        for (t in trechos) {
            novas[t.numero] = saida.size()
            val trocado = trocarImagem(pdf, t, codificador)
            if (trocado != null) saida.write(trocado) else saida.write(pdf, t.inicio, t.fim - t.inicio)
        }
        val tabela = saida.size()
        saida.write("xref\n0 $quantos\n0000000000 65535 f \n".latin())
        for (n in 1 until quantos) saida.write((if (novas[n] > 0) novas[n].toString().padStart(10, '0') + " 00000 n \n" else "0000000000 65535 f \n").latin())
        saida.write((textoTrailer.trimEnd() + "\nstartxref\n$tabela\n%%EOF\n").latin())
        return saida.toByteArray()
    }

    /** O objeto reescrito em JPEG, ou null para manter o original. */
    private fun trocarImagem(pdf: ByteArray, t: Trecho, codificador: Codificador): ByteArray? {
        val marca = achar(pdf, "stream", t.inicio, minOf(t.fim, t.inicio + 2000)).takeIf { it > 0 } ?: return null
        val dic = latin(pdf, t.inicio, marca)
        fun numero(chave: String) = Regex("/$chave\\s+(\\d+)(?!\\s+\\d+\\s+R)").find(dic)?.groupValues?.get(1)?.toInt()
        if (!Regex("/Subtype\\s*/Image\\b").containsMatchIn(dic) || "/SMask" in dic || "/DecodeParms" in dic) return null
        if (!Regex("/ColorSpace\\s*(/DeviceRGB|\\[\\s*/ICCBased)").containsMatchIn(dic) || numero("BitsPerComponent") != 8) return null
        val filtro = Regex("/Filter\\s*(/FlateDecode\\b|\\[\\s*/FlateDecode\\s*])").find(dic) ?: return null
        val largura = numero("Width") ?: return null
        val altura = numero("Height") ?: return null
        val tamanho = numero("Length") ?: return null
        var dados = marca + "stream".length
        if (pdf[dados] == '\r'.code.toByte()) dados++
        if (pdf[dados] == '\n'.code.toByte()) dados++
        if (dados + tamanho > t.fim) return null
        val rgb = inflar(pdf, dados, tamanho, largura * altura * 3) ?: return null
        val jpeg = codificador.jpeg(rgb, largura, altura) ?: return null
        if (jpeg.size >= tamanho) return null
        val novo = dic.replaceRange(filtro.range, "/Filter /DCTDecode").replace(Regex("/Length\\s+\\d+"), "/Length ${jpeg.size}")
        return ByteArrayOutputStream(jpeg.size + novo.length + 32).apply {
            write(novo.latin()); write("stream\n".latin()); write(jpeg); write("\nendstream\nendobj\n".latin())
        }.toByteArray()
    }

    private fun inflar(pdf: ByteArray, inicio: Int, tamanho: Int, esperado: Int): ByteArray? {
        val inf = Inflater()
        try {
            inf.setInput(pdf, inicio, tamanho)
            val saida = ByteArray(esperado)
            var n = 0
            while (n < esperado) { val lidos = inf.inflate(saida, n, esperado - n); if (lidos <= 0) return null; n += lidos }
            return saida
        } finally {
            inf.end()
        }
    }

    private fun String.latin() = toByteArray(Charsets.ISO_8859_1)
    private fun latin(b: ByteArray, de: Int, ate: Int) = String(b, de, ate - de, Charsets.ISO_8859_1)
    private fun igual(b: ByteArray, i: Int, alvo: ByteArray): Boolean { for (k in alvo.indices) if (b[i + k] != alvo[k]) return false; return true }
    private fun achar(b: ByteArray, alvo: String, de: Int, ate: Int = b.size): Int {
        val a = alvo.latin()
        for (i in de..ate - a.size) if (igual(b, i, a)) return i
        return -1
    }
    private fun ultimo(b: ByteArray, alvo: String): Int {
        val a = alvo.latin()
        for (i in b.size - a.size downTo 0) if (igual(b, i, a)) return i
        return -1
    }
    private fun inteiroDepois(b: ByteArray, i: Int, alvo: String): Int? =
        if (i < 0) null else latin(b, i + alvo.length, b.size).trim().lines().first().trim().toIntOrNull()?.takeIf { it in 1 until b.size }
}
