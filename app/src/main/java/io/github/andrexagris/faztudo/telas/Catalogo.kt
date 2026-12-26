package io.github.andrexagris.faztudo.telas

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.andrexagris.faztudo.dados.Salvo
import io.github.andrexagris.faztudo.logica.Formatos
import io.github.andrexagris.faztudo.logica.ItemCatalogo
import io.github.andrexagris.faztudo.logica.UNIDADES
import io.github.andrexagris.faztudo.ui.Campo
import io.github.andrexagris.faztudo.ui.CampoMoeda
import io.github.andrexagris.faztudo.ui.Icones
import io.github.andrexagris.faztudo.ui.LinhaLista
import io.github.andrexagris.faztudo.ui.LinhasAosPoucos
import io.github.andrexagris.faztudo.ui.LinhaMarcavel
import io.github.andrexagris.faztudo.ui.TipoCampo
import io.github.andrexagris.faztudo.ui.app
import io.github.andrexagris.faztudo.ui.guardarEmJson
import io.github.andrexagris.opendesign.OdAjuda
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdColuna
import io.github.andrexagris.opendesign.OdDialogo
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdFolhaInferior
import io.github.andrexagris.opendesign.OdGrupoConfig
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTelaApp
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import io.github.andrexagris.opendesign.OdTipoToast
import io.github.andrexagris.opendesign.OdVazio
import io.github.andrexagris.opendesign.rememberOdToasts
import kotlinx.coroutines.launch

/** Meus itens e serviços: o que se repete nos orçamentos, com unidade e valor. */
@Composable
fun TelaCatalogo(aoVoltar: () -> Unit, abrir: (Long) -> Unit) {
    val lista by app().repositorio.catalogo.collectAsState(null)
    var busca by rememberSaveable { mutableStateOf("") }
    OdTelaApp("Itens e serviços", aoVoltar = aoVoltar, acoes = { OdBotaoIcone(OdIcones.Somar, "Novo item", { abrir(-1) }) }) { padding ->
        OdColuna(padding) {
            val l = lista ?: return@OdColuna
            if (l.isEmpty()) {
                OdVazio(Icones.Livro, "Catálogo vazio", "Guarde aqui o que você sempre cobra, com unidade e valor, e puxe para o orçamento com um toque.", "Cadastrar item") { abrir(-1) }
                return@OdColuna
            }
            if (l.size > 5) Campo("Buscar", busca, { busca = it }, final = { Icon(Icones.Buscar, null) })
            val achados = filtrarCatalogo(l, busca)
            if (achados.isEmpty()) OdAjuda("Nada encontrado para \"${busca.trim()}\".")
            else OdGrupoConfig(null) {
                LinhasAosPoucos(achados) { c ->
                    LinhaLista(c.dados.descricao, { abrir(c.id) }, Modifier.background(OdTema.cores.superficie), descricao = precoCatalogo(c.dados), icone = Icones.Livro)
                }
            }
        }
    }
}

fun filtrarCatalogo(lista: List<Salvo<ItemCatalogo>>, busca: String): List<Salvo<ItemCatalogo>> {
    val termos = busca.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return lista.filter { c -> val t = c.dados.descricao.lowercase(); termos.all { it in t } }
}

private fun precoCatalogo(c: ItemCatalogo) = "${Formatos.moeda(c.valorUnitario)} por ${c.unidade}"

@Composable
fun TelaItemCatalogo(id: Long, aoVoltar: () -> Unit) {
    val repo = app().repositorio
    val escopo = rememberCoroutineScope()
    val toasts = rememberOdToasts()
    var dados by rememberSaveable(stateSaver = guardarEmJson(ItemCatalogo.serializer())) { mutableStateOf(null) }
    var original by rememberSaveable(stateSaver = guardarEmJson(ItemCatalogo.serializer())) { mutableStateOf(null) }
    var salvando by remember { mutableStateOf(false) }
    var excluir by remember { mutableStateOf(false) }
    var sair by remember { mutableStateOf(false) }
    LaunchedEffect(id) {
        if (dados != null) return@LaunchedEffect
        val c = (if (id > 0) repo.itemCatalogo(id)?.dados else null) ?: ItemCatalogo()
        dados = c; original = c
    }
    val c = dados ?: return
    val alterado = c != original
    fun salvar() {
        if (c.descricao.isBlank()) { toasts.mostrar("Preencha a descrição.", OdTipoToast.Aviso); return }
        if (salvando) return
        salvando = true
        escopo.launch { repo.salvarCatalogo(id.takeIf { it > 0 }, c.copy(descricao = c.descricao.trim())); aoVoltar() }
    }
    BackHandler(alterado) { sair = true }
    OdTelaApp(if (id > 0) "Item ou serviço" else "Novo item ou serviço", aoVoltar = { if (alterado) sair = true else aoVoltar() }, toasts = toasts, acoes = {
        if (id > 0) OdBotaoIcone(OdIcones.Lixeira, "Excluir item", { excluir = true })
        OdBotaoIcone(Icones.Salvar, "Salvar", { salvar() })
    }) { padding ->
        OdColuna(padding) {
            Campo("Descrição", c.descricao, { dados = c.copy(descricao = it) }, tipo = TipoCampo.TextoLongo)
            CampoMoeda("Valor unitário", c.valorUnitario, { dados = c.copy(valorUnitario = it) })
            Text("Unidade", style = OdTema.tipografia.labelLg, color = OdTema.cores.texto2)
            OdSegmentado(UNIDADES.map { it to it }, c.unidade, { dados = c.copy(unidade = it) })
            OdAjuda("Mudar aqui não altera os orçamentos já feitos.")
            OdBotao("Salvar", { salvar() }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = Icones.Salvar)
        }
    }
    if (excluir) OdDialogo("Excluir do catálogo?", "Os orçamentos já feitos não mudam.", "Excluir", {
        escopo.launch { repo.excluirCatalogo(id); excluir = false; aoVoltar() }
    }, { excluir = false }, destrutivo = true)
    if (sair) DialogoSair({ sair = false; salvar() }, { sair = false; aoVoltar() }, { sair = false })
}

/** Escolha de um ou mais itens do catálogo para o orçamento. */
@Composable
fun FolhaCatalogo(lista: List<Salvo<ItemCatalogo>>, aoAdicionar: (List<ItemCatalogo>) -> Unit, aoFechar: () -> Unit) {
    var busca by rememberSaveable { mutableStateOf("") }
    var escolhidos by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    OdFolhaInferior(aoFechar, "Do catálogo") {
        if (lista.isEmpty()) {
            OdAjuda("O catálogo está vazio. Guarde um item do orçamento nele (botão \"Guardar no catálogo\") ou cadastre em Configurações, Itens e serviços.")
            return@OdFolhaInferior
        }
        Column(verticalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
            if (lista.size > 5) Campo("Buscar", busca, { busca = it }, final = { Icon(Icones.Buscar, null) })
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                filtrarCatalogo(lista, busca).forEach { c ->
                    LinhaMarcavel(c.dados.descricao, c.id in escolhidos, { escolhidos = if (c.id in escolhidos) escolhidos - c.id else escolhidos + c.id }, precoCatalogo(c.dados))
                }
            }
            OdBotao(
                if (escolhidos.size > 1) "Adicionar ${escolhidos.size} itens" else "Adicionar", { aoAdicionar(escolhidos.mapNotNull { id -> lista.firstOrNull { it.id == id }?.dados }) },
                Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = OdIcones.Somar, habilitado = escolhidos.isNotEmpty(),
            )
        }
    }
}
