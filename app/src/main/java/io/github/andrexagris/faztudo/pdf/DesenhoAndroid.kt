package io.github.andrexagris.faztudo.pdf

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.OutputStream

/** Desenha as páginas no PdfDocument nativo do Android (sem biblioteca externa). */
class DesenhoAndroid(private val pastaImagens: File) : Medidor {
    private val normal = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    private val negrito = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    private val pinturaTexto = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun largura(texto: String, tamanho: Float, negrito: Boolean): Float {
        pinturaTexto.typeface = if (negrito) this.negrito else normal
        pinturaTexto.textSize = tamanho
        return pinturaTexto.measureText(texto)
    }

    fun gravar(paginas: List<Pagina>, saida: OutputStream) {
        val doc = PdfDocument()
        val imagens = mutableMapOf<String, Bitmap?>()
        try {
            paginas.forEachIndexed { i, p ->
                val info = PdfDocument.PageInfo.Builder(Math.round(p.largura), Math.round(p.altura), i + 1).create()
                val pagina = doc.startPage(info)
                desenhar(pagina.canvas, p, imagens)
                doc.finishPage(pagina)
            }
            doc.writeTo(saida)
        } finally {
            doc.close()
            imagens.values.forEach { it?.recycle() }
        }
    }

    private fun desenhar(c: Canvas, p: Pagina, imagens: MutableMap<String, Bitmap?>) {
        val tinta = Paint(Paint.ANTI_ALIAS_FLAG)
        for (op in p.ops) when (op) {
            is OpTexto -> {
                pinturaTexto.typeface = if (op.negrito) negrito else normal
                pinturaTexto.textSize = op.tamanho
                pinturaTexto.color = op.cor.toInt()
                pinturaTexto.textAlign = when (op.alinhar) {
                    Alinhar.Esquerda -> Paint.Align.LEFT
                    Alinhar.Centro -> Paint.Align.CENTER
                    Alinhar.Direita -> Paint.Align.RIGHT
                }
                c.drawText(op.texto, op.x, op.y, pinturaTexto)
            }
            is OpLinha -> {
                tinta.style = Paint.Style.STROKE
                tinta.strokeWidth = op.espessura
                tinta.color = op.cor.toInt()
                c.drawLine(op.x1, op.y1, op.x2, op.y2, tinta)
            }
            is OpRetangulo -> {
                val r = RectF(op.x, op.y, op.x + op.largura, op.y + op.altura)
                op.preenchimento?.let { tinta.style = Paint.Style.FILL; tinta.color = it.toInt(); c.drawRect(r, tinta) }
                op.borda?.let { tinta.style = Paint.Style.STROKE; tinta.strokeWidth = 0.6f; tinta.color = it.toInt(); c.drawRect(r, tinta) }
            }
            is OpImagem -> {
                val bmp = imagens.getOrPut(op.arquivo) { BitmapFactory.decodeFile(File(pastaImagens, op.arquivo).path) } ?: continue
                val escala = minOf(op.largura / bmp.width, op.altura / bmp.height)
                val w = bmp.width * escala
                val h = bmp.height * escala
                val x = when (op.alinhar) { Alinhar.Esquerda -> op.x; Alinhar.Centro -> op.x + (op.largura - w) / 2; Alinhar.Direita -> op.x + op.largura - w }
                // centralizada (assinatura): encosta na linha de baixo; as outras (logo) ficam no topo
                val y = if (op.alinhar == Alinhar.Centro) op.y + op.altura - h else op.y
                c.drawBitmap(bmp, null, RectF(x, y, x + w, y + h), Paint(Paint.FILTER_BITMAP_FLAG))
            }
        }
    }
}
