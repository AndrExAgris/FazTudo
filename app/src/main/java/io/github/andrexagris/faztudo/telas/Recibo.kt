package io.github.andrexagris.faztudo.telas

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import io.github.andrexagris.faztudo.logica.DadosEmissor
import io.github.andrexagris.faztudo.logica.Extenso
import io.github.andrexagris.faztudo.logica.FORMAS_PAGAMENTO
import io.github.andrexagris.faztudo.logica.Recibo
import io.github.andrexagris.faztudo.pdf.PdfRecibo
import io.github.andrexagris.faztudo.ui.Campo
import io.github.andrexagris.faztudo.ui.CampoData
import io.github.andrexagris.faztudo.ui.CampoMoeda
import io.github.andrexagris.faztudo.ui.CampoNumero
import io.github.andrexagris.faztudo.ui.Icones
import io.github.andrexagris.faztudo.ui.TelaAssinatura
import io.github.andrexagris.faztudo.ui.TipoCampo
import io.github.andrexagris.faztudo.ui.app
import io.github.andrexagris.faztudo.ui.compartilharPdf
import io.github.andrexagris.faztudo.ui.guardarEmJson
import io.github.andrexagris.faztudo.ui.hoje
import io.github.andrexagris.opendesign.OdAjuda
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdColuna
import io.github.andrexagris.opendesign.OdDialogo
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdGrupoConfig
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdLinhaInterruptor
import io.github.andrexagris.opendesign.OdPainel
import io.github.andrexagris.opendesign.OdTelaApp
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import io.github.andrexagris.opendesign.OdTipoToast
import io.github.andrexagris.opendesign.rememberOdToasts
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val VALOR_MAXIMO = 999_999_999_999_99L

@Composable
fun TelaRecibos(aoVoltar: () -> Unit, abrir: (Long) -> Unit, duplicar: (Long) -> Unit) {
    val app = app()
    val repo = app.repositorio
    val itens by repo.recibos.collectAsState(null)
    val toasts = rememberOdToasts()
    val escopo = rememberCoroutineScope()
    val contexto = LocalContext.current
    var excluir by remember { mutableStateOf<Long?>(null) }
    ListaDocumentos(
        "Recibos", "Recibo", Icones.Recibo, itens, aoVoltar, { abrir(-1) }, { abrir(it.id) },
        listOf(
            AcaoDocumento("Compartilhar PDF", Icones.Compartilhar) { d ->
                escopo.launch {
                    val r = repo.recibo(d.id) ?: return@launch
                    if (!compartilharPdf(contexto, "Recibo ${r.numero} ${r.pagador.nome}") { listOf(PdfRecibo(it).montar(r, app.ajustes.formatoRecibo)) })
                        toasts.mostrar("Não deu para gerar o PDF.", OdTipoToast.Erro)
                }
            },
            AcaoDocumento("Duplicar", OdIcones.Copiar) { duplicar(it.id) },
            AcaoDocumento("Excluir", OdIcones.Lixeira) { excluir = it.id },
        ),
        toasts, "Faça recibos com valor por extenso e assinatura. Um orçamento salvo também vira recibo com um toque.",
    )
    excluir?.let { id ->
        OdDialogo("Excluir recibo?", "Não dá para desfazer.", "Excluir", {
            escopo.launch { repo.excluirRecibo(id); excluir = null; toasts.mostrar("Recibo excluído.") }
        }, { excluir = null }, destrutivo = true)
    }
}

@Composable
fun TelaRecibo(id: Long, duplicarDe: Long, deOrcamento: Long, aoVoltar: () -> Unit, abrirEmissores: () -> Unit) {
    val app = app()
    val repo = app.repositorio
    val escopo = rememberCoroutineScope()
    val toasts = rememberOdToasts()
    val contexto = LocalContext.current
    val emissores by repo.emissores.collectAsState(emptyList())
    var r by rememberSaveable(stateSaver = guardarEmJson(Recibo.serializer())) { mutableStateOf(null) }
    var original by rememberSaveable(stateSaver = guardarEmJson(Recibo.serializer())) { mutableStateOf(null) }
    val trava = remember { Mutex() } // dois toques seguidos em Salvar não criam dois documentos
    var idAtual by rememberSaveable { mutableLongStateOf(id) }
    var sair by remember { mutableStateOf(false) }
    var assinando by rememberSaveable { mutableStateOf<String?>(null) } // "recebedor" ou "pagador"

    LaunchedEffect(id, duplicarDe, deOrcamento) {
        if (r != null) return@LaunchedEffect // voltou depois de o Android recriar a tela
        val base = when {
            id > 0 -> repo.recibo(id)
            duplicarDe > 0 -> repo.recibo(duplicarDe)?.let {
                it.copy(numero = repo.proximoNumeroRecibo(it.emissorId), dataEmissao = hoje(), dataPagamento = hoje(), assinaturaPagador = null)
            }
            deOrcamento > 0 -> repo.orcamento(deOrcamento)?.let { o ->
                Recibo.deOrcamento(o, repo.proximoNumeroRecibo(o.emissorId), hoje(), app.ajustes.rodapeRecibo)
                    .copy(assinaturaRecebedor = o.emissor.assinatura)
            }
            else -> null
        } ?: run {
            val padrao = repo.emissoresAgora().firstOrNull { it.padrao }
            val e = padrao?.dados ?: DadosEmissor()
            Recibo(
                emissorId = padrao?.id, emissor = e, numero = repo.proximoNumeroRecibo(padrao?.id), dataPagamento = hoje(), dataEmissao = hoje(),
                local = e.cidadeUf, rodape = app.ajustes.rodapeRecibo, assinaturaRecebedor = e.assinatura,
            )
        }
        r = base
        original = if (id > 0) base else null
    }
    val atual = r ?: return
    val alterado = atual != original
    fun mudar(novo: Recibo) { r = novo }

    suspend fun gravar() = trava.withLock {
        idAtual = repo.salvarRecibo(idAtual.takeIf { it > 0 }, atual)
        original = atual
    }
    fun salvar(depois: () -> Unit = {}) { escopo.launch { gravar(); toasts.mostrar("Recibo salvo."); depois() } }
    fun pdf() = escopo.launch {
        gravar()
        if (!compartilharPdf(contexto, "Recibo ${atual.numero} ${atual.pagador.nome}") { listOf(PdfRecibo(it).montar(atual, app.ajustes.formatoRecibo)) })
            toasts.mostrar("Não deu para gerar o PDF.", OdTipoToast.Erro)
    }

    BackHandler(alterado && assinando == null) { sair = true }
    OdTelaApp("Recibo nº ${atual.numero}", aoVoltar = { if (alterado) sair = true else aoVoltar() }, toasts = toasts, acoes = {
        OdBotaoIcone(Icones.Compartilhar, "Compartilhar PDF", { pdf() })
        OdBotaoIcone(Icones.Salvar, "Salvar", { salvar() })
    }) { padding ->
        OdColuna(padding) {
            BlocoEmissor(atual.emissor, { dados, emissorId ->
                val trocou = emissorId != atual.emissorId
                var novo = atual.copy(emissor = dados, emissorId = emissorId)
                if (trocou) {
                    // assinatura salva do novo emissor e a cidade dele, se ainda não havia
                    if (atual.assinaturaRecebedor == null || atual.assinaturaRecebedor == atual.emissor.assinatura) novo = novo.copy(assinaturaRecebedor = dados.assinatura)
                    if (atual.local.isBlank() || atual.local == atual.emissor.cidadeUf) novo = novo.copy(local = dados.cidadeUf)
                }
                mudar(novo)
                if (trocou && idAtual <= 0) escopo.launch { r = r?.copy(numero = repo.proximoNumeroRecibo(emissorId)) }
            }, emissores, abrirEmissores)

            BlocoCliente("Pagador", atual.pagador, { mudar(atual.copy(pagador = it)) }) {
                escopo.launch { repo.salvarCliente(null, atual.pagador.copy(nome = atual.pagador.nome.trim())); toasts.mostrar("Cliente salvo.") }
            }

            OdPainel(titulo = "Valor") {
                CampoMoeda("Valor", atual.valor, { v ->
                    val valor = v.coerceIn(0, VALOR_MAXIMO)
                    mudar(atual.copy(valor = valor, extenso = if (atual.extensoEditado) atual.extenso else if (valor > 0) Extenso.reais(valor) else ""))
                })
                Campo("Valor por extenso", atual.extenso, { mudar(atual.copy(extenso = it, extensoEditado = true)) }, tipo = TipoCampo.TextoLongo)
                if (atual.extensoEditado) OdBotao("Gerar o extenso de novo", {
                    mudar(atual.copy(extenso = if (atual.valor > 0) Extenso.reais(atual.valor) else "", extensoEditado = false))
                }, tipo = OdTipoBotao.Terciario, icone = OdIcones.Refazer)
                Campo("Referente a", atual.referente, { mudar(atual.copy(referente = it)) }, tipo = TipoCampo.TextoLongo)
            }

            OdPainel(titulo = "Pagamento") {
                Campo("Forma de pagamento", atual.pagamento, { mudar(atual.copy(pagamento = it)) })
                Atalhos(FORMAS_PAGAMENTO) { mudar(atual.copy(pagamento = juntar(atual.pagamento, it))) }
                CampoData("Data do pagamento", atual.dataPagamento.takeIf { it != 0L }, { mudar(atual.copy(dataPagamento = it ?: 0L)) }, opcional = true)
                Campo("Período do serviço (opcional)", atual.periodo, { mudar(atual.copy(periodo = it)) }, ajuda = "Ex.: 01/12 a 15/12/2026")
            }

            OdPainel(titulo = "Emissão") {
                Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                    CampoNumero("Número", atual.numero.toDouble(), { mudar(atual.copy(numero = it?.toInt()?.coerceAtLeast(1) ?: atual.numero)) }, Modifier.weight(0.7f), casas = 0, inteiro = true)
                    CampoData("Data", atual.dataEmissao, { mudar(atual.copy(dataEmissao = it ?: hoje())) }, Modifier.weight(1f))
                }
                Campo("Local", atual.local, { mudar(atual.copy(local = it)) }, tipo = TipoCampo.Nome, ajuda = "Cidade/UF que aparece antes da data")
                Campo("Observações", atual.observacoes, { mudar(atual.copy(observacoes = it)) }, tipo = TipoCampo.TextoLongo)
            }

            OdPainel(titulo = "Assinaturas") {
                BlocoAssinatura("Recebedor", atual.assinaturaRecebedor, { assinando = "recebedor" }, { mudar(atual.copy(assinaturaRecebedor = null)) },
                    usarSalva = atual.emissor.assinatura?.takeIf { it != atual.assinaturaRecebedor }?.let { s -> { mudar(atual.copy(assinaturaRecebedor = s)) } })
                BlocoAssinatura("Pagador", atual.assinaturaPagador, { assinando = "pagador" }, { mudar(atual.copy(assinaturaPagador = null)) })
                OdAjuda("Sem assinatura, o PDF sai com a linha em branco para assinar à mão.")
            }

            OdGrupoConfig(null) {
                OdLinhaInterruptor("Aviso de nota fiscal", atual.rodape, { mudar(atual.copy(rodape = it)) }, "\"Este recibo não substitui nota fiscal.\"")
            }

            OdBotao("Salvar", { salvar() }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = Icones.Salvar)
            OdBotao("Compartilhar PDF", { pdf() }, Modifier.fillMaxWidth(), icone = Icones.Compartilhar)
        }
    }
    assinando?.let { quem ->
        TelaAssinatura(if (quem == "recebedor") "Assinatura de quem recebe" else "Assinatura de quem paga", { bmp ->
            val nome = repo.imagens.salvar(bmp)
            mudar(if (quem == "recebedor") atual.copy(assinaturaRecebedor = nome) else atual.copy(assinaturaPagador = nome))
            assinando = null
        }, { assinando = null })
    }
    if (sair) DialogoSair({ sair = false; salvar(aoVoltar) }, { sair = false; aoVoltar() }, { sair = false })
}

@Composable
fun BlocoAssinatura(quem: String, arquivo: String?, assinar: () -> Unit, remover: () -> Unit, usarSalva: (() -> Unit)? = null) {
    Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3), verticalAlignment = Alignment.CenterVertically) {
        MiniImagem(arquivo, 56, larga = true)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(OdEspacos.e1)) {
            Text(quem, style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
            OdBotao(if (arquivo == null) "Assinar" else "Assinar de novo", assinar, tipo = OdTipoBotao.Contornado, icone = Icones.Assinatura)
            if (usarSalva != null) OdBotao("Usar a salva", usarSalva, tipo = OdTipoBotao.Terciario)
            if (arquivo != null) OdBotao("Remover", remover, tipo = OdTipoBotao.Terciario)
        }
    }
}
