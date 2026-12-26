package io.github.andrexagris.faztudo.telas

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.andrexagris.faztudo.R
import io.github.andrexagris.faztudo.dados.Salvo
import io.github.andrexagris.faztudo.logica.Bitola
import io.github.andrexagris.faztudo.logica.Bitolas
import io.github.andrexagris.faztudo.logica.Formatos
import io.github.andrexagris.faztudo.logica.Grupo
import io.github.andrexagris.faztudo.logica.Material
import io.github.andrexagris.faztudo.logica.Metal
import io.github.andrexagris.faztudo.logica.Peca
import io.github.andrexagris.faztudo.logica.Perfil
import io.github.andrexagris.faztudo.logica.PerfilCustomizado
import io.github.andrexagris.faztudo.ui.CampoNumero
import io.github.andrexagris.faztudo.ui.Icones
import io.github.andrexagris.faztudo.ui.app
import io.github.andrexagris.opendesign.OdAjuda
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdCartaoAtalho
import io.github.andrexagris.opendesign.OdColuna
import io.github.andrexagris.opendesign.OdCor
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdFolhaInferior
import io.github.andrexagris.opendesign.OdGradeAtalhos
import io.github.andrexagris.opendesign.OdGrupoConfig
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdItemFolha
import io.github.andrexagris.opendesign.OdLinhaAcao
import io.github.andrexagris.opendesign.OdLinhaOpcao
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdPainel
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdResultado
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTelaApp
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import io.github.andrexagris.opendesign.OdTituloSecao
import io.github.andrexagris.opendesign.odClicavel
import io.github.andrexagris.opendesign.odCorCategoria
import io.github.andrexagris.opendesign.odFamiliaCategoria
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Os passos de adicionar ou editar uma peça. [rotulo]: nome curto na lista do que já foi escolhido. */
enum class Passo(val titulo: String, val rotulo: String = titulo) { Formato("Formato"), Material("Material"), Medida("Medida"), Quantidade("Comprimento e quantidade", "Tamanho"), Resumo("Resumo") }

/**
 * O que já foi escolhido no passo a passo. Voltar a um passo não apaga os outros. Comprimento, largura e quantidade
 * começam vazios: os padrões (6 m; 1 × 2 m nas chapas; 1 peça) só entram ao chegar no passo deles.
 */
@Serializable
data class Rascunho(
    val perfil: String? = null,
    val material: String? = null,
    /** Densidade digitada, com material = "outro". */
    val densidade: Double? = null,
    val bitola: String? = null,
    val livre: Boolean = false,
    val medidas: Map<String, Double> = emptyMap(),
    val customizado: Long? = null,
    /** Perfil customizado de uma peça salva que não está mais entre os perfis salvos. */
    val customizadoEmbutido: PerfilCustomizado? = null,
    val comprimento: Double? = null,
    val largura: Double? = null,
    val comprimentoChapa: Double? = null,
    val quantidade: Double? = null,
    /** O comprimento sai do peso total digitado em [pesoAlvo] (kg), em vez de ser digitado. */
    val peloPeso: Boolean = false,
    val pesoAlvo: Double? = null,
) {
    /** Os padrões do passo de comprimento e quantidade, sem trocar o que a pessoa já digitou. */
    fun comPadroes(superficie: Boolean) = if (superficie) copy(largura = largura ?: 1.0, comprimentoChapa = comprimentoChapa ?: 2.0, quantidade = quantidade ?: 1.0)
        else copy(comprimento = comprimento ?: 6.0, quantidade = quantidade ?: 1.0)

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        val saver = Saver<Rascunho, String>({ json.encodeToString(serializer(), it) }, { json.decodeFromString(serializer(), it) })

        /** O rascunho de uma peça da lista, para editar. */
        fun de(p: Peca, salvos: List<Salvo<PerfilCustomizado>>): Rascunho {
            val sup = p.superficie
            return Rascunho(
                perfil = p.perfil, material = p.material, densidade = p.densidade.takeIf { p.material == Material.OUTRO },
                bitola = p.bitola, livre = p.bitola == null, medidas = p.medidas,
                customizado = p.customizado?.let { c -> salvos.firstOrNull { it.dados == c }?.id },
                customizadoEmbutido = p.customizado,
                comprimento = if (sup) null else p.comprimento, largura = if (sup) p.larguraM else null,
                comprimentoChapa = if (sup) p.comprimento else null, quantidade = p.quantidade.toDouble(),
            )
        }
    }
}

/** Ícone desenhado de cada formato (res/drawable/ic_formato_*.xml). */
@Composable
fun iconeFormato(p: Perfil): ImageVector = ImageVector.vectorResource(
    when (p) {
        Perfil.BarraRedonda -> R.drawable.ic_formato_barra_redonda
        Perfil.BarraQuadrada -> R.drawable.ic_formato_barra_quadrada
        Perfil.BarraChata -> R.drawable.ic_formato_barra_chata
        Perfil.BarraSextavada -> R.drawable.ic_formato_barra_sextavada
        Perfil.TuboRedondo -> R.drawable.ic_formato_tubo_redondo
        Perfil.TuboQuadrado -> R.drawable.ic_formato_tubo_quadrado
        Perfil.TuboRetangular -> R.drawable.ic_formato_tubo_retangular
        Perfil.CantoneiraIguais -> R.drawable.ic_formato_cantoneira_iguais
        Perfil.CantoneiraDesiguais -> R.drawable.ic_formato_cantoneira_desiguais
        Perfil.UDobrado -> R.drawable.ic_formato_u_dobrado
        Perfil.ULaminado -> R.drawable.ic_formato_u_laminado
        Perfil.IW -> R.drawable.ic_formato_i_w
        Perfil.T -> R.drawable.ic_formato_t
        Perfil.Chapa -> R.drawable.ic_formato_chapa
        Perfil.ChapaXadrez -> R.drawable.ic_formato_chapa_xadrez
        Perfil.ChapaExpandida -> R.drawable.ic_formato_chapa_expandida
        Perfil.TelaSoldada, Perfil.TelaOndulada -> R.drawable.ic_formato_tela
        Perfil.Customizado -> R.drawable.ic_formato_customizado
    },
)

/** "Densidade 7.850 kg/m³" ou o nome do material. */
fun nomeMaterial(id: String?, densidade: Double?, bitolas: Bitolas): String = when (id) {
    null -> "Escolha"
    Material.OUTRO -> densidade?.let { "${Formatos.milhares(it.toLong())} kg/m³" } ?: "Outra densidade"
    else -> bitolas.material(id)?.nome ?: id
}


/** "Fio 4,2, abertura 95,8 mm" a partir das medidas do formato. */
fun descreverMedidas(p: Perfil, m: Map<String, Double>): String? =
    p.medidas.mapNotNull { md -> m[md.id]?.let { "${md.nome.lowercase()} ${Formatos.numeroCurto(it, 2)}" } }
        .takeIf { it.isNotEmpty() }?.joinToString(", ")?.replaceFirstChar { it.uppercase() }?.plus(" mm")

/** Adicionar ([id] = -1) ou editar uma peça, passo a passo: formato, material, medida, comprimento e quantidade, resumo. */
@Composable
fun TelaPeca(id: Long, aoVoltar: () -> Unit, editarCustomizado: (Long) -> Unit) {
    val app = app()
    val repo = app.repositorio
    val bitolas = app.bitolas
    val escopo = rememberCoroutineScope()
    val salvos by repo.perfis.collectAsState(null)
    var r by rememberSaveable(stateSaver = Rascunho.saver) { mutableStateOf(Rascunho()) }
    var passo by rememberSaveable { mutableStateOf(Passo.Formato) }
    var carregado by rememberSaveable { mutableStateOf(id <= 0) }
    var todosMateriais by rememberSaveable { mutableStateOf(false) }
    /** Ao abrir o editor para criar um perfil: o maior id salvo naquele momento (o novo virá depois dele). */
    var esperandoNovo by rememberSaveable { mutableStateOf<Long?>(null) }
    var folhaCustom by remember { mutableStateOf(false) }

    LaunchedEffect(id, salvos) {
        val lista = salvos ?: return@LaunchedEffect
        if (!carregado) {
            repo.peca(id)?.let { r = Rascunho.de(it.dados, lista); passo = Passo.Resumo }
            carregado = true
        }
        esperandoNovo?.let { maior ->
            lista.filter { it.id > maior }.maxByOrNull { it.id }?.let { novo ->
                r = r.copy(perfil = Perfil.Customizado.id, customizado = novo.id, customizadoEmbutido = null)
                esperandoNovo = null
                passo = Passo.Material
            }
        }
    }

    // Estado derivado
    val perfil = r.perfil?.let { Perfil.deId(it) }
    val custom: PerfilCustomizado? = salvos?.firstOrNull { it.id == r.customizado }?.dados ?: r.customizadoEmbutido
    val densidade = if (r.material == Material.OUTRO) r.densidade ?: 0.0 else r.material?.let { bitolas.material(it)?.densidade } ?: 0.0
    val bitola: Bitola? = perfil?.let { bitolas.bitola(it, r.material, r.bitola) }.takeIf { !r.livre }
    val livres = perfil?.medidas?.let { ms -> r.medidas.filterKeys { k -> ms.any { it.id == k } } }.orEmpty()
    /** kg/m (barras, tubos, perfis, customizado) ou kg/m² (chapas e telas). */
    val valor: Double? = when {
        perfil == null -> null
        perfil == Perfil.Customizado -> custom?.area()?.takeIf { it > 0 && densidade > 0 }?.let { Metal.kgPorMetro(it, densidade) }
        bitola == null && !r.livre -> null
        else -> bitolas.calcular(perfil, r.material, bitola, livres, densidade)
    }
    val sup = perfil?.superficie == true
    val larg = if (sup) r.largura ?: 0.0 else 1.0
    val qtd = r.quantidade?.toInt() ?: 0
    val comp = (if (r.peloPeso) Metal.comprimentoPeloPeso(r.pesoAlvo ?: 0.0, (valor ?: 0.0) * larg, qtd) else if (sup) r.comprimentoChapa else r.comprimento) ?: 0.0
    val pesoPeca = valor?.let { it * larg * comp }

    val formatoOk = perfil != null && (perfil != Perfil.Customizado || custom != null)
    val materialOk = formatoOk && densidade > 0
    val medidaOk = materialOk && valor != null
    val quantidadeOk = medidaOk && comp > 0 && larg > 0 && qtd > 0
    fun pronto(p: Passo) = when (p) {
        Passo.Formato -> formatoOk; Passo.Material -> materialOk; Passo.Medida -> medidaOk; Passo.Quantidade -> quantidadeOk; Passo.Resumo -> quantidadeOk
    }
    fun voltar() { if (passo.ordinal > 0) passo = Passo.entries[passo.ordinal - 1] else aoVoltar() }
    BackHandler(passo.ordinal > 0) { voltar() }

    /**
     * Segue para [proximo]. Editando uma peça, pula os passos seguintes que já estão completos (vai direto ao que falta ou
     * ao resumo); numa peça nova, segue um a um. O cálculo espera a recomposição, com o rascunho já atualizado.
     */
    var destino by remember { mutableStateOf<Passo?>(null) }
    fun avancar(proximo: Passo) { destino = proximo }
    LaunchedEffect(destino, r) {
        val d = destino ?: return@LaunchedEffect
        passo = if (id > 0) Passo.entries.drop(d.ordinal).firstOrNull { it != Passo.Resumo && !pronto(it) } ?: Passo.Resumo else d
        destino = null
    }

    // Os padrões de comprimento e quantidade aparecem só quando a pessoa chega nesse passo.
    LaunchedEffect(passo) { if (passo == Passo.Quantidade && perfil != null) r = r.comPadroes(sup) }

    fun escolherFormato(p: Perfil) {
        val mesmo = perfil == p || (perfil?.tela == true && p.tela)
        if (!mesmo) r = r.copy(perfil = p.id, bitola = null, livre = false, medidas = emptyMap())
        avancar(Passo.Material)
    }
    fun criarCustom() {
        esperandoNovo = salvos?.maxOfOrNull { it.id } ?: 0L
        folhaCustom = false
        editarCustomizado(-1)
    }

    OdTelaApp(if (id > 0) "Editar peça" else "Adicionar peça", aoVoltar = { voltar() }) { padding ->
        key(passo) {
            OdColuna(padding) {
                Text("Passo ${passo.ordinal + 1} de ${Passo.entries.size}: ${passo.titulo}", style = OdTema.tipografia.uiSubtitulo, color = OdTema.cores.texto)
                // Resumo que cresce: só o que foi escolhido nos passos anteriores; tocar num item volta ao passo.
                val anteriores = Passo.entries.filter { it.ordinal < passo.ordinal && it != Passo.Resumo && pronto(it) }
                if (anteriores.isNotEmpty() && perfil != null) ResumoEscolhas(anteriores.map { p ->
                    p to when (p) {
                        Passo.Formato -> if (perfil == Perfil.Customizado) "Customizado: ${custom?.nome.orEmpty()}" else perfil.nome
                        Passo.Material -> nomeMaterial(r.material, r.densidade, bitolas)
                        Passo.Medida -> if (perfil == Perfil.Customizado) Metal.taxa(valor ?: 0.0, false)
                            else (bitola?.nome ?: descreverMedidas(perfil, livres) ?: "Medida livre")
                        Passo.Quantidade -> (if (sup) "${Formatos.numeroCurto(larg)} × ${Formatos.numeroCurto(comp)} m" else "${Formatos.numeroCurto(comp)} m") + ", $qtd peça" + if (qtd == 1) "" else "s"
                        Passo.Resumo -> ""
                    }
                }, iconeFormato(perfil)) { passo = it }
                when (passo) {
                    Passo.Formato -> PassoFormato(perfil, { escolherFormato(it) }) {
                        if (salvos.isNullOrEmpty()) criarCustom() else folhaCustom = true
                    }
                    Passo.Material -> PassoMaterial(perfil, r, bitolas, todosMateriais, { todosMateriais = true }, { novo ->
                        r = novo
                        if (novo.material != Material.OUTRO) avancar(Passo.Medida)
                    }, avancar = { avancar(Passo.Medida) }, pronto = materialOk)
                    Passo.Medida -> if (perfil == Perfil.Customizado) {
                        OdPainel(titulo = custom?.nome ?: "Perfil customizado") {
                            LinhaValor("Área da seção", "${Formatos.numero(custom?.area() ?: 0.0, 2)} mm²")
                            valor?.let { LinhaValor("Peso por metro", Metal.taxa(it, false)) }
                        }
                        r.customizado?.let { c -> OdBotao("Editar perfil", { editarCustomizado(c) }, tipo = OdTipoBotao.Terciario, icone = Icones.Editar) }
                        OdBotao("Continuar", { avancar(Passo.Quantidade) }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, habilitado = medidaOk)
                    } else if (perfil != null) PassoMedida(perfil, r, bitolas, densidade, valor, { r = it }, { avancar(Passo.Quantidade) })
                    Passo.Quantidade -> {
                        OdSegmentado(listOf(false to "Sei o comprimento", true to "Sei o peso"), r.peloPeso, { r = r.copy(peloPeso = it) })
                        if (r.peloPeso) {
                            CampoNumero("Peso total", r.pesoAlvo, { r = r.copy(pesoAlvo = it) }, sufixo = "kg", ajuda = "De todas as peças juntas. O comprimento é calculado.")
                            if (sup) CampoNumero("Largura", r.largura, { r = r.copy(largura = it) }, sufixo = "m")
                        } else if (sup) {
                            Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                                CampoNumero("Largura", r.largura, { r = r.copy(largura = it) }, Modifier.weight(1f), sufixo = "m")
                                CampoNumero("Comprimento", r.comprimentoChapa, { r = r.copy(comprimentoChapa = it) }, Modifier.weight(1f), sufixo = "m")
                            }
                        } else CampoNumero("Comprimento de cada peça", r.comprimento, { r = r.copy(comprimento = it) }, sufixo = "m", ajuda = "Barras e perfis costumam vir com 6 m.")
                        CampoNumero("Quantidade", r.quantidade, { r = r.copy(quantidade = it) }, casas = 0, inteiro = true)
                        if (r.peloPeso && comp > 0) OdResultado("${Formatos.numeroCurto(comp)} m", legenda = if (qtd == 1) "Comprimento da peça" else "Comprimento de cada uma das $qtd peças")
                        if (pesoPeca != null && comp > 0 && larg > 0) OdAjuda("Cada peça: ${Metal.formatarPeso(pesoPeca)}.")
                        OdBotao("Ver resumo", { passo = Passo.Resumo }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, habilitado = quantidadeOk)
                    }
                    Passo.Resumo -> {
                        val faltando = Passo.entries.firstOrNull { !pronto(it) }
                        if (faltando != null || valor == null || pesoPeca == null) {
                            OdAjuda("Falta completar o passo \"${(faltando ?: Passo.Medida).titulo}\".")
                            OdBotao("Ir para ${(faltando ?: Passo.Medida).titulo.lowercase()}", { passo = faltando ?: Passo.Medida }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario)
                        } else {
                            OdResultado(Metal.formatarPeso(pesoPeca * qtd), legenda = "Peso total de $qtd peça" + if (qtd == 1) "" else "s")
                            OdPainel {
                                LinhaValor(if (sup) "Peso por m²" else "Peso por metro", Metal.taxa(valor, sup))
                                LinhaValor("Peso por peça", Metal.formatarPeso(pesoPeca))
                                LinhaValor("Peso total", Metal.formatarPeso(pesoPeca * qtd), destaque = true)
                            }
                            OdBotao(if (id > 0) "Salvar alterações" else "Adicionar à lista", {
                                val p = perfil!!
                                val peca = Peca(
                                    perfil = p.id, material = r.material ?: Material.ACO, densidade = densidade, bitola = bitola?.nome,
                                    medidas = bitola?.medidas?.takeIf { it.isNotEmpty() } ?: livres,
                                    comprimento = comp, quantidade = qtd, kgPorMetro = valor * larg,
                                    customizado = if (p == Perfil.Customizado) custom else null,
                                    largura = if (sup) larg else null, kgPorM2 = if (sup) valor else null,
                                )
                                escopo.launch { if (id > 0) repo.atualizarPeca(id, peca) else repo.adicionarPeca(peca); aoVoltar() }
                            }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = if (id > 0) Icones.Salvar else OdIcones.Somar)
                        }
                        OdAjuda(AVISO_PESO)
                    }
                }
            }
        }
    }

    if (folhaCustom) OdFolhaInferior({ folhaCustom = false }, "Perfil customizado") {
        Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
            salvos.orEmpty().forEach { c ->
                OdLinhaOpcao(c.dados.nome, perfil == Perfil.Customizado && c.id == r.customizado, {
                    r = r.copy(perfil = Perfil.Customizado.id, customizado = c.id, customizadoEmbutido = null, bitola = null, livre = false, medidas = emptyMap())
                    folhaCustom = false
                    passo = Passo.Material
                }, descricao = "${Formatos.numero(c.dados.area(), 1)} mm²")
            }
            OdItemFolha("Criar perfil customizado", Icones.Formas, navega = true) { criarCustom() }
        }
    }
}

/** Cor da ferramenta Peso de metal (família Aço do Open Design), na tela inicial e aqui dentro. */
val COR_PESO = OdCor.Aco

/**
 * O que já foi escolhido, em fichas na cor da ferramenta ("Barra redonda · Aço carbono · 1/4\""). Cada ficha volta ao
 * passo dela; a primeira leva o ícone do formato.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResumoEscolhas(itens: List<Pair<Passo, String>>, icone: ImageVector, voltarPara: (Passo) -> Unit) {
    val f = odFamiliaCategoria(odCorCategoria(COR_PESO))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2), verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
        itens.forEach { (p, texto) ->
            Row(
                Modifier.heightIn(min = OdMedidas.alvoToque).clip(RoundedCornerShape(OdRaios.painel)).background(f.fundo)
                    .odClicavel({ voltarPara(p) }, navega = false)
                    .semantics(mergeDescendants = true) { contentDescription = "${p.rotulo}: $texto. Tocar para mudar" }
                    .padding(horizontal = OdEspacos.e3, vertical = OdEspacos.e2),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2),
            ) {
                if (p == Passo.Formato) Icon(icone, null, Modifier.size(OdMedidas.icone), tint = f.texto)
                Text(texto, style = OdTema.tipografia.uiMedio, color = f.fundoTexto)
            }
        }
    }
}

/** Passo 1: grade de cartões por grupo. Três por linha; duas se o nome não couber (tela estreita ou fonte grande). */
@Composable
private fun PassoFormato(atual: Perfil?, escolher: (Perfil) -> Unit, customizado: () -> Unit) {
    val cor = odCorCategoria(COR_PESO)
    val escala = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val colunas = if ((maxWidth - 28.dp) / 3 >= 104.dp * escala) 3 else 2
        Column(verticalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
            Grupo.entries.forEach { g ->
                val itens = Perfil.entries.filter { it.grupo == g && it != Perfil.TelaOndulada }
                OdTituloSecao(g.nome, Modifier.padding(top = OdEspacos.e2))
                OdGradeAtalhos(itens, colunas = colunas) { p, mod ->
                    val escolhido = atual == p || (atual?.tela == true && p.tela)
                    OdCartaoAtalho(
                        iconeFormato(p), cor, p.cartao, { if (p == Perfil.Customizado) customizado() else escolher(p) }, mod,
                        canto = if (escolhido) ({ Icon(OdIcones.Marca, "Escolhido", Modifier.padding(OdEspacos.e2).size(18.dp), tint = OdTema.cores.texto) }) else null,
                    )
                }
            }
        }
    }
}

/** Passo 2: os materiais comuns do formato e, sob "Outros materiais", os demais e a densidade digitada. */
@Composable
private fun PassoMaterial(
    perfil: Perfil?, r: Rascunho, bitolas: Bitolas, todos: Boolean, mostrarTodos: () -> Unit,
    mudar: (Rascunho) -> Unit, avancar: () -> Unit, pronto: Boolean,
) {
    val comuns = if (perfil == null) bitolas.materiais else bitolas.comuns(perfil)
    val outros = bitolas.materiais - comuns.toSet()
    fun escolher(m: String) {
        // A bitola continua escolhida se existir na tabela do novo material, pelo nome ou pelas mesmas medidas.
        val antiga = perfil?.let { bitolas.bitola(it, r.material, r.bitola) }
        val nova = if (perfil == null || r.bitola == null) null else bitolas.tabela(perfil, m)?.bitolas?.let { lista ->
            lista.firstOrNull { it.nome == antiga?.nome } ?: antiga?.let { a -> lista.firstOrNull { it.medidas.isNotEmpty() && it.medidas == a.medidas } }
        }
        // Sem correspondente, as medidas da bitola vão para a medida livre, para não se perderem.
        val perdeu = antiga != null && nova == null && antiga.medidas.isNotEmpty()
        mudar(r.copy(material = m, bitola = nova?.nome, livre = r.livre || perdeu, medidas = if (perdeu) antiga.medidas else r.medidas))
    }
    @Composable fun linha(m: Material) = OdLinhaOpcao(m.nome, r.material == m.id, { escolher(m.id) }, descricao = "${Formatos.milhares(m.densidade.toLong())} kg/m³")
    OdGrupoConfig(if (perfil != null) "Comuns em ${perfil.nome.lowercase()}" else null) { comuns.forEach { linha(it) } }
    val abrir = todos || r.material == Material.OUTRO || outros.any { it.id == r.material }
    if (!abrir) OdGrupoConfig(null) { OdLinhaAcao("Outros materiais", mostrarTodos, descricao = "Lista completa e densidade digitada") }
    else OdGrupoConfig("Outros materiais") {
        outros.forEach { linha(it) }
        OdLinhaOpcao("Outra densidade", r.material == Material.OUTRO, { mudar(r.copy(material = Material.OUTRO)) }, descricao = "Digite a densidade em kg/m³")
    }
    if (r.material == Material.OUTRO) {
        CampoNumero("Densidade", r.densidade, { mudar(r.copy(densidade = it)) }, sufixo = "kg/m³", casas = 1)
        OdBotao("Continuar", avancar, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, habilitado = pronto)
    } else if (pronto) OdBotao("Continuar", avancar, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Secundario)
    r.material?.let { bitolas.material(it) }?.let { OdAjuda("${it.nome}: ${it.fonte}") }
}

/** Passo 3: as bitolas do formato e do material, e a medida livre com só as medidas principais do formato. */
@Composable
private fun PassoMedida(perfil: Perfil, r: Rascunho, bitolas: Bitolas, densidade: Double, valor: Double?, mudar: (Rascunho) -> Unit, avancar: () -> Unit) {
    if (perfil.tela) OdSegmentado(listOf(Perfil.TelaSoldada to "Soldada", Perfil.TelaOndulada to "Ondulada"), perfil, {
        if (it != perfil) mudar(r.copy(perfil = it.id, bitola = null, livre = false, medidas = emptyMap()))
    })
    val tabela = bitolas.tabela(perfil, r.material)
    OdGrupoConfig(null) {
        OdLinhaOpcao("Medida livre", r.livre, { mudar(r.copy(livre = true, bitola = null)) }, descricao = perfil.medidas.joinToString(", ") { it.nome.lowercase() }.replaceFirstChar { it.uppercase() })
    }
    if (r.livre) OdPainel(titulo = "Medidas (mm)") {
        perfil.medidas.forEach { m ->
            CampoNumero(
                m.nome, r.medidas[m.id], { v -> mudar(r.copy(medidas = if (v == null) r.medidas - m.id else r.medidas + (m.id to v))) },
                sufixo = "mm", casas = 2, ajuda = if (m.opcional) "Vazio: igual à abertura acima." else null,
            )
        }
        if (valor != null) LinhaValor("Peso", Metal.taxa(valor, perfil.superficie), destaque = true)
        else OdAjuda("Preencha as medidas. Confira se a parede, a espessura ou o cordão cabe na peça.")
        if (perfil == Perfil.ChapaXadrez) OdAjuda("Pela tabela do fabricante: entre duas espessuras, o peso é interpolado.")
        OdBotao("Continuar", avancar, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, habilitado = valor != null)
    }
    val escolhida = bitolas.bitola(perfil, r.material, r.bitola)
    if (tabela?.bitolas.orEmpty().any { it.naoConferida }) OdAjuda("Não conferido: esta tabela não foi confirmada no catálogo de um fabricante. Confira o peso com o seu fornecedor.")
    if (tabela != null && tabela.bitolas.isNotEmpty()) OdGrupoConfig("Medidas padrão") {
        tabela.bitolas.forEach { b ->
            val v = bitolas.calcular(perfil, r.material, b, emptyMap(), densidade)
            OdLinhaOpcao(b.nome, !r.livre && b == escolhida, { mudar(r.copy(bitola = b.nome, livre = false)); avancar() },
                descricao = v?.let { Metal.taxa(it, perfil.superficie) + (if (b.kgM != null || b.kgM2 != null) " (catálogo)" else " (calculado)") + if (b.naoConferida) " · não conferido" else if (b.contornoNaoConferido) " · superfície não conferida" else "" })
        }
    }
    if (tabela?.bitolas.orEmpty().any { it.contornoNaoConferido }) OdAjuda("Superfície não conferida: nessas medidas, a mesa e a alma vêm de uma tabela do padrão americano, não de um fabricante. Só muda a superfície para pintura; o peso é o do catálogo.")
    tabela?.let { OdAjuda("Fonte: ${it.fonte}") }
}
