package io.github.andrexagris.faztudo.telas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.andrexagris.faztudo.dados.ResumoDocumento
import io.github.andrexagris.faztudo.logica.Formatos
import io.github.andrexagris.faztudo.logica.StatusOrcamento
import io.github.andrexagris.faztudo.ui.Campo
import io.github.andrexagris.faztudo.ui.Icones
import io.github.andrexagris.faztudo.ui.LinhaLista
import io.github.andrexagris.faztudo.ui.LinhasAosPoucos
import io.github.andrexagris.opendesign.OdAjuda
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdColuna
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdFolhaInferior
import io.github.andrexagris.opendesign.OdGrupoConfig
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdItemFolha
import io.github.andrexagris.opendesign.OdTelaApp
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import io.github.andrexagris.opendesign.OdToasts
import io.github.andrexagris.opendesign.OdVazio

/** Ação do menu de um documento salvo. */
data class AcaoDocumento(val nome: String, val icone: ImageVector, val navega: Boolean = false, val agir: (ResumoDocumento) -> Unit)

/** Filtro por situação, em fichas; tocar na escolhida volta para todos. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FiltroStatus(itens: List<ResumoDocumento>, atual: StatusOrcamento?, escolher: (StatusOrcamento?) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
        FilterChip(atual == null, { escolher(null) }, { Text("Todos (${itens.size})") })
        StatusOrcamento.entries.forEach { s ->
            val n = itens.count { it.status == s }
            if (n > 0 || atual == s) FilterChip(atual == s, { escolher(if (atual == s) null else s) }, { Text("${s.plural} ($n)") })
        }
    }
}

/** Lista de documentos salvos com busca, filtro por situação (nos que têm), botão de novo e menu de ações por item. */
@Composable
fun ListaDocumentos(
    titulo: String,
    tipo: String, // "Orçamento" ou "Recibo"
    icone: ImageVector,
    itens: List<ResumoDocumento>?,
    aoVoltar: () -> Unit,
    aoNovo: () -> Unit,
    aoAbrir: (ResumoDocumento) -> Unit,
    acoes: List<AcaoDocumento>,
    toasts: OdToasts,
    textoVazio: String,
) {
    var busca by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf<StatusOrcamento?>(null) }
    var menu by rememberSaveable { mutableStateOf<Long?>(null) }
    OdTelaApp(titulo, aoVoltar = aoVoltar, toasts = toasts, acoes = { OdBotaoIcone(OdIcones.Somar, "Novo ${tipo.lowercase()}", aoNovo) }) { padding ->
        OdColuna(padding) {
            val lista = itens ?: return@OdColuna
            if (lista.isEmpty()) {
                OdVazio(icone, "Nenhum ${tipo.lowercase()} salvo", textoVazio, "Novo ${tipo.lowercase()}", aoNovo)
                return@OdColuna
            }
            OdBotao("Novo ${tipo.lowercase()}", aoNovo, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = OdIcones.Somar)
            Campo("Cliente, número ou item", busca, { busca = it }, final = { Icon(Icones.Buscar, null) })
            val comStatus = lista.any { it.status != null }
            val filtro = status.takeIf { comStatus }
            if (comStatus) FiltroStatus(lista, filtro) { status = it }
            val termos = busca.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
            val filtrados = lista.filter { d -> (filtro == null || d.status == filtro) && termos.all { d.busca.contains(it) } }
            if (filtrados.isEmpty()) OdAjuda(if (termos.isEmpty()) "Nenhum ${tipo.lowercase()} nessa situação." else "Nada encontrado para \"${busca.trim()}\".")
            else OdGrupoConfig(null) {
                LinhasAosPoucos(filtrados) { d ->
                    LinhaLista(
                        "Nº ${d.numero} · ${d.nome.ifBlank { "Sem nome" }}", { aoAbrir(d) },
                        Modifier.background(OdTema.cores.superficie),
                        descricao = listOfNotNull(Formatos.data(d.data), d.status?.nome).joinToString(" · "), valor = Formatos.moeda(d.valor),
                    ) { OdBotaoIcone(OdIcones.Mais, "Ações do ${tipo.lowercase()} ${d.numero}", { menu = d.id }) }
                }
            }
        }
    }
    val escolhido = itens?.firstOrNull { it.id == menu }
    if (escolhido != null) OdFolhaInferior({ menu = null }, "$tipo nº ${escolhido.numero}", escolhido.nome.ifBlank { null }) {
        OdItemFolha("Abrir e editar", Icones.Editar, navega = true) { menu = null; aoAbrir(escolhido) }
        acoes.forEach { a -> OdItemFolha(a.nome, a.icone, navega = a.navega) { menu = null; a.agir(escolhido) } }
    }
}
