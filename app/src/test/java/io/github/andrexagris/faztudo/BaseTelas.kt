package io.github.andrexagris.faztudo

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextLayoutResult
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import io.github.andrexagris.faztudo.dados.Backup
import io.github.andrexagris.faztudo.logica.Ajuste
import io.github.andrexagris.faztudo.logica.Categoria
import io.github.andrexagris.faztudo.logica.CondicaoPagamento
import io.github.andrexagris.faztudo.logica.DadosCliente
import io.github.andrexagris.faztudo.logica.DadosEmissor
import io.github.andrexagris.faztudo.logica.Etapa
import io.github.andrexagris.faztudo.logica.Item
import io.github.andrexagris.faztudo.logica.ItemCatalogo
import io.github.andrexagris.faztudo.logica.Orcamento
import io.github.andrexagris.faztudo.logica.OrdemServico
import io.github.andrexagris.faztudo.logica.Peca
import io.github.andrexagris.faztudo.logica.StatusOrcamento
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/** Tamanho do Galaxy A24, com densidade menor para as imagens ficarem leves. */
const val TELA_A24 = "w384dp-h832dp-xhdpi"

/** Base dos testes de tela: abre o app inteiro (MainActivity e banco de verdade), sem emulador. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = TELA_A24)
abstract class BaseTelas {
    @get:Rule val tela = createAndroidComposeRule<MainActivity>()

    val app get() = RuntimeEnvironment.getApplication() as FazTudoApp
    val repo get() = app.repositorio
    val hoje = LocalDate.now().toEpochDay()

    @Before fun limparFileProvider() {
        // O FileProvider guarda, para o processo todo, a pasta do primeiro teste.
        (androidx.core.content.FileProvider::class.java.getDeclaredField("sCache").apply { isAccessible = true }.get(null) as MutableMap<*, *>).clear()
    }

    /** Dados de exemplo: dois orçamentos, uma ordem, catálogo e lista de peças. */
    fun exemplo() = runBlocking {
        val e = DadosEmissor("José da Silva Serralheria ME", "Serralheria Silva", "11222333000181", "Rua das Flores, 100", "Joinville/SC", "(47) 99999-0000", "silva@exemplo.com", "silva@exemplo.com")
        val c = DadosCliente("Maria Souza", "52998224725", "(47) 98888-1111", "Av. Brasil, 200")
        repo.salvarEmissor(null, e, true)
        repo.salvarCliente(null, c)
        val o = Orcamento(
            1, e, c, 7, hoje, categorias = listOf(Categoria("", listOf(Item("Portão basculante com motor", 2.0, "m²", 45000), Item("Pintura", 4.0, "m²", 3500)))),
            condicao = CondicaoPagamento(Ajuste("Sinal", taxa = 40.0), hoje, 2, hoje + 30), status = StatusOrcamento.Aprovado,
        )
        repo.salvarOrcamento(null, o)
        repo.salvarOrcamento(null, Orcamento(1, e, DadosCliente("Pedro Lima"), 8, hoje, categorias = listOf(Categoria("", listOf(Item("Grade de janela", 3.0, "un", 28000))))))
        repo.salvarOrdem(null, OrdemServico.deOrcamento(o, 1, hoje).copy(etapas = listOf(Etapa("Medir no local", true), Etapa("Cortar e soldar"), Etapa("Pintar"))))
        repo.salvarCatalogo(null, ItemCatalogo("Pintura eletrostática", "m²", 3500))
        repo.salvarCatalogo(null, ItemCatalogo("Hora de solda", "h", 9000))
        repo.adicionarPeca(Peca("barra_redonda", "aco", 7850.0, null, mapOf("d" to 12.7), 6.0, 4, 0.994))
        repo.adicionarPeca(Peca("i_w", "aco", 7850.0, "W 200 × 26,6", emptyMap(), 6.0, 2, 26.6))
        repo.adicionarPeca(Peca("chapa", "aco", 7850.0, null, mapOf("e" to 3.0), 2.0, 1, 28.26, null, 1.2, 23.55))
    }

    fun restaurar(b: Backup) = runBlocking { repo.importar(repo.json.encodeToString(Backup.serializer(), b).byteInputStream()) }

    private fun textosNaTela() = tela.onAllNodes(SemanticsMatcher("texto") { SemanticsProperties.Text in it.config }).fetchSemanticsNodes(false)
        .joinToString(" | ") { n -> n.config[SemanticsProperties.Text].joinToString("/") { it.text } }

    /** O Room responde em outra linha de execução: espera até a condição valer (até 10 s). */
    fun esperar(oQue: String = "condição", condicao: () -> Boolean) {
        val fim = System.currentTimeMillis() + 10_000
        while (true) {
            tela.waitForIdle()
            if (condicao()) return
            check(System.currentTimeMillis() < fim) { "Tempo esgotado esperando: $oQue. Na tela: ${textosNaTela()}" }
            Thread.sleep(20)
        }
    }

    private fun comTexto(t: String, parte: Boolean) = SemanticsMatcher("texto \"$t\"") { n ->
        val textos = n.config.getOrElse(SemanticsProperties.Text) { emptyList() }.map { it.text } + n.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() } +
            (if (SemanticsProperties.EditableText in n.config) listOf(n.config[SemanticsProperties.EditableText].text) else emptyList())
        textos.any { x -> x.replace('\u00A0', ' ').let { if (parte) t in it else it == t } }
    }

    fun existe(texto: String, parte: Boolean = true) = tela.onAllNodes(comTexto(texto, parte)).fetchSemanticsNodes(false).isNotEmpty()
    fun esperarTexto(texto: String) = esperar("\"$texto\"") { existe(texto) }

    /** Toca no elemento tocável com este texto ou descrição, rolando a tela até ele se for preciso. */
    fun tocar(texto: String, parte: Boolean = false, indice: Int = 0) {
        val m = comTexto(texto, parte) and hasClickAction() and !hasSetTextAction()
        esperar("tocável \"$texto\"") { tela.onAllNodes(m).fetchSemanticsNodes(false).size > indice }
        val n = tela.onAllNodes(m)[indice]
        try { n.performScrollTo() } catch (_: AssertionError) {} catch (_: IllegalStateException) {}
        n.performSemanticsAction(SemanticsActions.OnClick)
        assentar()
    }

    fun assentar() { tela.waitForIdle(); tela.mainClock.advanceTimeBy(600); tela.waitForIdle() }

    fun rolarAte(texto: String) { tela.onAllNodes(comTexto(texto, true)).onFirst().performScrollTo(); assentar() }

    /** Troca o texto do campo com este rótulo (ou, nos campos de dinheiro e número, com esta descrição). */
    fun digitar(rotulo: String, texto: String, indice: Int = 0) {
        val m = hasSetTextAction() and (hasText(rotulo, substring = true) or hasContentDescription(rotulo, substring = true))
        esperar("campo \"$rotulo\"") { tela.onAllNodes(m).fetchSemanticsNodes(false).size > indice }
        tela.onAllNodes(m)[indice].performTextReplacement(texto)
        tela.waitForIdle()
    }

    fun voltar() { tela.runOnUiThread { tela.activity.onBackPressedDispatcher.onBackPressed() }; assentar() }

    /** Como girar o aparelho ou o Android recriar a tela: só sobra o que foi guardado. */
    fun recriar() { tela.activityRule.scenario.recreate(); assentar() }

    /** Textos cortados e alvos de toque menores que 48 dp na tela como está agora. */
    fun problemasDeLayout(): List<String> {
        val d = tela.density.density
        val r = mutableListOf<String>()
        fun nome(n: SemanticsNode) = (n.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() } + n.config.getOrElse(SemanticsProperties.Text) { emptyList() }.map { it.text }).joinToString("/").take(50)
        tela.waitForIdle()
        val textos = tela.onAllNodes(SemanticsMatcher("texto") { SemanticsActions.GetTextLayoutResult in it.config && SemanticsActions.SetText !in it.config }, useUnmergedTree = true).fetchSemanticsNodes(false)
        val alvos = tela.onAllNodes(hasClickAction() and !hasSetTextAction()).fetchSemanticsNodes(false)
        tela.runOnUiThread {
            for (n in textos) {
                val l = mutableListOf<TextLayoutResult>()
                n.config[SemanticsActions.GetTextLayoutResult].action?.invoke(l)
                val t = l.firstOrNull() ?: continue
                val p = t.multiParagraph
                if (p.didExceedMaxLines || (0 until p.lineCount).any { t.isLineEllipsized(it) || p.getLineRight(it) - p.getLineLeft(it) > t.size.width + 2 }) r += "texto cortado: ${nome(n)}"
            }
            val h = tela.activity.window.decorView.height
            for (n in alvos) {
                val b = n.touchBoundsInRoot
                if (b.top > 80 * d && b.bottom < h - 90 * d && (b.width / d < 47f || b.height / d < 47f)) r += "alvo ${(b.width / d).toInt()}x${(b.height / d).toInt()}: ${nome(n)}"
                if (nome(n).isEmpty() && SemanticsProperties.StateDescription !in n.config && n.children.isEmpty() && n.boundsInRoot.width > 72 * d) r += "alvo sem nome em ${n.boundsInRoot}"
            }
        }
        return r.distinct()
    }

    /** Grava a tela em -Pfotos=<pasta>; sem a opção, só confere que a tela desenha. */
    @OptIn(ExperimentalRoborazziApi::class)
    fun foto(nome: String) {
        assentar()
        val pasta = System.getProperty("fotos").orEmpty()
        if (pasta.isEmpty()) return
        captureScreenRoboImage(File(pasta, "$nome.png").path)
        val p = problemasDeLayout()
        if (p.isNotEmpty()) File(pasta, "problemas.txt").appendText("$nome: ${p.joinToString("; ")}\n")
    }
}
