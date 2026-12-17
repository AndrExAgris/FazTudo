package io.github.andrexagris.faztudo.ui

import android.app.Activity
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.Paint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao

/**
 * Tela cheia, na horizontal, para assinar com o dedo: Limpar, Cancelar e Confirmar. A assinatura sai em PNG
 * com fundo transparente e traço escuro (para o PDF), recortada ao redor do traço.
 */
@Composable
fun TelaAssinatura(titulo: String, aoConfirmar: (Bitmap) -> Unit, aoCancelar: () -> Unit) {
    val atividade = LocalContext.current as? Activity
    DisposableEffect(Unit) {
        val antes = atividade?.requestedOrientation
        atividade?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose { atividade?.requestedOrientation = antes ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    }
    BackHandler(onBack = aoCancelar)
    val tracos = remember { mutableStateListOf<MutableList<Offset>>() }
    var versao by remember { mutableIntStateOf(0) } // força redesenho durante o traço
    var tamanho by remember { mutableStateOf(IntSize.Zero) }
    val c = OdTema.cores
    Dialog(onDismissRequest = aoCancelar, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(
            Modifier.fillMaxSize().background(c.fundo).windowInsetsPadding(WindowInsets.safeDrawing).padding(OdEspacos.e3),
            verticalArrangement = Arrangement.spacedBy(OdEspacos.e2),
        ) {
            Text(titulo, style = OdTema.tipografia.uiSubtitulo, color = c.texto)
            Box(
                Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(OdRaios.painel)).background(Color.White)
                    .onSizeChanged { tamanho = it }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { tracos.add(mutableListOf(it)); versao++ },
                            onDrag = { mudanca, _ -> tracos.lastOrNull()?.let { it.add(mudanca.position) }; versao++ },
                        )
                    }
                    .pointerInput(Unit) { detectTapGestures { tracos.add(mutableListOf(it, it + Offset(1f, 1f))); versao++ } },
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    versao.let { }
                    val largura = 3.dp.toPx()
                    // linha de base
                    drawLine(Color(0xFFBBBBBB), Offset(size.width * 0.08f, size.height * 0.75f), Offset(size.width * 0.92f, size.height * 0.75f), 1.dp.toPx())
                    for (t in tracos) {
                        if (t.isEmpty()) continue
                        val p = Path().apply { moveTo(t[0].x, t[0].y); t.drop(1).forEach { lineTo(it.x, it.y) } }
                        drawPath(p, Color(0xFF1A1A1A), style = Stroke(largura, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
                if (tracos.isEmpty()) Text("Assine aqui com o dedo", Modifier.align(Alignment.Center), color = Color(0xFF888888), style = OdTema.tipografia.ui)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
                OdBotao("Limpar", { tracos.clear(); versao++ }, Modifier.weight(1f), tipo = OdTipoBotao.Contornado)
                OdBotao("Cancelar", aoCancelar, Modifier.weight(1f), tipo = OdTipoBotao.Terciario)
                OdBotao("Confirmar", {
                    gerarBitmap(tracos, tamanho)?.let(aoConfirmar) ?: aoCancelar()
                }, Modifier.weight(1f), tipo = OdTipoBotao.Primario, habilitado = tracos.isNotEmpty())
            }
        }
    }
}

private fun gerarBitmap(tracos: List<List<Offset>>, tamanho: IntSize): Bitmap? {
    val pontos = tracos.flatten()
    if (pontos.isEmpty() || tamanho.width == 0) return null
    val folga = 12f
    val minX = (pontos.minOf { it.x } - folga).coerceAtLeast(0f)
    val minY = (pontos.minOf { it.y } - folga).coerceAtLeast(0f)
    val maxX = (pontos.maxOf { it.x } + folga).coerceAtMost(tamanho.width.toFloat())
    val maxY = (pontos.maxOf { it.y } + folga).coerceAtMost(tamanho.height.toFloat())
    val w = (maxX - minX).toInt().coerceAtLeast(1)
    val h = (maxY - minY).toInt().coerceAtLeast(1)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    val tinta = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF1A1A1A.toInt(); style = Paint.Style.STROKE; strokeWidth = 6f
        strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    for (t in tracos) {
        if (t.isEmpty()) continue
        val p = android.graphics.Path().apply { moveTo(t[0].x - minX, t[0].y - minY); t.drop(1).forEach { lineTo(it.x - minX, it.y - minY) } }
        canvas.drawPath(p, tinta)
    }
    return bmp
}
