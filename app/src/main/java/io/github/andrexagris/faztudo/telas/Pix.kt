package io.github.andrexagris.faztudo.telas

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.andrexagris.faztudo.logica.CobrancaPix
import io.github.andrexagris.faztudo.logica.DadosEmissor
import io.github.andrexagris.faztudo.logica.Formatos
import io.github.andrexagris.faztudo.logica.Orcamento
import io.github.andrexagris.faztudo.logica.Pix
import io.github.andrexagris.faztudo.logica.QrCode
import io.github.andrexagris.faztudo.logica.TipoChavePix
import io.github.andrexagris.faztudo.ui.Campo
import io.github.andrexagris.faztudo.ui.CampoMoeda
import io.github.andrexagris.faztudo.ui.Icones
import io.github.andrexagris.faztudo.ui.TipoCampo
import io.github.andrexagris.faztudo.ui.app
import io.github.andrexagris.faztudo.ui.compartilharImagem
import io.github.andrexagris.faztudo.ui.compartilharTexto
import io.github.andrexagris.faztudo.ui.copiar
import io.github.andrexagris.faztudo.ui.guardarEmJson
import io.github.andrexagris.opendesign.OdAjuda
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdColuna
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdPainel
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTelaApp
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import io.github.andrexagris.opendesign.OdTipoToast
import io.github.andrexagris.opendesign.rememberOdToasts
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

/** O que está digitado na cobrança. */
@Serializable
data class RascunhoPix(
    val chave: String = "",
    /** Tipo escolhido pela pessoa quando o texto serve para mais de um. */
    val tipo: TipoChavePix? = null,
    val nome: String = "",
    val cidade: String = "",
    val valor: Long = 0,
    val descricao: String = "",
    val identificador: String = "",
    /** Qual pagamento do orçamento foi escolhido ("Total", "Sinal", "Parcela 2 de 3"). */
    val pagamento: String? = null,
) {
    val tipos: List<TipoChavePix> get() = Pix.tiposPossiveis(chave)
    val tipoAtual: TipoChavePix? get() = tipo?.takeIf { it in tipos } ?: tipos.firstOrNull()

    fun cobranca() = CobrancaPix(tipoAtual?.let { Pix.normalizar(chave, it) }.orEmpty(), nome, cidade, valor, descricao, identificador)

    companion object {
        fun de(e: DadosEmissor) = RascunhoPix(chave = e.pix, nome = e.nome.ifBlank { e.fantasia }, cidade = Pix.cidade(e.cidadeUf))
    }
}

/** Cobrança Pix com valor: código copia e cola e QR Code, feitos no aparelho. Vale sozinha ou a partir de um orçamento. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TelaPix(deOrcamento: Long, aoVoltar: () -> Unit) {
    val repo = app().repositorio
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    val toasts = rememberOdToasts()
    var r by rememberSaveable(stateSaver = guardarEmJson(RascunhoPix.serializer())) { mutableStateOf(null) }
    var orcamento by remember { mutableStateOf<Orcamento?>(null) }
    LaunchedEffect(deOrcamento) {
        val o = if (deOrcamento > 0) repo.orcamento(deOrcamento) else null
        orcamento = o
        if (r != null) return@LaunchedEffect // voltou depois de o Android recriar a tela
        val padrao = repo.emissoresAgora().firstOrNull { it.padrao }?.dados ?: DadosEmissor()
        val emissor = o?.emissor?.takeIf { !it.vazio } ?: padrao
        r = RascunhoPix.de(emissor).let {
            if (o == null) it
            else it.copy(valor = (o.pagamentos().firstOrNull()?.valor ?: o.total).coerceIn(0, Pix.MAX_VALOR), pagamento = o.pagamentos().firstOrNull()?.nome ?: "Total", descricao = "Orçamento ${o.numero}", identificador = "ORCAMENTO${o.numero}")
        }
    }
    val atual = r ?: return
    val cobranca = atual.cobranca()
    val erro = Pix.erro(cobranca)
    val codigo = remember(cobranca) { if (Pix.erro(cobranca) == null) Pix.montar(cobranca) else null }

    OdTelaApp("Cobrança Pix", aoVoltar = aoVoltar, toasts = toasts) { padding ->
        OdColuna(padding) {
            OdPainel(titulo = "Valor") {
                orcamento?.let { o ->
                    val opcoes = (listOf("Total" to o.total) + o.pagamentos().map { it.nome to it.valor }).filter { it.second > 0 }
                    if (opcoes.size > 1) {
                        OdAjuda("Do orçamento nº ${o.numero}:")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                            opcoes.forEach { (nome, v) -> FilterChip(atual.pagamento == nome && atual.valor == v, { r = atual.copy(valor = v, pagamento = nome) }, { Text("$nome: ${Formatos.moeda(v)}") }) }
                        }
                    }
                }
                CampoMoeda("Valor", atual.valor, { r = atual.copy(valor = it.coerceAtLeast(0)) }, ajuda = if (atual.valor == 0L) "Em branco, quem paga digita o valor." else null)
                Campo("Descrição (opcional)", atual.descricao, { r = atual.copy(descricao = it) },
                    ajuda = Pix.espacoDescricao(cobranca.chave).let { max -> if (Pix.simples(atual.descricao).length > max) "Só os primeiros $max caracteres entram no código." else null })
            }
            OdPainel(titulo = "Quem recebe") {
                val tipos = atual.tipos
                Campo(
                    "Chave Pix", atual.chave, { r = atual.copy(chave = it) }, tipo = TipoCampo.Email,
                    erro = if (atual.chave.isNotBlank() && tipos.isEmpty()) "Não parece uma chave Pix: use CPF, CNPJ, celular com DDD, e-mail ou chave aleatória" else null,
                    ajuda = atual.tipoAtual?.let { "${it.nome}: ${cobranca.chave}" },
                )
                if (tipos.size > 1) {
                    OdAjuda("Esse número serve para mais de um tipo de chave. Qual é?")
                    OdSegmentado(tipos.map { it to it.nome }, atual.tipoAtual ?: tipos.first(), { r = atual.copy(tipo = it) })
                }
                Campo("Nome", atual.nome, { r = atual.copy(nome = it) }, tipo = TipoCampo.Nome, ajuda = if (Pix.simples(atual.nome).length > Pix.MAX_NOME) "No código entram os primeiros ${Pix.MAX_NOME} caracteres." else null)
                Campo("Cidade", atual.cidade, { r = atual.copy(cidade = it) }, tipo = TipoCampo.Nome, ajuda = if (Pix.simples(atual.cidade).length > Pix.MAX_CIDADE) "No código entram os primeiros ${Pix.MAX_CIDADE} caracteres." else null)
            }
            if (codigo == null) OdAjuda("${erro ?: "Confira os dados"} para gerar o código.")
            else {
                val qr = remember(codigo) { QrCode.gerar(codigo) }
                OdPainel(titulo = if (atual.valor > 0) "Pague ${Formatos.moeda(atual.valor)}" else "Pix sem valor definido") {
                    ImagemQr(qr, Modifier.align(Alignment.CenterHorizontally).widthIn(max = 280.dp).fillMaxWidth())
                    SelectionContainer { Text(codigo, style = OdTema.tipografia.uiPequeno, color = OdTema.cores.texto2) }
                    OdBotao("Copiar código", { copiar(contexto, "Pix Copia e Cola", codigo); toasts.mostrar("Código Pix copiado.") }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = OdIcones.Copiar)
                    OdBotao("Compartilhar código", { compartilharTexto(contexto, "Pix Copia e Cola", codigo) }, Modifier.fillMaxWidth(), icone = Icones.Compartilhar)
                    OdBotao("Compartilhar QR Code", {
                        escopo.launch { if (!compartilharImagem(contexto, "QR Code Pix", bitmapQr(qr), codigo)) toasts.mostrar("Não deu para compartilhar a imagem.", OdTipoToast.Erro) }
                    }, Modifier.fillMaxWidth(), icone = Icones.Pix)
                }
            }
            OdAjuda("O código é feito neste aparelho, sem falar com o banco: o app não sabe se o pagamento caiu. Antes de mandar, confira a chave e pague um valor pequeno para testar.")
        }
    }
}

/** QR Code preto no branco, com a margem que os leitores pedem, em qualquer tema. */
@Composable
private fun ImagemQr(qr: QrCode, modifier: Modifier) {
    Canvas(modifier.aspectRatio(1f).clip(RoundedCornerShape(OdRaios.controle)).background(Color.White).semantics { contentDescription = "QR Code do Pix" }) {
        val lado = size.minDimension / (qr.lado + 2 * QrCode.MARGEM)
        for (y in 0 until qr.lado) {
            var x = 0
            while (x < qr.lado) {
                if (!qr.escuro(x, y)) { x++; continue }
                val inicio = x
                while (x < qr.lado && qr.escuro(x, y)) x++
                // Um retângulo por sequência, com uma folga mínima para não aparecer risco entre as linhas.
                drawRect(Color.Black, Offset((inicio + QrCode.MARGEM) * lado, (y + QrCode.MARGEM) * lado), Size((x - inicio) * lado + 0.5f, lado + 0.5f))
            }
        }
    }
}

/** QR Code em imagem, com quadradinhos inteiros de pixels. */
fun bitmapQr(qr: QrCode, escala: Int = 14): Bitmap {
    val modulos = qr.lado + 2 * QrCode.MARGEM
    val lado = modulos * escala
    val cores = IntArray(lado * lado) { i ->
        val x = i % lado / escala - QrCode.MARGEM
        val y = i / lado / escala - QrCode.MARGEM
        if (x in 0 until qr.lado && y in 0 until qr.lado && qr.escuro(x, y)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
    }
    return Bitmap.createBitmap(cores, lado, lado, Bitmap.Config.ARGB_8888)
}
