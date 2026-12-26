package io.github.andrexagris.faztudo

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import io.github.andrexagris.faztudo.logica.Foto
import io.github.andrexagris.faztudo.logica.Item
import io.github.andrexagris.faztudo.pdf.DesenhoAndroid
import io.github.andrexagris.faztudo.pdf.PdfOrcamento
import io.github.andrexagris.faztudo.pdf.PdfOrdem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import org.robolectric.annotation.Config
import org.robolectric.RuntimeEnvironment

/** Desenha as telas novas e mudadas. Com -Pfotos=/pasta grava uma imagem de cada uma para olhar. */
class FotosTest : BaseTelas() {
    private var prefixo = ""
    private fun f(nome: String) = foto(prefixo + nome)

    private fun passeio() {
        exemplo()
        esperarTexto("Cobrança Pix"); f("01-inicio")
        rolarAte("Sobre"); f("02-inicio-fim")
        tocar("Orçamento", parte = true); esperarTexto("Maria Souza"); f("03-orcamentos")
        tocar("Ações do orçamento 7", parte = true); f("04-acoes")
        tocar("Mudar situação"); f("05-situacao"); tocar("Aprovado")
        tocar("Maria Souza", parte = true); esperarTexto("Itens"); f("06-orcamento")
        rolarAte("Novo item"); f("07-itens")
        rolarAte("Uma por mês"); f("08-parcelas")
        rolarAte("Adicionar fotos"); f("09-fotos")
        rolarAte("Abrir OS"); f("10-fim")
        tocar("Do catálogo"); f("11-catalogo-folha"); tocar("Hora de solda", parte = true); tocar("Adicionar")
        tocar("Hora de solda", parte = true); f("12-item"); tocar("Pronto")
        tocar("Cobrar Pix"); esperarTexto("Copiar código"); f("13-pix")
        rolarAte("Copiar código"); f("14-pix-qr"); rolarAte("Compartilhar QR Code"); f("15-pix-fim")
        voltar(); tocar("Abrir OS"); esperarTexto("Etapas"); f("16-ordem")
        rolarAte("Compartilhar PDF"); f("17-ordem-fim")
    }

    private fun outras() {
        exemplo()
        tocar("Ordem de serviço", parte = true); esperarTexto("Maria Souza"); f("20-ordens")
        tocar("Nova ordem de serviço"); f("21-nova-ordem"); voltar(); tocar("Ordem de serviço", parte = true)
        tocar("Maria Souza", parte = true); esperarTexto("Medir no local"); tocar("Editar etapa Pintar"); f("22-etapa"); tocar("Pronto")
        voltar(); voltar()
        tocar("Peso de metal", parte = true); esperarTexto("Superfície para pintura"); f("23-peso")
        rolarAte("Levar para um orçamento"); f("24-peso-fim")
        tocar("Levar para um orçamento"); f("25-levar"); voltar()
        tocar("Configurações"); f("26-config"); rolarAte("Itens e serviços"); tocar("Itens e serviços", parte = true); esperarTexto("Hora de solda"); f("27-catalogo")
        tocar("Hora de solda", parte = true); esperarTexto("Valor unitário"); f("28-item-catalogo")
    }

    @Test fun normal() = passeio()
    @Test fun normalOutras() = outras()
    @Config(qualifiers = "w320dp-h568dp-xhdpi") @Test fun telaPequenaLetraGrande() { letra(1.3f); prefixo = "p-"; passeio() }
    @Config(qualifiers = "w320dp-h568dp-xhdpi") @Test fun telaPequenaLetraGrandeOutras() { letra(1.3f); prefixo = "p-"; outras() }
    @Config(qualifiers = "w832dp-h384dp-land-xhdpi") @Test fun deitado() { prefixo = "d-"; passeio() }

    /** O desenho das páginas do PDF, com as mesmas ordens que vão para o PdfDocument (que o Robolectric não tem). */
    @Test fun paginasDoPdf() {
        exemplo()
        val nomes = List(3) { i ->
            val f = File(app.cacheDir, "camera$i.jpg")
            val b = Bitmap.createBitmap(3000, 2000 + 700 * i, Bitmap.Config.ARGB_8888)
            Canvas(b).apply { drawColor(Color.rgb(60 + 60 * i, 110, 160)); drawCircle(1500f, 900f, 500f, Paint().apply { color = Color.YELLOW }) }
            f.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            repo.imagens.importarFoto(Uri.fromFile(f))!!
        }
        val o = runBlocking { repo.orcamento(1)!! }.let {
            it.copy(fotos = nomes.mapIndexed { i, n -> Foto(n, if (i == 0) "Portão antigo, visto da rua" else "") }, pagamento = "Pix ou dinheiro", observacoes = "Garantia de 1 ano na solda.")
                .comItens(listOf(Item("Perfil W 200 × 26,6, aço carbono, 6 m", 2.0, "un", 95000, 159.6)))
        }
        val desenho = DesenhoAndroid(repo.imagens.pasta)
        val paginas = PdfOrcamento(desenho).montar(o) + PdfOrdem(desenho).montar(runBlocking { repo.ordem(1)!! })
        val imagens = mutableMapOf<String, Bitmap?>()
        paginas.forEachIndexed { i, p ->
            val b = Bitmap.createBitmap((p.largura * 1.5f).toInt(), (p.altura * 1.5f).toInt(), Bitmap.Config.ARGB_8888)
            Canvas(b).apply { drawColor(Color.WHITE); scale(1.5f, 1.5f); desenho.desenhar(this, p, imagens) }
            System.getProperty("fotos").orEmpty().takeIf { it.isNotEmpty() }?.let { dir -> File(dir, "pdf-${i + 1}.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        }
        // As fotos entram no PDF já reduzidas: perto de 200 pontos por polegada no papel, e não os 12 MP da câmera.
        assertTrue(imagens.filterKeys { it.endsWith(".jpg") }.values.all { it != null && maxOf(it.width, it.height) <= 1600 })
    }

    private fun letra(escala: Float) { RuntimeEnvironment.setFontScale(escala); recriar() }
}
