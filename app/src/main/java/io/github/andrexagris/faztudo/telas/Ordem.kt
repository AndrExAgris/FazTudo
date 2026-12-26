package io.github.andrexagris.faztudo.telas

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import io.github.andrexagris.faztudo.logica.Etapa
import io.github.andrexagris.faztudo.logica.Formatos
import io.github.andrexagris.faztudo.logica.OrdemServico
import io.github.andrexagris.faztudo.pdf.PdfOrdem
import io.github.andrexagris.faztudo.ui.Campo
import io.github.andrexagris.faztudo.ui.CampoData
import io.github.andrexagris.faztudo.ui.CampoNumero
import io.github.andrexagris.faztudo.ui.Icones
import io.github.andrexagris.faztudo.ui.LinhaLista
import io.github.andrexagris.faztudo.ui.LinhasAosPoucos
import io.github.andrexagris.faztudo.ui.LinhaMarcavel
import io.github.andrexagris.faztudo.ui.TelaAssinatura
import io.github.andrexagris.faztudo.ui.TipoCampo
import io.github.andrexagris.faztudo.ui.LinhaBotoes
import io.github.andrexagris.faztudo.ui.app
import io.github.andrexagris.faztudo.ui.compartilharPdf
import io.github.andrexagris.faztudo.ui.guardarEmJson
import io.github.andrexagris.faztudo.ui.hoje
import io.github.andrexagris.faztudo.ui.telaApertada
import io.github.andrexagris.opendesign.OdAjuda
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdColuna
import io.github.andrexagris.opendesign.OdDialogo
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdFolhaInferior
import io.github.andrexagris.opendesign.OdGrupoConfig
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdItemFolha
import io.github.andrexagris.opendesign.OdPainel
import io.github.andrexagris.opendesign.OdTelaApp
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import io.github.andrexagris.opendesign.OdTipoToast
import io.github.andrexagris.opendesign.OdVazio
import io.github.andrexagris.opendesign.rememberOdToasts
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Composable
fun TelaOrdens(aoVoltar: () -> Unit, abrir: (Long) -> Unit, deOrcamento: (Long) -> Unit) {
    val repo = app().repositorio
    val itens by repo.ordens.collectAsState(null)
    val salvos by repo.orcamentos.collectAsState(null)
    val orcamentos = salvos.orEmpty()
    val toasts = rememberOdToasts()
    val escopo = rememberCoroutineScope()
    val contexto = LocalContext.current
    var busca by rememberSaveable { mutableStateOf("") }
    var menu by rememberSaveable { mutableStateOf<Long?>(null) }
    var nova by rememberSaveable { mutableStateOf(false) }
    var excluir by remember { mutableStateOf<Long?>(null) }
    // o toque espera os orçamentos carregarem: só então dá para saber se há o que oferecer
    val aoNova = { nova = true }
    LaunchedEffect(nova, salvos) { if (nova && salvos?.isEmpty() == true) { nova = false; abrir(-1) } }
    OdTelaApp("Ordens de serviço", aoVoltar = aoVoltar, toasts = toasts, acoes = { OdBotaoIcone(OdIcones.Somar, "Nova ordem de serviço", aoNova) }) { padding ->
        OdColuna(padding) {
            val lista = itens ?: return@OdColuna
            if (lista.isEmpty()) {
                OdVazio(Icones.Ordem, "Nenhuma ordem de serviço", "Acompanhe o trabalho por etapas e colha a assinatura do cliente no fim. Um orçamento salvo já traz tudo preenchido.", "Nova ordem de serviço", aoNova)
                return@OdColuna
            }
            OdBotao("Nova ordem de serviço", aoNova, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = OdIcones.Somar)
            Campo("Cliente, número ou serviço", busca, { busca = it }, final = { Icon(Icones.Buscar, null) })
            val termos = busca.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
            val filtrados = lista.filter { d -> termos.all { d.busca.contains(it) } }
            if (filtrados.isEmpty()) OdAjuda("Nada encontrado para \"${busca.trim()}\".")
            else OdGrupoConfig(null) {
                LinhasAosPoucos(filtrados) { d ->
                    LinhaLista(
                        "Nº ${d.numero} · ${d.cliente.ifBlank { "Sem nome" }}", { abrir(d.id) }, Modifier.background(OdTema.cores.superficie),
                        descricao = listOf(Formatos.data(d.data), d.andamento).filter { it.isNotEmpty() }.joinToString(" · "),
                    ) { OdBotaoIcone(OdIcones.Mais, "Ações da ordem ${d.numero}", { menu = d.id }) }
                }
            }
        }
    }
    if (nova && orcamentos.isNotEmpty()) OdFolhaInferior({ nova = false }, "Nova ordem de serviço") {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            OdBotao("Em branco", { nova = false; abrir(-1) }, Modifier.fillMaxWidth(), icone = Icones.Editar)
            OdGrupoConfig("Ou a partir de um orçamento") {
                LinhasAosPoucos(orcamentos) { o ->
                    LinhaLista(
                        "Nº ${o.numero} · ${o.nome.ifBlank { "Sem nome" }}", { nova = false; deOrcamento(o.id) }, Modifier.background(OdTema.cores.superficie),
                        descricao = listOfNotNull(Formatos.data(o.data), o.status?.nome).joinToString(" · "),
                    )
                }
            }
        }
    }
    itens?.firstOrNull { it.id == menu }?.let { d ->
        OdFolhaInferior({ menu = null }, "Ordem de serviço nº ${d.numero}", d.cliente.ifBlank { null }) {
            OdItemFolha("Abrir e editar", Icones.Editar, navega = true) { menu = null; abrir(d.id) }
            OdItemFolha("Compartilhar PDF", Icones.Compartilhar) {
                menu = null
                escopo.launch {
                    val o = repo.ordem(d.id) ?: return@launch
                    if (!compartilharPdf(contexto, "Ordem de serviço ${o.numero} ${o.cliente.nome}") { PdfOrdem(it).montar(o) }) toasts.mostrar("Não deu para gerar o PDF.", OdTipoToast.Erro)
                }
            }
            OdItemFolha("Excluir", OdIcones.Lixeira) { menu = null; excluir = d.id }
        }
    }
    excluir?.let { id ->
        OdDialogo("Excluir ordem de serviço?", "Não dá para desfazer.", "Excluir", {
            escopo.launch { repo.excluirOrdem(id); excluir = null; toasts.mostrar("Ordem de serviço excluída.") }
        }, { excluir = null }, destrutivo = true)
    }
}

@Composable
fun TelaOrdem(id: Long, deOrcamento: Long, aoVoltar: () -> Unit, abrirEmissores: () -> Unit) {
    val repo = app().repositorio
    val escopo = rememberCoroutineScope()
    val toasts = rememberOdToasts()
    val contexto = LocalContext.current
    val emissores by repo.emissores.collectAsState(emptyList())
    var o by rememberSaveable(stateSaver = guardarEmJson(OrdemServico.serializer())) { mutableStateOf(null) }
    var original by rememberSaveable(stateSaver = guardarEmJson(OrdemServico.serializer())) { mutableStateOf(null) }
    val trava = remember { Mutex() } // dois toques seguidos em Salvar não criam dois documentos
    var idAtual by rememberSaveable { mutableLongStateOf(id) }
    var sair by remember { mutableStateOf(false) }
    var ocupado by remember { mutableStateOf(false) }
    var assinando by rememberSaveable { mutableStateOf<String?>(null) } // "responsavel" ou "cliente"

    LaunchedEffect(id, deOrcamento) {
        if (o != null) return@LaunchedEffect // voltou depois de o Android recriar a tela
        val base = when {
            id > 0 -> repo.ordem(id)
            deOrcamento > 0 -> repo.orcamento(deOrcamento)?.let { OrdemServico.deOrcamento(it, repo.proximoNumeroOrdem(it.emissorId), hoje()) }
            else -> null
        } ?: run {
            val padrao = repo.emissoresAgora().firstOrNull { it.padrao }
            val e = padrao?.dados ?: DadosEmissor()
            OrdemServico(emissorId = padrao?.id, emissor = e, numero = repo.proximoNumeroOrdem(padrao?.id), abertura = hoje(), assinaturaResponsavel = e.assinatura)
        }
        original = if (id > 0) base else null
        o = base
    }
    val atual = o ?: return
    val alterado = atual != original
    fun mudar(nova: OrdemServico) { o = nova }
    suspend fun gravar() = trava.withLock {
        idAtual = repo.salvarOrdem(idAtual.takeIf { it > 0 }, atual)
        original = atual
    }
    fun salvar(depois: () -> Unit = {}) { escopo.launch { gravar(); toasts.mostrar("Ordem de serviço salva."); depois() } }
    fun pdf() {
        if (ocupado) return
        ocupado = true
        escopo.launch {
            gravar()
            if (!compartilharPdf(contexto, "Ordem de serviço ${atual.numero} ${atual.cliente.nome}") { PdfOrdem(it).montar(atual) }) toasts.mostrar("Não deu para gerar o PDF.", OdTipoToast.Erro)
            ocupado = false
        }
    }

    BackHandler(alterado && assinando == null) { sair = true }
    OdTelaApp((if (telaApertada()) "OS nº " else "Ordem de serviço nº ") + atual.numero, aoVoltar = { if (alterado) sair = true else aoVoltar() }, toasts = toasts, acoes = {
        OdBotaoIcone(Icones.Compartilhar, "Compartilhar PDF", { pdf() })
        OdBotaoIcone(Icones.Salvar, "Salvar", { salvar() })
    }) { padding ->
        OdColuna(padding) {
            Etapas(atual.etapas) { mudar(atual.copy(etapas = it)) }

            OdPainel(titulo = "Serviço") {
                atual.orcamentoNumero?.let { OdAjuda("Do orçamento nº $it, sem os valores.") }
                Campo("O que será feito", atual.servico, { mudar(atual.copy(servico = it)) }, tipo = TipoCampo.TextoLongo, linhas = 3)
                Campo("Observações", atual.observacoes, { mudar(atual.copy(observacoes = it)) }, tipo = TipoCampo.TextoLongo)
            }

            BlocoCliente("Cliente", atual.cliente, { mudar(atual.copy(cliente = it)) }) {
                escopo.launch { repo.salvarCliente(null, atual.cliente.copy(nome = atual.cliente.nome.trim())); toasts.mostrar("Cliente salvo.") }
            }

            BlocoEmissor(atual.emissor, { dados, emissorId ->
                val trocou = emissorId != atual.emissorId
                val daAntiga = atual.assinaturaResponsavel == null || atual.assinaturaResponsavel == atual.emissor.assinatura
                mudar(atual.copy(emissor = dados, emissorId = emissorId, assinaturaResponsavel = if (trocou && daAntiga) dados.assinatura else atual.assinaturaResponsavel))
                if (trocou && idAtual <= 0) escopo.launch { o = o?.copy(numero = repo.proximoNumeroOrdem(emissorId)) }
            }, emissores, abrirEmissores)

            OdPainel(titulo = "Datas") {
                Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                    CampoNumero("Número", atual.numero.toDouble(), { mudar(atual.copy(numero = it?.toInt()?.coerceAtLeast(1) ?: atual.numero)) }, Modifier.weight(0.7f), casas = 0, inteiro = true)
                    CampoData("Abertura", atual.abertura, { mudar(atual.copy(abertura = it ?: hoje())) }, Modifier.weight(1f))
                }
                CampoData("Início (opcional)", atual.inicio, { mudar(atual.copy(inicio = it)) }, opcional = true)
                CampoData("Fim (opcional)", atual.fim, { mudar(atual.copy(fim = it)) }, opcional = true)
            }

            OdPainel(titulo = "Assinaturas") {
                BlocoAssinatura("Cliente", atual.assinaturaCliente, { assinando = "cliente" }, { mudar(atual.copy(assinaturaCliente = null, dataAssinatura = null)) })
                atual.dataAssinatura?.let { OdAjuda("Assinado em ${Formatos.data(it)}.") }
                BlocoAssinatura("Responsável", atual.assinaturaResponsavel, { assinando = "responsavel" }, { mudar(atual.copy(assinaturaResponsavel = null)) },
                    usarSalva = atual.emissor.assinatura?.takeIf { it != atual.assinaturaResponsavel }?.let { s -> { mudar(atual.copy(assinaturaResponsavel = s)) } })
                OdAjuda("Sem assinatura, o PDF sai com a linha em branco para assinar à mão.")
            }

            OdBotao("Salvar", { salvar() }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = Icones.Salvar)
            OdBotao("Compartilhar PDF", { pdf() }, Modifier.fillMaxWidth(), icone = Icones.Compartilhar, carregando = ocupado)
        }
    }
    assinando?.let { quem ->
        TelaAssinatura(if (quem == "cliente") "Assinatura do cliente" else "Assinatura do responsável", { bmp ->
            val nome = repo.imagens.salvar(bmp)
            mudar(if (quem == "cliente") atual.copy(assinaturaCliente = nome, dataAssinatura = hoje()) else atual.copy(assinaturaResponsavel = nome))
            assinando = null
        }, { assinando = null })
    }
    if (sair) DialogoSair({ sair = false; salvar(aoVoltar) }, { sair = false; aoVoltar() }, { sair = false })
}

/** Lista de etapas: marcar, editar, reordenar e excluir. */
@Composable
private fun Etapas(etapas: List<Etapa>, mudar: (List<Etapa>) -> Unit) {
    var nova by rememberSaveable { mutableStateOf("") }
    var editando by rememberSaveable { mutableStateOf<Int?>(null) }
    fun adicionar() { if (nova.isNotBlank()) { mudar(etapas + Etapa(nova.trim())); nova = "" } }
    OdPainel(titulo = "Etapas") {
        if (etapas.isEmpty()) OdAjuda("Divida o trabalho em etapas e marque cada uma quando terminar.")
        else OdAjuda("${etapas.count { it.feita }} de ${etapas.size} feita${if (etapas.size == 1) "" else "s"}")
        etapas.forEachIndexed { i, e ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinhaMarcavel(e.texto, e.feita, { v -> mudar(etapas.mapIndexed { j, x -> if (j == i) x.copy(feita = v) else x }) }, riscada = e.feita, modifier = Modifier.weight(1f))
                OdBotaoIcone(Icones.Editar, "Editar etapa ${e.texto}", { editando = i })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2), verticalAlignment = Alignment.CenterVertically) {
            Campo("Nova etapa", nova, { nova = it }, Modifier.weight(1f))
            OdBotaoIcone(OdIcones.Somar, "Adicionar etapa", { adicionar() }, habilitado = nova.isNotBlank())
        }
    }
    editando?.let { i ->
        val e = etapas.getOrNull(i)
        if (e == null) { editando = null; return@let }
        fun mover(d: Int) {
            val l = etapas.toMutableList(); val x = l.removeAt(i); l.add(i + d, x)
            mudar(l); editando = i + d
        }
        OdFolhaInferior({ editando = null }, "Etapa ${i + 1} de ${etapas.size}") {
            Column(verticalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
                Campo("Etapa", e.texto, { t -> mudar(etapas.mapIndexed { j, x -> if (j == i) x.copy(texto = t) else x }) }, tipo = TipoCampo.TextoLongo)
                LinhaBotoes { m ->
                    OdBotao("Subir", { mover(-1) }, m, tipo = OdTipoBotao.Contornado, icone = Icones.Cima, habilitado = i > 0)
                    OdBotao("Descer", { mover(1) }, m, tipo = OdTipoBotao.Contornado, icone = Icones.Baixo, habilitado = i < etapas.lastIndex)
                }
                LinhaBotoes { m ->
                    OdBotao("Excluir", { mudar(etapas.filterIndexed { j, _ -> j != i }); editando = null }, m, tipo = OdTipoBotao.Destrutivo, icone = OdIcones.Lixeira)
                    OdBotao("Pronto", { editando = null }, m, tipo = OdTipoBotao.Primario, icone = OdIcones.Marca)
                }
            }
        }
    }
}
