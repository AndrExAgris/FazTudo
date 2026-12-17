package io.github.andrexagris.faztudo.telas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.andrexagris.faztudo.dados.ResumoDocumento
import io.github.andrexagris.faztudo.logica.Formatos
import io.github.andrexagris.faztudo.ui.Campo
import io.github.andrexagris.faztudo.ui.Icones
import io.github.andrexagris.faztudo.ui.LinhaLista
import io.github.andrexagris.opendesign.OdAjuda
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdColuna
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
data class AcaoDocumento(val nome: String, val icone: ImageVector, val perigo: Boolean = false, val agir: (ResumoDocumento) -> Unit)

/** Lista de documentos salvos com busca, botão de novo e menu de ações por item. */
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
    var menu by rememberSaveable { mutableStateOf<Long?>(null) }
    OdTelaApp(titulo, aoVoltar = aoVoltar, toasts = toasts, acoes = { OdBotaoIcone(OdIcones.Somar, "Novo ${tipo.lowercase()}", aoNovo) }) { padding ->
        OdColuna(padding) {
            val lista = itens ?: return@OdColuna
            if (lista.isEmpty()) {
                OdVazio(icone, "Nenhum ${tipo.lowercase()} salvo", textoVazio, "Novo ${tipo.lowercase()}", aoNovo)
                return@OdColuna
            }
            OdBotao("Novo ${tipo.lowercase()}", aoNovo, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = OdIcones.Somar)
            Campo("Buscar por cliente, número ou item", busca, { busca = it }, final = { Icon(Icones.Buscar, null) })
            val termos = busca.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
            val filtrados = lista.filter { d -> termos.all { d.busca.contains(it) } }
            if (filtrados.isEmpty()) OdAjuda("Nada encontrado para \"$busca\".")
            else OdGrupoConfig(null) {
                filtrados.forEach { d ->
                    LinhaLista(
                        "Nº ${d.numero} · ${d.nome.ifBlank { "Sem nome" }}", { aoAbrir(d) },
                        Modifier.background(OdTema.cores.superficie),
                        descricao = Formatos.data(d.data), valor = Formatos.moeda(d.valor),
                    ) { OdBotaoIcone(OdIcones.Mais, "Ações do $tipo ${d.numero}", { menu = d.id }) }
                }
            }
        }
    }
    val escolhido = itens?.firstOrNull { it.id == menu }
    if (escolhido != null) OdFolhaInferior({ menu = null }, "$tipo nº ${escolhido.numero}", escolhido.nome.ifBlank { null }) {
        OdItemFolha("Abrir e editar", Icones.Editar, navega = true) { menu = null; aoAbrir(escolhido) }
        acoes.forEach { a -> OdItemFolha(a.nome, a.icone) { menu = null; a.agir(escolhido) } }
    }
}
