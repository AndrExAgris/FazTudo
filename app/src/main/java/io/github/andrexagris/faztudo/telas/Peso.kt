package io.github.andrexagris.faztudo.telas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import io.github.andrexagris.faztudo.logica.Metal
import io.github.andrexagris.faztudo.logica.Peca
import io.github.andrexagris.faztudo.logica.Perfil
import io.github.andrexagris.faztudo.ui.Icones
import io.github.andrexagris.faztudo.ui.LinhaLista
import io.github.andrexagris.faztudo.ui.app
import io.github.andrexagris.faztudo.ui.compartilharTexto
import io.github.andrexagris.opendesign.OdAjuda
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdColuna
import io.github.andrexagris.opendesign.OdDialogo
import io.github.andrexagris.opendesign.OdGrupoConfig
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdResultado
import io.github.andrexagris.opendesign.OdTelaApp
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import io.github.andrexagris.opendesign.OdVazio
import io.github.andrexagris.opendesign.rememberOdToasts
import io.github.andrexagris.opendesign.odCorCategoria
import io.github.andrexagris.opendesign.odFamiliaCategoria
import kotlinx.coroutines.launch

const val AVISO_PESO = "O peso é uma estimativa: o próprio fabricante trabalha com tolerância (a Gerdau admite 6% no vergalhão, por exemplo)."

/** "Barra redonda 1\" (25,4 mm)", "Tela soldada Q 138 · malha 10 × 10 cm, fio 4,2", "Perfil customizado: Trilho" */
fun descreverPeca(p: Peca): String {
    val perfil = Perfil.deId(p.perfil)
    if (perfil == Perfil.Customizado) return "Perfil customizado: ${p.customizado?.nome ?: ""}"
    val nome = perfil?.nome ?: p.perfil
    val medidas = if (p.bitola == null && perfil != null) descreverMedidas(perfil, p.medidas)?.lowercase() else null
    return listOfNotNull(nome, p.bitola, medidas).joinToString(" ")
}

@Composable
fun TelaPeso(aoVoltar: () -> Unit, abrirPeca: (Long) -> Unit) {
    val app = app()
    val repo = app.repositorio
    val pecas by repo.pecas.collectAsState(null)
    val escopo = rememberCoroutineScope()
    val contexto = LocalContext.current
    val toasts = rememberOdToasts()
    var limpar by remember { mutableStateOf(false) }
    val adicionar = { abrirPeca(-1) }
    fun material(p: Peca) = nomeMaterial(p.material, p.densidade, app.bitolas)
    OdTelaApp("Peso de metal", aoVoltar = aoVoltar, toasts = toasts, acoes = {
        OdBotaoIcone(OdIcones.Somar, "Adicionar peça", adicionar)
    }) { padding ->
        OdColuna(padding) {
            val lista = pecas ?: return@OdColuna
            if (lista.isEmpty()) {
                OdVazio(Icones.Peso, "Lista vazia", "Adicione barras, tubos, perfis, chapas e telas para somar o peso. A lista fica salva até você limpar.", "Adicionar peça", adicionar)
                OdAjuda(AVISO_PESO)
                return@OdColuna
            }
            val total = Metal.total(lista.map { it.dados })
            OdResultado(Metal.formatarPeso(total), legenda = lista.sumOf { it.dados.quantidade }.let { n -> "Peso total de $n peça" + if (n == 1) "" else "s" })
            OdGrupoConfig(null) {
                lista.forEach { (id, p) ->
                    LinhaLista(
                        descreverPeca(p), { abrirPeca(id) }, Modifier.background(OdTema.cores.superficie),
                        descricao = "${Metal.detalhe(p)} · ${material(p)}",
                        valor = Metal.formatarPeso(p.subtotal),
                        icone = Perfil.deId(p.perfil)?.let { iconeFormato(it) },
                        corIcone = odFamiliaCategoria(odCorCategoria(COR_PESO)).texto,
                    ) {
                        OdBotaoIcone(OdIcones.Lixeira, "Remover peça", {
                            escopo.launch {
                                repo.excluirPeca(id)
                                toasts.mostrar("Peça removida.", acao = "Desfazer", aoAgir = { escopo.launch { repo.adicionarPeca(p) } })
                            }
                        })
                    }
                }
            }
            OdAjuda("Toque numa peça para editar.")
            OdBotao("Adicionar peça", adicionar, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = OdIcones.Somar)
            OdBotao("Compartilhar resumo", {
                compartilharTexto(contexto, "Peso de metal", Metal.resumo(lista.map { it.dados }, ::descreverPeca, ::material))
            }, Modifier.fillMaxWidth(), icone = Icones.Compartilhar)
            OdBotao("Limpar lista", { limpar = true }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Destrutivo, icone = OdIcones.Lixeira)
            OdAjuda(AVISO_PESO)
        }
    }
    if (limpar) OdDialogo("Limpar a lista?", "Todas as peças saem da lista.", "Limpar", {
        escopo.launch { repo.limparPecas(); limpar = false }
    }, { limpar = false }, destrutivo = true)
}
