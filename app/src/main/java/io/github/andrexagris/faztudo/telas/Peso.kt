package io.github.andrexagris.faztudo.telas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import io.github.andrexagris.faztudo.dados.Salvo
import io.github.andrexagris.faztudo.logica.Bitolas
import io.github.andrexagris.faztudo.logica.Formatos
import io.github.andrexagris.faztudo.logica.Metal
import io.github.andrexagris.faztudo.logica.Peca
import io.github.andrexagris.faztudo.logica.Perfil
import io.github.andrexagris.faztudo.ui.Icones
import io.github.andrexagris.faztudo.ui.LinhaLista
import io.github.andrexagris.faztudo.ui.LinhasAosPoucos
import io.github.andrexagris.faztudo.ui.LinhaMarcavel
import io.github.andrexagris.faztudo.ui.app
import io.github.andrexagris.faztudo.ui.compartilharTexto
import io.github.andrexagris.opendesign.OdAjuda
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdColuna
import io.github.andrexagris.opendesign.OdDialogo
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdFolhaInferior
import io.github.andrexagris.opendesign.OdGrupoConfig
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdPainel
import io.github.andrexagris.opendesign.OdResultado
import io.github.andrexagris.opendesign.OdTelaApp
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import io.github.andrexagris.opendesign.OdVazio
import io.github.andrexagris.opendesign.odCorCategoria
import io.github.andrexagris.opendesign.odFamiliaCategoria
import io.github.andrexagris.opendesign.rememberOdToasts
import kotlinx.coroutines.launch

const val AVISO_PESO = "O peso é uma estimativa: o próprio fabricante trabalha com tolerância (a Gerdau admite 6% no vergalhão, por exemplo)."

const val AVISO_PINTURA = "Aproximada: contorno externo de cada barra vezes o comprimento, mais as duas faces das chapas. Não desconta soldas e encontros entre as peças, nem conta as pontas e o lado de dentro dos tubos."

/** O aviso das peças da lista que têm o contorno tirado de tabela que não é de fabricante, ou null se não há nenhuma. */
fun avisoContorno(pecas: List<Peca>, bitolas: Bitolas): String? {
    val nomes = pecas.filter(bitolas::contornoNaoConferido).map(::descreverPeca).distinct()
    if (nomes.isEmpty()) return null
    return "Não conferido: as medidas da mesa e da alma de ${nomes.joinToString("; ")} vêm de uma tabela do padrão americano, não de um fabricante. A superfície pode mudar um pouco; o peso é o do catálogo."
}

/** "Barra redonda 1\" (25,4 mm)", "Tela soldada Q 138 · malha 10 × 10 cm, fio 4,2", "Perfil customizado: Trilho" */
fun descreverPeca(p: Peca): String {
    val perfil = Perfil.deId(p.perfil)
    if (perfil == Perfil.Customizado) return "Perfil customizado: ${p.customizado?.nome ?: ""}"
    val nome = perfil?.nome ?: p.perfil
    val medidas = if (p.bitola == null && perfil != null) descreverMedidas(perfil, p.medidas)?.lowercase() else null
    // Nos laminados, o nome da bitola já traz a letra: "Perfil W 200 × 26,6", e não "Perfil I / W W 200 × 26,6".
    if (p.bitola != null && (perfil == Perfil.IW || perfil == Perfil.ULaminado)) return "Perfil ${p.bitola}"
    return listOfNotNull(nome, p.bitola, medidas).joinToString(" ")
}

@Composable
fun TelaPeso(aoVoltar: () -> Unit, abrirPeca: (Long) -> Unit, levarParaOrcamento: (Long, List<Long>) -> Unit) {
    val app = app()
    val repo = app.repositorio
    val pecas by repo.pecas.collectAsState(null)
    val escopo = rememberCoroutineScope()
    val contexto = LocalContext.current
    val toasts = rememberOdToasts()
    var limpar by remember { mutableStateOf(false) }
    var levar by rememberSaveable { mutableStateOf(false) }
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
            val pintura = remember(lista) { Metal.pintura(lista.map { it.dados }, app.bitolas::medidas) }
            val avisoContorno = remember(lista) { avisoContorno(lista.map { it.dados }, app.bitolas) }
            OdPainel(titulo = "Superfície para pintura") {
                if (pintura.m2 > 0) Text("Cerca de ${Formatos.numero(pintura.m2, 2)} m²", style = OdTema.tipografia.titleLg, color = OdTema.cores.texto)
                if (pintura.fora.isNotEmpty()) OdAjuda("Fora da conta, por não dar para saber o contorno: ${pintura.fora.map(::descreverPeca).distinct().joinToString("; ")}.")
                avisoContorno?.let { OdAjuda(it) }
                OdAjuda(AVISO_PINTURA)
            }
            OdBotao("Adicionar peça", adicionar, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = OdIcones.Somar)
            OdBotao("Levar para um orçamento", { levar = true }, Modifier.fillMaxWidth(), icone = Icones.Orcamento)
            OdBotao("Compartilhar resumo", {
                compartilharTexto(contexto, "Peso de metal", Metal.resumo(lista.map { it.dados }, ::descreverPeca, ::material, pintura, avisoContorno))
            }, Modifier.fillMaxWidth(), icone = Icones.Compartilhar)
            OdBotao("Limpar lista", { limpar = true }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Destrutivo, icone = OdIcones.Lixeira)
            OdAjuda(AVISO_PESO)
        }
    }
    if (levar) FolhaLevar(pecas.orEmpty(), { orcamento, ids -> levar = false; levarParaOrcamento(orcamento, ids) }) { levar = false }
    if (limpar) OdDialogo("Limpar a lista?", "Todas as peças saem da lista.", "Limpar", {
        escopo.launch { repo.limparPecas(); limpar = false }
    }, { limpar = false }, destrutivo = true)
}

/** Escolha das peças e do orçamento de destino: um novo ou um já salvo. */
@Composable
private fun FolhaLevar(pecas: List<Salvo<Peca>>, levar: (Long, List<Long>) -> Unit, aoFechar: () -> Unit) {
    val orcamentos by app().repositorio.orcamentos.collectAsState(emptyList())
    var fora by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    val ids = pecas.map { it.id }.filter { it !in fora }
    OdFolhaInferior(aoFechar, "Levar para um orçamento", "Vão a descrição, a quantidade e o peso. O valor você digita lá.") {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
            if (pecas.size > 1) pecas.forEach { (id, p) ->
                LinhaMarcavel(descreverPeca(p), id !in fora, { fora = if (it) fora - id else fora + id }, Metal.detalhe(p))
            }
            OdBotao("Novo orçamento", { levar(-1, ids) }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = OdIcones.Somar, habilitado = ids.isNotEmpty())
            if (orcamentos.isNotEmpty()) OdGrupoConfig("Ou num já salvo") {
                LinhasAosPoucos(orcamentos) { o ->
                    LinhaLista(
                        "Nº ${o.numero} · ${o.nome.ifBlank { "Sem nome" }}", { if (ids.isNotEmpty()) levar(o.id, ids) }, Modifier.background(OdTema.cores.superficie),
                        descricao = listOfNotNull(Formatos.data(o.data), o.status?.nome).joinToString(" · "), valor = Formatos.moeda(o.valor),
                    )
                }
            }
        }
    }
}
