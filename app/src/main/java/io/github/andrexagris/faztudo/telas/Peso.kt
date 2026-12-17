package io.github.andrexagris.faztudo.telas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.andrexagris.faztudo.dados.Salvo
import io.github.andrexagris.faztudo.logica.Bitola
import io.github.andrexagris.faztudo.logica.Bitolas
import io.github.andrexagris.faztudo.logica.Formatos
import io.github.andrexagris.faztudo.logica.Material
import io.github.andrexagris.faztudo.logica.Metal
import io.github.andrexagris.faztudo.logica.Peca
import io.github.andrexagris.faztudo.logica.Perfil
import io.github.andrexagris.faztudo.logica.PerfilCustomizado
import io.github.andrexagris.faztudo.ui.CampoNumero
import io.github.andrexagris.faztudo.ui.Icones
import io.github.andrexagris.faztudo.ui.LinhaLista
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
import io.github.andrexagris.opendesign.OdItemFolha
import io.github.andrexagris.opendesign.OdLinhaOpcao
import io.github.andrexagris.opendesign.OdLinhaValor
import io.github.andrexagris.opendesign.OdPainel
import io.github.andrexagris.opendesign.OdResultado
import io.github.andrexagris.opendesign.OdTelaApp
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import io.github.andrexagris.opendesign.OdVazio
import io.github.andrexagris.opendesign.rememberOdToasts
import kotlinx.coroutines.launch

const val AVISO_PESO = "O peso é uma estimativa: o próprio fabricante trabalha com tolerância (a Gerdau admite 6% no vergalhão, por exemplo)."

/** "Barra redonda 1\" (25,4 mm)", "Tubo quadrado d 20 × e 1,5 mm", "Perfil customizado: Trilho" */
fun descreverPeca(p: Peca): String {
    val perfil = Perfil.deId(p.perfil)
    if (perfil == Perfil.Customizado) return "Perfil customizado: ${p.customizado?.nome ?: ""}"
    val nome = perfil?.nome ?: p.perfil
    val medidas = perfil?.medidas?.mapNotNull { m -> p.medidas[m.id]?.let { "${m.nome.lowercase()} ${Formatos.numeroCurto(it, 2)}" } }.orEmpty()
    return listOfNotNull(nome, p.bitola, if (medidas.isNotEmpty() && p.bitola == null) medidas.joinToString(", ") + " mm" else null)
        .joinToString(" ") + if (p.bitola != null && perfil == Perfil.Chapa) " × ${Formatos.numeroCurto(p.medidas["l"] ?: 0.0, 0)} mm" else ""
}

@Composable
fun TelaPeso(aoVoltar: () -> Unit, adicionar: () -> Unit) {
    val repo = app().repositorio
    val pecas by repo.pecas.collectAsState(null)
    val escopo = rememberCoroutineScope()
    val contexto = LocalContext.current
    val toasts = rememberOdToasts()
    var limpar by remember { mutableStateOf(false) }
    OdTelaApp("Peso de metal", aoVoltar = aoVoltar, toasts = toasts, acoes = {
        OdBotaoIcone(OdIcones.Somar, "Adicionar peça", adicionar)
    }) { padding ->
        OdColuna(padding) {
            val lista = pecas ?: return@OdColuna
            if (lista.isEmpty()) {
                OdVazio(Icones.Peso, "Lista vazia", "Adicione barras, tubos, perfis e chapas para somar o peso. A lista fica salva até você limpar.", "Adicionar peça", adicionar)
                OdAjuda(AVISO_PESO)
                return@OdColuna
            }
            val total = Metal.total(lista.map { it.dados })
            OdResultado(Metal.formatarPeso(total), legenda = lista.sumOf { it.dados.quantidade }.let { n -> "Peso total de $n peça" + if (n == 1) "" else "s" })
            OdGrupoConfig(null) {
                lista.forEach { (id, p) ->
                    LinhaLista(
                        descreverPeca(p), {}, Modifier.background(OdTema.cores.superficie),
                        descricao = "${p.quantidade} × ${Formatos.numeroCurto(p.comprimento)} m · ${Formatos.numero(p.kgPorMetro, 3)} kg/m · ${Material.deId(p.material).let { if (it == Material.Outro) "${Formatos.numeroCurto(p.densidade, 0)} kg/m³" else it.nome }}",
                        valor = Metal.formatarPeso(p.subtotal),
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
            OdBotao("Adicionar peça", adicionar, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = OdIcones.Somar)
            OdBotao("Compartilhar resumo", {
                compartilharTexto(contexto, "Peso de metal", Metal.resumo(lista.map { it.dados }, ::descreverPeca))
            }, Modifier.fillMaxWidth(), icone = Icones.Compartilhar)
            OdBotao("Limpar lista", { limpar = true }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Destrutivo, icone = OdIcones.Lixeira)
            OdAjuda(AVISO_PESO)
        }
    }
    if (limpar) OdDialogo("Limpar a lista?", "Todas as peças saem da lista.", "Limpar", {
        escopo.launch { repo.limparPecas(); limpar = false }
    }, { limpar = false }, destrutivo = true)
}

@Composable
fun TelaAdicionarPeca(aoVoltar: () -> Unit, editarCustomizado: (Long) -> Unit) {
    val app = app()
    val repo = app.repositorio
    val escopo = rememberCoroutineScope()
    val customizados by repo.perfis.collectAsState(emptyList())
    var perfil by rememberSaveable { mutableStateOf(Perfil.BarraRedonda) }
    var material by rememberSaveable { mutableStateOf(Material.Aco) }
    var densidade by rememberSaveable { mutableStateOf<Double?>(null) }
    var bitolaNome by rememberSaveable { mutableStateOf<String?>(null) }
    var medidas by remember { mutableStateOf(mapOf<String, Double>()) }
    var customizadoId by rememberSaveable { mutableStateOf<Long?>(null) }
    var comprimento by rememberSaveable { mutableStateOf<Double?>(6.0) }
    var quantidade by rememberSaveable { mutableStateOf<Double?>(1.0) }
    var folha by remember { mutableStateOf<String?>(null) }

    val tabela = app.bitolas.tabela(perfil)
    val bitola: Bitola? = tabela?.bitolas?.firstOrNull { it.nome == bitolaNome }
    val custom: Salvo<PerfilCustomizado>? = customizados.firstOrNull { it.id == customizadoId }
    val dens = if (material == Material.Outro) densidade ?: 0.0 else material.densidade
    val faltando = perfil.medidas.filter { m -> bitola?.kgM == null && bitola?.medidas?.containsKey(m.id) != true }
    val kgM: Double? = when {
        perfil == Perfil.Customizado -> custom?.dados?.area()?.takeIf { it > 0 && dens > 0 }?.let { Metal.kgPorMetro(it, dens) }
        else -> Bitolas.kgPorMetro(perfil, bitola, medidas.filterKeys { k -> faltando.any { it.id == k } }, dens)
    }
    val comp = comprimento ?: 0.0
    val qtd = quantidade?.toInt() ?: 0

    OdTelaApp("Adicionar peça", aoVoltar = aoVoltar) { padding ->
        OdColuna(padding) {
            OdGrupoConfig(null) {
                OdLinhaValor("Perfil", if (perfil == Perfil.Customizado) custom?.dados?.nome ?: "Escolha" else perfil.nome, { folha = "perfil" }, icone = Icones.Peso, navega = false)
                OdLinhaValor("Material", material.nome, { folha = "material" }, navega = false)
                if (perfil != Perfil.Customizado && tabela != null) OdLinhaValor("Bitola", bitola?.nome ?: "Medidas livres", { folha = "bitola" }, navega = false)
            }
            if (material == Material.Outro) CampoNumero("Densidade", densidade, { densidade = it }, sufixo = "kg/m³", casas = 1)
            if (perfil == Perfil.Customizado && custom != null) OdBotao("Editar ${custom.dados.nome}", { editarCustomizado(custom.id) }, tipo = OdTipoBotao.Terciario, icone = Icones.Editar)
            if (faltando.isNotEmpty() && perfil != Perfil.Customizado) OdPainel(titulo = "Medidas (mm)") {
                faltando.forEach { m ->
                    CampoNumero(m.nome, medidas[m.id], { v -> medidas = if (v == null) medidas - m.id else medidas + (m.id to v) }, sufixo = "mm", casas = 2)
                }
            }
            tabela?.let { if (bitola != null) OdAjuda("Fonte: ${it.fonte}") }
            Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                CampoNumero(if (perfil == Perfil.Chapa) "Comprimento da chapa" else "Comprimento", comprimento, { comprimento = it }, Modifier.weight(1f), sufixo = "m")
                CampoNumero("Quantidade", quantidade, { quantidade = it }, Modifier.weight(1f), casas = 0, inteiro = true)
            }
            OdPainel(titulo = "Prévia") {
                if (kgM == null) OdAjuda(
                    when {
                        perfil == Perfil.Customizado && custom == null -> "Escolha ou crie um perfil customizado."
                        material == Material.Outro && dens <= 0 -> "Digite a densidade do material."
                        else -> "Preencha as medidas para ver o peso. Confira se a parede ou a espessura cabe na peça."
                    },
                ) else {
                    LinhaValor("Peso por metro", "${Formatos.numero(kgM, 3)} kg/m")
                    LinhaValor("Peso por peça", Metal.formatarPeso(kgM * comp))
                    LinhaValor("Subtotal ($qtd peça${if (qtd == 1) "" else "s"})", Metal.formatarPeso(kgM * comp * qtd), destaque = true)
                }
            }
            OdBotao("Adicionar à lista", {
                val p = Peca(
                    perfil = perfil.id, material = material.id, densidade = dens, bitola = bitola?.nome,
                    medidas = (bitola?.medidas ?: emptyMap()) + medidas.filterKeys { k -> faltando.any { it.id == k } },
                    comprimento = comp, quantidade = qtd, kgPorMetro = kgM ?: 0.0, customizado = if (perfil == Perfil.Customizado) custom?.dados else null,
                )
                escopo.launch { repo.adicionarPeca(p); aoVoltar() }
            }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = OdIcones.Somar, habilitado = kgM != null && comp > 0 && qtd > 0)
            OdAjuda(AVISO_PESO)
        }
    }

    when (folha) {
        "perfil" -> OdFolhaInferior({ folha = null }, "Perfil") {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                Perfil.entries.filter { it != Perfil.Customizado }.forEach { p ->
                    OdLinhaOpcao(p.nome, p == perfil, { perfil = p; bitolaNome = null; medidas = emptyMap(); folha = null })
                }
                customizados.forEach { c ->
                    OdLinhaOpcao("Customizado: ${c.dados.nome}", perfil == Perfil.Customizado && c.id == customizadoId, {
                        perfil = Perfil.Customizado; customizadoId = c.id; folha = null
                    })
                }
                OdItemFolha("Criar perfil customizado", Icones.Formas, navega = true) { folha = null; editarCustomizado(-1) }
            }
        }
        "material" -> OdFolhaInferior({ folha = null }, "Material") {
            Material.entries.forEach { m ->
                OdLinhaOpcao(m.nome, m == material, { material = m; folha = null }, descricao = if (m == Material.Outro) "Digite a densidade" else "${Formatos.milhares(m.densidade.toLong())} kg/m³")
            }
        }
        "bitola" -> OdFolhaInferior({ folha = null }, "Bitola", tabela?.fonte) {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                OdLinhaOpcao("Medidas livres", bitola == null, { bitolaNome = null; folha = null }, descricao = "Digite as medidas da seção")
                tabela?.bitolas?.forEach { b ->
                    OdLinhaOpcao(b.nome, b.nome == bitolaNome, { bitolaNome = b.nome; folha = null },
                        descricao = b.kgM?.let { "${Formatos.numero(it, 2)} kg/m (catálogo, aço)" })
                }
            }
        }
    }
}
