package io.github.andrexagris.faztudo.telas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import io.github.andrexagris.faztudo.logica.Forma
import io.github.andrexagris.faztudo.logica.Formatos
import io.github.andrexagris.faztudo.logica.Material
import io.github.andrexagris.faztudo.logica.Metal
import io.github.andrexagris.faztudo.logica.PerfilCustomizado
import io.github.andrexagris.faztudo.ui.Campo
import io.github.andrexagris.faztudo.ui.CampoNumero
import io.github.andrexagris.faztudo.ui.Icones
import io.github.andrexagris.faztudo.ui.TipoCampo
import io.github.andrexagris.faztudo.ui.app
import io.github.andrexagris.opendesign.OdAjuda
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdColuna
import io.github.andrexagris.opendesign.OdDialogo
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdPainel
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTelaApp
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import io.github.andrexagris.opendesign.OdTipoToast
import io.github.andrexagris.opendesign.rememberOdToasts
import kotlinx.coroutines.launch

/** Monta a seção de um perfil somando e subtraindo formas; mostra a área e a prévia e salva com nome. */
@Composable
fun TelaPerfilCustomizado(id: Long, aoVoltar: () -> Unit) {
    val repo = app().repositorio
    val escopo = rememberCoroutineScope()
    val toasts = rememberOdToasts()
    var perfil by remember { mutableStateOf(PerfilCustomizado("", listOf(Forma("retangulo", a = 50.0, b = 50.0)))) }
    var excluir by remember { mutableStateOf(false) }
    LaunchedEffect(id) { if (id > 0) repo.perfil(id)?.let { perfil = it.dados } }
    val area = perfil.area()
    fun trocar(i: Int, f: Forma) { perfil = perfil.copy(formas = perfil.formas.mapIndexed { k, x -> if (k == i) f else x }) }

    OdTelaApp(if (id > 0) "Perfil customizado" else "Novo perfil customizado", aoVoltar = aoVoltar, toasts = toasts, acoes = {
        if (id > 0) OdBotaoIcone(OdIcones.Lixeira, "Excluir perfil", { excluir = true })
    }) { padding ->
        OdColuna(padding) {
            Campo("Nome do perfil", perfil.nome, { perfil = perfil.copy(nome = it) }, tipo = TipoCampo.Nome)
            OdPainel(titulo = "Prévia") {
                Previa(perfil.formas)
                LinhaValor("Área da seção", "${Formatos.numero(area, 2)} mm²")
                if (area > 0) LinhaValor("Em aço carbono", "${Formatos.numero(Metal.kgPorMetro(area, Material.Aco.densidade), 3)} kg/m")
                if (area <= 0) OdAjuda("A área ficou zero ou negativa: confira as formas que subtraem.")
            }
            perfil.formas.forEachIndexed { i, f ->
                OdPainel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Forma ${i + 1}", style = OdTema.tipografia.uiSubtitulo, color = OdTema.cores.texto, modifier = Modifier.weight(1f))
                        OdBotaoIcone(OdIcones.Lixeira, "Remover forma ${i + 1}", { perfil = perfil.copy(formas = perfil.formas.filterIndexed { k, _ -> k != i }) })
                    }
                    OdSegmentado(Forma.tipos, f.tipo, { trocar(i, f.copy(tipo = it)) })
                    OdSegmentado(listOf(false to "Soma", true to "Subtrai"), f.subtrai, { trocar(i, f.copy(subtrai = it)) })
                    val (na, nb) = Forma.nomesMedidas(f.tipo)
                    Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                        CampoNumero(na, f.a, { trocar(i, f.copy(a = it ?: 0.0)) }, Modifier.weight(1f), sufixo = "mm", casas = 2)
                        if (nb != null) CampoNumero(nb, f.b, { trocar(i, f.copy(b = it ?: 0.0)) }, Modifier.weight(1f), sufixo = "mm", casas = 2)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                        CampoNumero("Centro X", f.x, { trocar(i, f.copy(x = it ?: 0.0)) }, Modifier.weight(1f), sufixo = "mm", casas = 2)
                        CampoNumero("Centro Y", f.y, { trocar(i, f.copy(y = it ?: 0.0)) }, Modifier.weight(1f), sufixo = "mm", casas = 2)
                    }
                    Text("Área: ${if (f.subtrai) "−" else "+"}${Formatos.numero(f.area(), 2)} mm²", style = OdTema.tipografia.uiPequeno, color = OdTema.cores.texto2)
                }
            }
            OdBotao("Adicionar forma", {
                perfil = perfil.copy(formas = perfil.formas + Forma("retangulo", subtrai = perfil.formas.isNotEmpty(), a = 20.0, b = 20.0))
            }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Contornado, icone = OdIcones.Somar)
            OdAjuda("O centro X e Y só posiciona a forma na prévia; a área não depende dele.")
            OdBotao("Salvar perfil", {
                if (perfil.nome.isBlank()) toasts.mostrar("Dê um nome ao perfil.", OdTipoToast.Aviso)
                else if (area <= 0) toasts.mostrar("A área precisa ser maior que zero.", OdTipoToast.Aviso)
                else escopo.launch { repo.salvarPerfil(id.takeIf { it > 0 }, perfil); aoVoltar() }
            }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = Icones.Salvar)
        }
    }
    if (excluir) OdDialogo("Excluir perfil?", "As peças já na lista continuam com o peso calculado.", "Excluir", {
        escopo.launch { repo.excluirPerfil(id); excluir = false; aoVoltar() }
    }, { excluir = false }, destrutivo = true)
}

@Composable
private fun Previa(formas: List<Forma>) {
    val c = OdTema.cores
    Canvas(Modifier.fillMaxWidth().aspectRatio(1.6f)) {
        if (formas.isEmpty()) return@Canvas
        // Caixa que envolve todas as formas (y para cima).
        var minX = Double.MAX_VALUE; var maxX = -Double.MAX_VALUE; var minY = Double.MAX_VALUE; var maxY = -Double.MAX_VALUE
        formas.forEach { f ->
            val (w, h) = when (f.tipo) { "circulo", "tubo" -> f.a to f.a; else -> f.a to f.b }
            minX = minOf(minX, f.x - w / 2); maxX = maxOf(maxX, f.x + w / 2)
            minY = minOf(minY, f.y - h / 2); maxY = maxOf(maxY, f.y + h / 2)
        }
        val larg = (maxX - minX).coerceAtLeast(1.0); val alt = (maxY - minY).coerceAtLeast(1.0)
        val margem = 16f
        val e = minOf((size.width - 2 * margem) / larg.toFloat(), (size.height - 2 * margem) / alt.toFloat())
        val ox = (size.width - larg.toFloat() * e) / 2
        val oy = (size.height - alt.toFloat() * e) / 2
        fun px(x: Double) = ox + ((x - minX) * e).toFloat()
        fun py(y: Double) = oy + ((maxY - y) * e).toFloat()
        formas.forEach { f ->
            val cor = if (f.subtrai) c.superficie else c.primaria.cor
            when (f.tipo) {
                "retangulo" -> drawRect(cor, Offset(px(f.x - f.a / 2), py(f.y + f.b / 2)), Size((f.a * e).toFloat(), (f.b * e).toFloat()))
                "circulo" -> drawCircle(cor, (f.a / 2 * e).toFloat(), Offset(px(f.x), py(f.y)))
                "tubo" -> if (f.b > 0) drawCircle(cor, ((f.a / 2 - f.b / 2) * e).toFloat().coerceAtLeast(0f), Offset(px(f.x), py(f.y)), style = Stroke((f.b * e).toFloat()))
                "triangulo" -> drawPath(Path().apply {
                    moveTo(px(f.x - f.a / 2), py(f.y - f.b / 2)); lineTo(px(f.x + f.a / 2), py(f.y - f.b / 2)); lineTo(px(f.x), py(f.y + f.b / 2)); close()
                }, cor)
            }
        }
    }
}
