package io.github.andrexagris.faztudo.telas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import io.github.andrexagris.faztudo.logica.Formatos
import io.github.andrexagris.faztudo.logica.Triangulo
import io.github.andrexagris.faztudo.logica.Unidade
import io.github.andrexagris.faztudo.ui.CampoNumero
import io.github.andrexagris.faztudo.ui.Icones
import io.github.andrexagris.faztudo.ui.app
import io.github.andrexagris.opendesign.OdAjuda
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdColuna
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdPainel
import io.github.andrexagris.opendesign.OdResultado
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTelaApp
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import io.github.andrexagris.opendesign.odClicavel

/** Nomes dos lados por contexto. Os chips só trocam os rótulos e destacam a inclinação. */
enum class Contexto(val nome: String, val altura: String, val base: String, val hipotenusa: String) {
    Geral("Geral", "Altura", "Base", "Hipotenusa"),
    Telhado("Telhado", "Altura da cumeeira", "Projeção", "Comprimento do pano"),
    Rampa("Rampa", "Desnível", "Comprimento horizontal", "Comprimento da rampa"),
}

@Composable
fun TelaTriangulo(aoVoltar: () -> Unit) {
    val ajustes = app().ajustes
    var unidade by rememberSaveable { mutableStateOf(ajustes.unidade) }
    var contexto by rememberSaveable { mutableStateOf(Contexto.Geral) }
    var altura by rememberSaveable { mutableStateOf<Double?>(null) }
    var base by rememberSaveable { mutableStateOf<Double?>(null) }
    var hipotenusa by rememberSaveable { mutableStateOf<Double?>(null) }
    var angulo by rememberSaveable { mutableStateOf<Double?>(null) }
    var inclinacao by rememberSaveable { mutableStateOf<Double?>(null) }
    var verPassos by rememberSaveable { mutableStateOf(false) }
    var verReferencias by rememberSaveable { mutableStateOf(false) }

    val u = unidade.sigla
    val entrada = Triangulo.Entrada(altura, base, hipotenusa, angulo, inclinacao)
    val saida = if (entrada.preenchidos == 0) null else Triangulo.resolver(entrada, u)

    OdTelaApp("Triângulo retângulo", aoVoltar = aoVoltar, acoes = {
        OdBotaoIcone(OdIcones.Restaurar, "Limpar", { altura = null; base = null; hipotenusa = null; angulo = null; inclinacao = null })
    }) { padding ->
        OdColuna(padding) {
            OdSegmentado(Contexto.entries.map { it to it.nome }, contexto, { contexto = it })
            OdSegmentado(Unidade.entries.map { it to it.sigla }, unidade, { nova ->
                val f = unidade.mm / nova.mm
                altura = altura?.times(f); base = base?.times(f); hipotenusa = hipotenusa?.times(f)
                unidade = nova
            })
            OdPainel(titulo = "Preencha dois valores") {
                CampoNumero(contexto.altura, altura, { altura = it }, sufixo = u, casas = 4)
                CampoNumero(contexto.base, base, { base = it }, sufixo = u, casas = 4)
                CampoNumero(contexto.hipotenusa, hipotenusa, { hipotenusa = it }, sufixo = u, casas = 4)
                Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                    CampoNumero("Ângulo da base", angulo, { angulo = it }, Modifier.weight(1f), sufixo = "°", casas = 4)
                    CampoNumero("Inclinação", inclinacao, { inclinacao = it }, Modifier.weight(1f), sufixo = "%", casas = 3)
                }
                OdAjuda("Pelo menos um dos valores precisa ser um lado. O ângulo da base fica entre a base e a hipotenusa.")
            }

            when (saida) {
                null -> {}
                is Triangulo.Erro -> OdPainel { Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2), verticalAlignment = Alignment.CenterVertically) {
                    Icon(OdIcones.Aviso, null, tint = OdTema.cores.aviso.texto)
                    Text(saida.mensagem, style = OdTema.tipografia.ui, color = OdTema.cores.texto)
                } }
                is Triangulo.Ok -> Resultado(saida.resultado, contexto, u, verPassos, { verPassos = !verPassos })
            }

            OdPainel {
                Row(Modifier.fillMaxWidth().odClicavel({ verReferencias = !verReferencias }), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icones.Livro, null, tint = OdTema.cores.texto2)
                    Text("  Referências rápidas", style = OdTema.tipografia.uiSubtitulo, color = OdTema.cores.texto, modifier = Modifier.weight(1f))
                    Icon(if (verReferencias) Icones.Cima else Icones.Baixo, if (verReferencias) "Recolher" else "Abrir")
                }
                AnimatedVisibility(verReferencias) { Referencias() }
            }
        }
    }
}

@Composable
private fun Resultado(r: Triangulo.Resultado, contexto: Contexto, u: String, verPassos: Boolean, alternarPassos: () -> Unit) {
    val n = { v: Double -> Formatos.numeroCurto(v, 3) }
    if (contexto != Contexto.Geral) {
        OdResultado("${Formatos.numeroCurto(r.inclinacao, 2)}%", legenda = "Inclinação · ${Formatos.numeroCurto(r.angulo, 2)}° · 1:${Formatos.numeroCurto(r.razao, 2)}")
    }
    OdPainel(titulo = "Desenho") { Desenho(r, contexto, u) }
    OdPainel(titulo = "Resultado") {
        LinhaValor(contexto.altura, "${n(r.altura)} $u")
        LinhaValor(contexto.base, "${n(r.base)} $u")
        LinhaValor(contexto.hipotenusa, "${n(r.hipotenusa)} $u")
        LinhaValor("Ângulo da base", "${Formatos.numeroCurto(r.angulo, 2)}° (${Triangulo.grausMinutos(r.angulo)})")
        LinhaValor("Ângulo do topo", "${Formatos.numeroCurto(r.anguloTopo, 2)}° (${Triangulo.grausMinutos(r.anguloTopo)})")
        LinhaValor("Inclinação", "${Formatos.numeroCurto(r.inclinacao, 2)}%")
        LinhaValor("Razão", "1 : ${Formatos.numeroCurto(r.razao, 2)}")
        LinhaValor("Área", "${n(r.area)} $u²")
        LinhaValor("Perímetro", "${n(r.perimetro)} $u")
    }
    OdPainel {
        OdBotao(if (verPassos) "Esconder o passo a passo" else "Ver o passo a passo", alternarPassos, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Terciario, icone = if (verPassos) Icones.Cima else Icones.Baixo)
        AnimatedVisibility(verPassos) {
            Column(verticalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
                r.passos.forEach { p ->
                    Column {
                        Text(p.titulo, style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
                        Text(p.formula, style = OdTema.tipografia.codigo, color = OdTema.cores.texto2)
                        Text("= ${p.conta}", style = OdTema.tipografia.codigo, color = OdTema.cores.texto2)
                        Text("= ${p.resultado}", style = OdTema.tipografia.codigo, color = OdTema.cores.primaria.texto)
                    }
                }
            }
        }
    }
}

/** Triângulo proporcional: ângulo reto embaixo à esquerda, medidas nos lados e o ângulo da base. */
@Composable
private fun Desenho(r: Triangulo.Resultado, contexto: Contexto, u: String) {
    val c = OdTema.cores
    val medidor = rememberTextMeasurer()
    val estilo = TextStyle(fontSize = 12.sp, color = c.texto2)
    val estiloDestaque = TextStyle(fontSize = 12.sp, color = c.primaria.texto)
    Canvas(Modifier.fillMaxWidth().aspectRatio(1.6f)) {
        val margemX = 64f.coerceAtMost(size.width * 0.2f) + 24f
        val margemY = 36f
        val escala = minOf((size.width - 2 * margemX) / r.base.toFloat(), (size.height - 2 * margemY) / r.altura.toFloat())
        val b = r.base.toFloat() * escala
        val a = r.altura.toFloat() * escala
        val x0 = (size.width - b) / 2
        val y0 = (size.height + a) / 2
        val topo = Offset(x0, y0 - a)
        val reto = Offset(x0, y0)
        val fim = Offset(x0 + b, y0)
        val p = Path().apply { moveTo(topo.x, topo.y); lineTo(reto.x, reto.y); lineTo(fim.x, fim.y); close() }
        drawPath(p, c.primaria.fundo)
        drawPath(p, c.primaria.cor, style = Stroke(3f))
        val q = 14f.coerceAtMost(minOf(a, b) / 3)
        drawPath(Path().apply { moveTo(reto.x, reto.y - q); lineTo(reto.x + q, reto.y - q); lineTo(reto.x + q, reto.y) }, c.texto2, style = Stroke(1.5f))
        fun rotulo(t: String, centro: Offset, s: TextStyle = estilo) {
            val m = medidor.measure(t, s)
            drawText(m, topLeft = Offset(centro.x - m.size.width / 2, centro.y - m.size.height / 2))
        }
        val nn = { v: Double -> Formatos.numeroCurto(v, 2) + " " + u }
        val ma = medidor.measure(nn(r.altura), estilo)
        drawText(ma, topLeft = Offset(reto.x - ma.size.width - 8f, (topo.y + reto.y) / 2 - ma.size.height / 2))
        rotulo(nn(r.base), Offset((reto.x + fim.x) / 2, reto.y + 16f))
        val meio = Offset((topo.x + fim.x) / 2, (topo.y + fim.y) / 2)
        val comp = kotlin.math.sqrt(a * a + b * b)
        val mh = medidor.measure(nn(r.hipotenusa), estilo)
        // afasta o rótulo da hipotenusa para fora do triângulo (normal para cima e à direita)
        val dist = 10f + maxOf(mh.size.width * a / comp, mh.size.height * b / comp) / 2
        rotulo(nn(r.hipotenusa), Offset(meio.x + a / comp * dist, meio.y - b / comp * dist))
        val ang = if (contexto == Contexto.Geral) "${Formatos.numeroCurto(r.angulo, 1)}°" else "${Formatos.numeroCurto(r.angulo, 1)}° · ${Formatos.numeroCurto(r.inclinacao, 1)}%"
        val mAng = medidor.measure(ang, estiloDestaque)
        drawText(mAng, topLeft = Offset((fim.x - mAng.size.width - 28f).coerceAtLeast(reto.x + q + 4f), fim.y - mAng.size.height - 4f))
    }
}

@Composable
private fun Referencias() {
    val t = OdTema.tipografia
    val c = OdTema.cores
    Column(verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
        Text("Rampas (acessibilidade)", style = t.uiMedio, color = c.texto)
        Text(
            "• Até 5% (1:20): desnível de até 1,50 m por segmento.\n" +
                "• De 5% a 6,25% (1:16): até 1,00 m por segmento.\n" +
                "• De 6,25% a 8,33% (1:12): até 0,80 m por segmento.\n" +
                "• Só em reformas, quando não houver outro jeito: até 10% para desníveis de até 0,20 m e até 12,5% para desníveis de até 75 mm.",
            style = t.bodyMdParagrafo, color = c.texto2,
        )
        OdAjuda("Fonte: ABNT NBR 9050:2020, item 6.6.2 (Tabelas 4 e 5).")
        Text("Telhados (faixa aproximada)", style = t.uiMedio, color = c.texto)
        Text(
            "• Telha cerâmica: de 25% a 35%, conforme o modelo.\n" +
                "• Fibrocimento de 6 mm: a partir de cerca de 9% (5°).\n" +
                "• Telha metálica: a partir de cerca de 5%.",
            style = t.bodyMdParagrafo, color = c.texto2,
        )
        OdAjuda("Confirme com o fabricante da telha: a inclinação mínima muda com o modelo, o vão e o recobrimento. Fontes: catálogo da telha ondulada Brasilit (5° para 6 e 8 mm) e catálogos de fabricantes de telha cerâmica e metálica.")
    }
}
