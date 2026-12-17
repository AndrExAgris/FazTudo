package io.github.andrexagris.faztudo.telas

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.andrexagris.opendesign.OdRaios
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import io.github.andrexagris.faztudo.logica.Ajuste
import io.github.andrexagris.faztudo.logica.Categoria
import io.github.andrexagris.faztudo.logica.FORMAS_PAGAMENTO
import io.github.andrexagris.faztudo.logica.Formatos
import io.github.andrexagris.faztudo.logica.Item
import io.github.andrexagris.faztudo.logica.Orcamento
import io.github.andrexagris.faztudo.logica.UNIDADES
import io.github.andrexagris.faztudo.pdf.PdfOrcamento
import io.github.andrexagris.faztudo.ui.Campo
import io.github.andrexagris.faztudo.ui.CampoData
import io.github.andrexagris.faztudo.ui.CampoMoeda
import io.github.andrexagris.faztudo.ui.CampoNumero
import io.github.andrexagris.faztudo.ui.Icones
import io.github.andrexagris.faztudo.ui.TipoCampo
import io.github.andrexagris.faztudo.ui.app
import io.github.andrexagris.faztudo.ui.compartilharPdf
import io.github.andrexagris.faztudo.ui.hoje
import io.github.andrexagris.opendesign.OdAjuda
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdColuna
import io.github.andrexagris.opendesign.OdDialogo
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdFolhaInferior
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdPainel
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTelaApp
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import io.github.andrexagris.opendesign.OdTipoToast
import io.github.andrexagris.opendesign.OdToasts
import io.github.andrexagris.opendesign.odClicavel
import io.github.andrexagris.opendesign.rememberOdToasts
import kotlinx.coroutines.launch

@Composable
fun TelaOrcamentos(aoVoltar: () -> Unit, abrir: (Long) -> Unit, duplicar: (Long) -> Unit, emitirRecibo: (Long) -> Unit) {
    val repo = app().repositorio
    val itens by repo.orcamentos.collectAsState(null)
    val toasts = rememberOdToasts()
    val escopo = rememberCoroutineScope()
    val contexto = LocalContext.current
    var excluir by remember { mutableStateOf<Long?>(null) }
    ListaDocumentos(
        "Orçamentos", "Orçamento", Icones.Orcamento, itens, aoVoltar, { abrir(-1) }, { abrir(it.id) },
        listOf(
            AcaoDocumento("Compartilhar PDF", Icones.Compartilhar) { d ->
                escopo.launch {
                    val o = repo.orcamento(d.id) ?: return@launch
                    if (!compartilharPdf(contexto, "Orçamento ${o.numero} ${o.cliente.nome}") { PdfOrcamento(it).montar(o) })
                        toasts.mostrar("Não deu para gerar o PDF.", OdTipoToast.Erro)
                }
            },
            AcaoDocumento("Emitir recibo", Icones.Recibo) { emitirRecibo(it.id) },
            AcaoDocumento("Duplicar", OdIcones.Copiar) { duplicar(it.id) },
            AcaoDocumento("Excluir", OdIcones.Lixeira, perigo = true) { excluir = it.id },
        ),
        toasts, "Monte orçamentos com itens, categorias e totais e mande o PDF para o cliente.",
    )
    excluir?.let { id ->
        OdDialogo("Excluir orçamento?", "Não dá para desfazer.", "Excluir", {
            escopo.launch { repo.excluirOrcamento(id); excluir = null; toasts.mostrar("Orçamento excluído.") }
        }, { excluir = null }, destrutivo = true)
    }
}

@Composable
fun TelaOrcamento(id: Long, duplicarDe: Long, aoVoltar: () -> Unit, abrirEmissores: () -> Unit, emitirRecibo: (Long) -> Unit) {
    val repo = app().repositorio
    val escopo = rememberCoroutineScope()
    val toasts = rememberOdToasts()
    val contexto = LocalContext.current
    val emissores by repo.emissores.collectAsState(emptyList())
    var o by remember { mutableStateOf<Orcamento?>(null) }
    var original by remember { mutableStateOf<Orcamento?>(null) }
    var idAtual by remember { mutableLongStateOf(id) }
    var sair by remember { mutableStateOf(false) }
    var editandoItem by remember { mutableStateOf<Pair<Int, Int>?>(null) } // categoria, item

    LaunchedEffect(id, duplicarDe) {
        val base = when {
            id > 0 -> repo.orcamento(id)
            duplicarDe > 0 -> repo.orcamento(duplicarDe)?.let { it.copy(numero = repo.proximoNumeroOrcamento(it.emissorId), emissao = hoje(), inicio = null, fim = null) }
            else -> null
        } ?: run {
            val padrao = repo.emissoresAgora().firstOrNull { it.padrao }
            Orcamento(emissorId = padrao?.id, emissor = padrao?.dados ?: io.github.andrexagris.faztudo.logica.DadosEmissor(),
                numero = repo.proximoNumeroOrcamento(padrao?.id), emissao = hoje())
        }
        o = base
        original = if (id > 0) base else null
    }
    val atual = o ?: return
    val alterado = atual != original

    fun mudar(novo: Orcamento) { o = novo }
    suspend fun gravar(): Long {
        val novoId = repo.salvarOrcamento(idAtual.takeIf { it > 0 }, atual)
        idAtual = novoId
        original = atual
        return novoId
    }
    fun salvar(depois: (Long) -> Unit = {}) { escopo.launch { val n = gravar(); toasts.mostrar("Orçamento salvo."); depois(n) } }
    fun pdf() = escopo.launch {
        gravar()
        if (!compartilharPdf(contexto, "Orçamento ${atual.numero} ${atual.cliente.nome}") { PdfOrcamento(it).montar(atual) })
            toasts.mostrar("Não deu para gerar o PDF.", OdTipoToast.Erro)
    }

    BackHandler(alterado) { sair = true }
    OdTelaApp("Orçamento nº ${atual.numero}", aoVoltar = { if (alterado) sair = true else aoVoltar() }, toasts = toasts, acoes = {
        OdBotaoIcone(Icones.Compartilhar, "Compartilhar PDF", { pdf() })
        OdBotaoIcone(Icones.Salvar, "Salvar", { salvar() })
    }) { padding ->
        OdColuna(padding) {
            BlocoEmissor(atual.emissor, { dados, emissorId ->
                val trocou = emissorId != atual.emissorId
                mudar(atual.copy(emissor = dados, emissorId = emissorId))
                if (trocou && idAtual <= 0) escopo.launch { o = o?.copy(numero = repo.proximoNumeroOrcamento(emissorId)) }
            }, emissores, abrirEmissores)

            OdPainel(titulo = "Dados do orçamento") {
                Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                    CampoNumero("Número", atual.numero.toDouble(), { mudar(atual.copy(numero = it?.toInt()?.coerceAtLeast(1) ?: atual.numero)) }, Modifier.weight(1f), casas = 0, inteiro = true)
                    CampoNumero("Validade", atual.validadeDias.toDouble(), { mudar(atual.copy(validadeDias = it?.toInt()?.coerceIn(0, 3650) ?: 15)) }, Modifier.weight(1f), casas = 0, sufixo = "dias", inteiro = true)
                }
                CampoData("Data de emissão", atual.emissao, { mudar(atual.copy(emissao = it ?: hoje())) })
                OdAjuda("Válido até ${Formatos.data(atual.validoAte)}. Prazo de execução (opcional):")
                Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                    CampoData("Início", atual.inicio, { mudar(atual.copy(inicio = it)) }, Modifier.weight(1f), opcional = true)
                    CampoData("Fim", atual.fim, { mudar(atual.copy(fim = it)) }, Modifier.weight(1f), opcional = true)
                }
            }

            BlocoCliente("Cliente", atual.cliente, { mudar(atual.copy(cliente = it)) }) {
                escopo.launch { repo.salvarCliente(null, atual.cliente.copy(nome = atual.cliente.nome.trim())); toasts.mostrar("Cliente salvo.") }
            }

            Itens(atual, ::mudar) { c, i -> editandoItem = c to i }
            Totais(atual, ::mudar)

            OdPainel(titulo = "Condições") {
                Campo("Forma de pagamento", atual.pagamento, { mudar(atual.copy(pagamento = it)) }, tipo = TipoCampo.TextoLongo)
                Atalhos(FORMAS_PAGAMENTO) { f -> mudar(atual.copy(pagamento = juntar(atual.pagamento, f))) }
                Campo("Observações", atual.observacoes, { mudar(atual.copy(observacoes = it)) }, tipo = TipoCampo.TextoLongo, linhas = 3)
            }

            OdBotao("Salvar", { salvar() }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = Icones.Salvar)
            Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                OdBotao("PDF", { pdf() }, Modifier.weight(1f), icone = Icones.Compartilhar)
                OdBotao("Emitir recibo", { salvar { emitirRecibo(it) } }, Modifier.weight(1f), icone = Icones.Recibo)
            }
        }
    }

    editandoItem?.let { (ci, ii) ->
        val item = atual.categorias.getOrNull(ci)?.itens?.getOrNull(ii)
        if (item == null) editandoItem = null
        else FolhaItem(item, { novo -> mudar(atual.trocarItem(ci, ii, novo)) }, {
            mudar(atual.removerItem(ci, ii)); editandoItem = null
        }) { editandoItem = null }
    }
    if (sair) DialogoSair({ sair = false; salvar { aoVoltar() } }, { sair = false; aoVoltar() }, { sair = false })
}

fun juntar(texto: String, extra: String) = if (texto.isBlank()) extra else texto.trimEnd().trimEnd(',', '.') + ", " + extra.lowercase()

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Atalhos(opcoes: List<String>, aoEscolher: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
        opcoes.forEach { f -> FilterChip(false, { aoEscolher(f) }, { Text(f) }) }
    }
}

// ───────────── Edição imutável das categorias e itens ─────────────

private fun Orcamento.comCategoria(ci: Int, f: (Categoria) -> Categoria) = copy(categorias = categorias.mapIndexed { i, c -> if (i == ci) f(c) else c })
fun Orcamento.trocarItem(ci: Int, ii: Int, item: Item) = comCategoria(ci) { c -> c.copy(itens = c.itens.mapIndexed { i, it -> if (i == ii) item else it }) }
fun Orcamento.removerItem(ci: Int, ii: Int) = comCategoria(ci) { c -> c.copy(itens = c.itens.filterIndexed { i, _ -> i != ii }) }
private fun Orcamento.moverItem(ci: Int, ii: Int, d: Int) = comCategoria(ci) { c ->
    val l = c.itens.toMutableList(); val j = ii + d
    if (j in l.indices) { val t = l[ii]; l[ii] = l[j]; l[j] = t }
    c.copy(itens = l)
}
private fun Orcamento.adicionarItem(ci: Int) = comCategoria(ci) { c -> c.copy(itens = c.itens + Item()) }

@Composable
private fun Itens(o: Orcamento, mudar: (Orcamento) -> Unit, editar: (Int, Int) -> Unit) {
    val c = OdTema.cores
    o.categorias.forEachIndexed { ci, cat ->
        OdPainel(titulo = if (o.comCategorias) null else "Itens") {
            if (o.comCategorias) Row(verticalAlignment = Alignment.CenterVertically) {
                Campo("Nome da categoria", cat.nome, { n -> mudar(o.copy(categorias = o.categorias.mapIndexed { i, x -> if (i == ci) x.copy(nome = n) else x })) }, Modifier.weight(1f), tipo = TipoCampo.Nome)
                if (ci > 0) OdBotaoIcone(Icones.Cima, "Subir categoria", {
                    val l = o.categorias.toMutableList(); val t = l[ci]; l[ci] = l[ci - 1]; l[ci - 1] = t; mudar(o.copy(categorias = l))
                })
                OdBotaoIcone(OdIcones.Lixeira, "Excluir categoria ${cat.nome}", {
                    val resto = o.categorias.filterIndexed { i, _ -> i != ci }
                    // a última categoria volta a ser a tabela única, sem nome
                    mudar(o.copy(categorias = resto.ifEmpty { listOf(Categoria()) }.let { if (it.size == 1) listOf(it[0].copy(nome = if (resto.isEmpty()) "" else it[0].nome)) else it }))
                })
            }
            if (cat.itens.isEmpty()) OdAjuda("Nenhum item ainda.")
            cat.itens.forEachIndexed { ii, item ->
                Row(
                    Modifier.fillMaxWidth().background(c.superficieAlta, RoundedCornerShape(OdRaios.controle)).odClicavel({ editar(ci, ii) }),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f).padding(OdEspacos.e3)) {
                        Text(item.descricao.ifBlank { "Item sem descrição" }, style = OdTema.tipografia.uiMedio, color = if (item.descricao.isBlank()) c.texto3 else c.texto, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${Formatos.numeroCurto(item.quantidade)} ${item.unidade} × ${Formatos.moeda(item.valorUnitario)} = ${Formatos.moeda(item.total)}",
                            style = OdTema.tipografia.uiPequeno, color = c.texto2,
                        )
                    }
                    if (ii > 0) OdBotaoIcone(Icones.Cima, "Subir item", { mudar(o.moverItem(ci, ii, -1)) })
                    if (ii < cat.itens.lastIndex) OdBotaoIcone(Icones.Baixo, "Descer item", { mudar(o.moverItem(ci, ii, 1)) })
                }
            }
            OdBotao("Adicionar item", {
                val novo = o.adicionarItem(ci); mudar(novo); editar(ci, novo.categorias[ci].itens.lastIndex)
            }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Contornado, icone = OdIcones.Somar)
            if (o.comCategorias) Text("Subtotal: ${Formatos.moeda(cat.subtotal)}", style = OdTema.tipografia.uiMedio, color = c.texto, modifier = Modifier.align(Alignment.End))
        }
    }
    OdBotao("Adicionar categoria", {
        val cats = if (o.comCategorias) o.categorias else listOf(o.categorias[0].copy(nome = "Categoria 1"))
        mudar(o.copy(categorias = cats + Categoria("Categoria ${cats.size + 1}")))
    }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Terciario, icone = Icones.Pasta)
    if (!o.comCategorias) OdAjuda("Categorias separam o orçamento em seções com subtotal, como Fabricação e Instalação.")
}

@Composable
private fun FolhaItem(item: Item, aoMudar: (Item) -> Unit, aoExcluir: () -> Unit, aoFechar: () -> Unit) {
    OdFolhaInferior(aoFechar, "Item") {
        Column(Modifier.padding(bottom = OdEspacos.e4), verticalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
            Campo("Descrição", item.descricao, { aoMudar(item.copy(descricao = it)) }, tipo = TipoCampo.TextoLongo)
            Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                CampoNumero("Quantidade", item.quantidade, { aoMudar(item.copy(quantidade = it ?: 0.0)) }, Modifier.weight(1f))
                CampoMoeda("Valor unitário", item.valorUnitario, { aoMudar(item.copy(valorUnitario = it)) }, Modifier.weight(1.4f))
            }
            Text("Unidade", style = OdTema.tipografia.labelLg, color = OdTema.cores.texto2)
            OdSegmentado(UNIDADES.map { it to it }, item.unidade, { aoMudar(item.copy(unidade = it)) })
            Text("Total: ${Formatos.moeda(item.total)}", style = OdTema.tipografia.uiSubtitulo, color = OdTema.cores.texto)
            Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                OdBotao("Excluir", aoExcluir, Modifier.weight(1f), tipo = OdTipoBotao.Destrutivo, icone = OdIcones.Lixeira)
                OdBotao("Pronto", aoFechar, Modifier.weight(1f), tipo = OdTipoBotao.Primario, icone = OdIcones.Marca)
            }
        }
    }
}

@Composable
private fun Totais(o: Orcamento, mudar: (Orcamento) -> Unit) {
    OdPainel(titulo = "Totais") {
        LinhaValor("Subtotal", Formatos.moeda(o.subtotal))
        CampoAjuste("Desconto", o.desconto, nomeEditavel = false) { mudar(o.copy(desconto = it)) }
        CampoAjuste("Taxa", o.taxa, nomeEditavel = true) { mudar(o.copy(taxa = it)) }
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            Campo("Nome do imposto", o.imposto.nome, { mudar(o.copy(imposto = o.imposto.copy(nome = it))) }, Modifier.weight(1.3f), tipo = TipoCampo.Nome)
            CampoNumero("Sobre o subtotal", o.imposto.taxa.takeIf { it != 0.0 }, { mudar(o.copy(imposto = o.imposto.copy(taxa = it ?: 0.0, percentual = true))) }, Modifier.weight(1f), casas = 2, sufixo = "%")
        }
        if (o.desconto.ativo) LinhaValor("Desconto", "− " + Formatos.moeda(o.valorDesconto))
        if (o.taxa.ativo) LinhaValor(o.taxa.nome.ifBlank { "Taxa" }, Formatos.moeda(o.valorTaxa))
        if (o.imposto.taxa != 0.0) LinhaValor(o.imposto.nome.ifBlank { "Imposto" }, Formatos.moeda(o.valorImposto))
        LinhaValor("Total", Formatos.moeda(o.total), destaque = true)
    }
}

@Composable
fun LinhaValor(rotulo: String, valor: String, destaque: Boolean = false) {
    val t = if (destaque) OdTema.tipografia.titleLg else OdTema.tipografia.ui
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(rotulo, style = t, color = if (destaque) OdTema.cores.texto else OdTema.cores.texto2, modifier = Modifier.weight(1f))
        Text(valor, style = t, color = OdTema.cores.texto)
    }
}

@Composable
private fun CampoAjuste(rotulo: String, a: Ajuste, nomeEditavel: Boolean, aoMudar: (Ajuste) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
        if (nomeEditavel) Campo("Nome da $rotulo".lowercase().replaceFirstChar { it.uppercase() } + " (ex.: Deslocamento)", a.nome, { aoMudar(a.copy(nome = it)) }, tipo = TipoCampo.Nome)
        Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2), verticalAlignment = Alignment.CenterVertically) {
            OdSegmentado(listOf(true to "%", false to "R$"), a.percentual, { aoMudar(a.copy(percentual = it)) }, Modifier.weight(0.8f))
            if (a.percentual) CampoNumero(if (nomeEditavel) a.nome.ifBlank { rotulo } else rotulo, a.taxa.takeIf { it != 0.0 }, { aoMudar(a.copy(taxa = it ?: 0.0)) }, Modifier.weight(1.4f), casas = 2, sufixo = "%")
            else CampoMoeda(if (nomeEditavel) a.nome.ifBlank { rotulo } else rotulo, a.valor, { aoMudar(a.copy(valor = it)) }, Modifier.weight(1.4f))
        }
    }
}
