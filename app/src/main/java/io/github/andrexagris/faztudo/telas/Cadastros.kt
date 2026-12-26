package io.github.andrexagris.faztudo.telas

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.github.andrexagris.faztudo.dados.EmissorSalvo
import io.github.andrexagris.faztudo.logica.DadosCliente
import io.github.andrexagris.faztudo.logica.DadosEmissor
import io.github.andrexagris.faztudo.logica.Documento
import io.github.andrexagris.faztudo.ui.Campo
import io.github.andrexagris.faztudo.ui.Icones
import io.github.andrexagris.faztudo.ui.LinhaLista
import io.github.andrexagris.faztudo.ui.TelaAssinatura
import io.github.andrexagris.faztudo.ui.TipoCampo
import io.github.andrexagris.faztudo.ui.LinhaBotoes
import io.github.andrexagris.faztudo.ui.app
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
import io.github.andrexagris.opendesign.OdLinhaInterruptor
import io.github.andrexagris.opendesign.OdPainel
import io.github.andrexagris.opendesign.OdRaios
import io.github.andrexagris.opendesign.OdTelaApp
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.OdTipoBotao
import io.github.andrexagris.opendesign.OdTipoToast
import io.github.andrexagris.opendesign.OdVazio
import io.github.andrexagris.opendesign.rememberOdToasts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ───────────── Emissores ─────────────

@Composable
fun TelaEmissores(aoVoltar: () -> Unit, abrir: (Long) -> Unit) {
    val lista by app().repositorio.emissores.collectAsState(null)
    OdTelaApp("Emissores", aoVoltar = aoVoltar, acoes = {
        OdBotaoIcone(OdIcones.Somar, "Novo emissor", { abrir(-1) })
    }) { padding ->
        OdColuna(padding) {
            val l = lista ?: return@OdColuna
            if (l.isEmpty()) {
                OdVazio(Icones.Empresa, "Nenhum emissor", "Cadastre seus dados (ou da sua empresa) com logo, Pix e assinatura para preencher orçamentos e recibos com um toque.", "Cadastrar emissor") { abrir(-1) }
            } else {
                OdGrupoConfig(null) {
                    l.forEach { e ->
                        LinhaLista(
                            e.dados.nomeExibido.ifBlank { "Sem nome" }, { abrir(e.id) },
                            Modifier.background(OdTema.cores.superficie),
                            descricao = listOf(if (e.padrao) "Padrão" else "", Documento.formatar(e.dados.documento)).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { null },
                            icone = Icones.Empresa,
                        )
                    }
                }
                OdAjuda("O emissor padrão já vem escolhido em orçamentos e recibos novos.")
            }
        }
    }
}

@Composable
fun TelaEmissor(id: Long, aoVoltar: () -> Unit) {
    val repo = app().repositorio
    val escopo = rememberCoroutineScope()
    val toasts = rememberOdToasts()
    var dados by remember { mutableStateOf(DadosEmissor()) }
    var padrao by remember { mutableStateOf(false) }
    var original by remember { mutableStateOf<Pair<DadosEmissor, Boolean>?>(null) }
    var assinando by remember { mutableStateOf(false) }
    var salvando by remember { mutableStateOf(false) }
    var excluir by remember { mutableStateOf(false) }
    var sair by remember { mutableStateOf(false) }
    LaunchedEffect(id) {
        val e = if (id > 0) repo.emissor(id) else null
        dados = e?.dados ?: DadosEmissor()
        padrao = e?.padrao ?: repo.emissoresAgora().isEmpty()
        original = dados to padrao
    }
    val alterado = original != null && original != (dados to padrao)
    val erroDoc = Documento.erro(dados.documento)
    val escolherLogo = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) escopo.launch {
            val nome = withContext(Dispatchers.IO) { repo.imagens.importar(uri) }
            if (nome != null) dados = dados.copy(logo = nome) else toasts.mostrar("Não deu para abrir essa imagem.", OdTipoToast.Erro)
        }
    }
    fun salvar(depois: () -> Unit = {}) {
        if (dados.vazio) { toasts.mostrar("Preencha o nome.", OdTipoToast.Aviso); return }
        if (salvando) return
        salvando = true
        escopo.launch {
            repo.salvarEmissor(id.takeIf { it > 0 }, dados, padrao)
            original = dados to padrao
            salvando = false
            depois()
        }
    }
    BackHandler(alterado) { sair = true }
    OdTelaApp(if (id > 0) "Emissor" else "Novo emissor", aoVoltar = { if (alterado) sair = true else aoVoltar() }, toasts = toasts, acoes = {
        if (id > 0) OdBotaoIcone(OdIcones.Lixeira, "Excluir emissor", { excluir = true })
        OdBotaoIcone(Icones.Salvar, "Salvar", { salvar(aoVoltar) })
    }) { padding ->
        OdColuna(padding) {
            OdPainel(titulo = "Logo") {
                Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3), verticalAlignment = Alignment.CenterVertically) {
                    MiniImagem(dados.logo, 72)
                    Column(verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                        OdBotao(if (dados.logo == null) "Escolher logo" else "Trocar logo", {
                            escolherLogo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }, icone = Icones.Imagem)
                        if (dados.logo != null) OdBotao("Remover", { dados = dados.copy(logo = null) }, tipo = OdTipoBotao.Terciario)
                    }
                }
                OdAjuda("PNG, JPG ou WebP. Aparece no canto do orçamento e do recibo.")
            }
            Campo("Nome ou razão social", dados.nome, { dados = dados.copy(nome = it) }, tipo = TipoCampo.Nome)
            Campo("Nome fantasia (opcional)", dados.fantasia, { dados = dados.copy(fantasia = it) }, tipo = TipoCampo.Nome)
            Campo("CPF ou CNPJ", dados.documento, { dados = dados.copy(documento = it) }, tipo = TipoCampo.Inteiro, erro = erroDoc)
            Campo("Endereço", dados.endereco, { dados = dados.copy(endereco = it) })
            Campo("Cidade/UF", dados.cidadeUf, { dados = dados.copy(cidadeUf = it) }, tipo = TipoCampo.Nome)
            Campo("Telefone", dados.telefone, { dados = dados.copy(telefone = it) }, tipo = TipoCampo.Telefone)
            Campo("E-mail", dados.email, { dados = dados.copy(email = it) }, tipo = TipoCampo.Email)
            Campo("Chave Pix", dados.pix, { dados = dados.copy(pix = it) }, tipo = TipoCampo.Email)
            OdPainel(titulo = "Assinatura salva") {
                Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3), verticalAlignment = Alignment.CenterVertically) {
                    MiniImagem(dados.assinatura, 72, larga = true)
                    Column(verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) {
                        OdBotao(if (dados.assinatura == null) "Assinar" else "Assinar de novo", { assinando = true }, icone = Icones.Assinatura)
                        if (dados.assinatura != null) OdBotao("Remover", { dados = dados.copy(assinatura = null) }, tipo = OdTipoBotao.Terciario)
                    }
                }
                OdAjuda("Opcional. Entra como assinatura do recebedor nos recibos deste emissor.")
            }
            OdGrupoConfig(null) {
                OdLinhaInterruptor("Emissor padrão", padrao, { padrao = it }, "Já vem escolhido em documentos novos")
            }
            OdBotao("Salvar", { salvar(aoVoltar) }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = Icones.Salvar)
        }
    }
    if (assinando) TelaAssinatura("Assinatura de ${dados.nomeExibido.ifBlank { "quem emite" }}", { bmp ->
        dados = dados.copy(assinatura = repo.imagens.salvar(bmp)); assinando = false
    }, { assinando = false })
    if (excluir) OdDialogo("Excluir emissor?", "Os documentos já salvos continuam com os dados dele.", "Excluir", {
        escopo.launch { repo.excluirEmissor(id); excluir = false; aoVoltar() }
    }, { excluir = false }, destrutivo = true)
    if (sair) DialogoSair({ sair = false; salvar(aoVoltar) }, { sair = false; aoVoltar() }, { sair = false })
}

/** Pergunta ao sair com alterações: salvar, descartar ou continuar editando. */
@Composable
fun DialogoSair(aoSalvar: () -> Unit, aoDescartar: () -> Unit, aoFechar: () -> Unit) {
    OdDialogo("Salvar as alterações?", "Você mudou este documento e ainda não salvou.", "Salvar", aoSalvar, aoFechar, cancelar = null) {
        OdBotao("Descartar alterações", aoDescartar, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Destrutivo)
        OdBotao("Continuar editando", aoFechar, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Terciario)
    }
}

/** Miniatura de uma imagem salva (logo, assinatura). */
@Composable
fun MiniImagem(nome: String?, lado: Int, larga: Boolean = false) {
    val repo = app().repositorio
    val px = with(LocalDensity.current) { (lado * if (larga) 2 else 1).dp.roundToPx() }
    val bmp by produceState<ImageBitmap?>(null, nome) { value = withContext(Dispatchers.IO) { repo.imagens.miniatura(nome, px)?.asImageBitmap() } }
    val forma = RoundedCornerShape(OdRaios.controle)
    val mod = Modifier.height(lado.dp).then(if (larga) Modifier.size((lado * 2).dp, lado.dp) else Modifier.size(lado.dp))
        .clip(forma).background(if (larga) Color.White else OdTema.cores.superficieAlta)
    Box(mod, contentAlignment = Alignment.Center) {
        val pronta = bmp
        if (pronta != null) Image(pronta, null, Modifier.fillMaxWidth(), contentScale = ContentScale.Fit)
        else Text("-", color = OdTema.cores.texto3)
    }
}

// ───────────── Clientes ─────────────

@Composable
fun TelaClientes(aoVoltar: () -> Unit, abrir: (Long) -> Unit) {
    val lista by app().repositorio.clientes.collectAsState(null)
    OdTelaApp("Clientes", aoVoltar = aoVoltar, acoes = { OdBotaoIcone(OdIcones.Somar, "Novo cliente", { abrir(-1) }) }) { padding ->
        OdColuna(padding) {
            val l = lista ?: return@OdColuna
            if (l.isEmpty()) {
                OdVazio(Icones.Pessoa, "Nenhum cliente", "Clientes salvos aparecem como sugestão ao digitar o nome no orçamento e no recibo.", "Cadastrar cliente") { abrir(-1) }
            } else OdGrupoConfig(null) {
                l.forEach { c ->
                    LinhaLista(
                        c.dados.nome.ifBlank { "Sem nome" }, { abrir(c.id) }, Modifier.background(OdTema.cores.superficie),
                        descricao = listOf(c.dados.telefone, Documento.formatar(c.dados.documento)).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { null },
                        icone = Icones.Pessoa,
                    )
                }
            }
        }
    }
}

@Composable
fun TelaCliente(id: Long, aoVoltar: () -> Unit) {
    val repo = app().repositorio
    val escopo = rememberCoroutineScope()
    val toasts = rememberOdToasts()
    var dados by remember { mutableStateOf(DadosCliente()) }
    var original by remember { mutableStateOf<DadosCliente?>(null) }
    var salvando by remember { mutableStateOf(false) }
    var excluir by remember { mutableStateOf(false) }
    var sair by remember { mutableStateOf(false) }
    LaunchedEffect(id) { dados = (if (id > 0) repo.cliente(id)?.dados else null) ?: DadosCliente(); original = dados }
    val alterado = original != null && original != dados
    fun salvar() {
        if (dados.nome.isBlank()) { toasts.mostrar("Preencha o nome.", OdTipoToast.Aviso); return }
        if (salvando) return
        salvando = true
        escopo.launch { repo.salvarCliente(id.takeIf { it > 0 }, dados); original = dados; aoVoltar() }
    }
    BackHandler(alterado) { sair = true }
    OdTelaApp(if (id > 0) "Cliente" else "Novo cliente", aoVoltar = { if (alterado) sair = true else aoVoltar() }, toasts = toasts, acoes = {
        if (id > 0) OdBotaoIcone(OdIcones.Lixeira, "Excluir cliente", { excluir = true })
        OdBotaoIcone(Icones.Salvar, "Salvar", { salvar() })
    }) { padding ->
        OdColuna(padding) {
            CamposCliente(dados, { dados = it })
            OdBotao("Salvar", { salvar() }, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Primario, icone = Icones.Salvar)
        }
    }
    if (excluir) OdDialogo("Excluir cliente?", "Os documentos já salvos continuam com os dados dele.", "Excluir", {
        escopo.launch { repo.excluirCliente(id); excluir = false; aoVoltar() }
    }, { excluir = false }, destrutivo = true)
    if (sair) DialogoSair({ sair = false; salvar() }, { sair = false; aoVoltar() }, { sair = false })
}

@Composable
fun CamposCliente(dados: DadosCliente, aoMudar: (DadosCliente) -> Unit, sugestoes: List<DadosCliente> = emptyList(), rotuloNome: String = "Nome") {
    Campo(rotuloNome, dados.nome, { aoMudar(dados.copy(nome = it)) }, tipo = TipoCampo.Nome)
    val termo = dados.nome.trim().lowercase()
    val achados = if (termo.length < 2) emptyList() else sugestoes.filter { it.nome.lowercase().contains(termo) && it != dados }.take(4)
    if (achados.isNotEmpty()) OdGrupoConfig(null) {
        achados.forEach { s ->
            LinhaLista(s.nome, { aoMudar(s) }, Modifier.background(OdTema.cores.superficieAlta), descricao = s.telefone.ifBlank { null }, icone = Icones.Pessoa)
        }
    }
    Campo("CPF ou CNPJ (opcional)", dados.documento, { aoMudar(dados.copy(documento = it)) }, tipo = TipoCampo.Inteiro, erro = Documento.erro(dados.documento))
    Campo("Telefone", dados.telefone, { aoMudar(dados.copy(telefone = it)) }, tipo = TipoCampo.Telefone)
    Campo("Endereço", dados.endereco, { aoMudar(dados.copy(endereco = it)) })
}

/**
 * Bloco de emissor dentro de um documento: mostra quem emite, deixa escolher do cadastro ou digitar na hora.
 */
@Composable
fun BlocoEmissor(dados: DadosEmissor, aoMudar: (DadosEmissor, Long?) -> Unit, cadastrados: List<EmissorSalvo>, abrirCadastro: () -> Unit) {
    var escolher by remember { mutableStateOf(false) }
    var editar by remember { mutableStateOf(false) }
    OdPainel(titulo = "Emissor") {
        if (dados.vazio && !editar) OdAjuda("Escolha um emissor cadastrado ou digite os dados.")
        else if (!editar) Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3), verticalAlignment = Alignment.CenterVertically) {
            if (dados.logo != null) MiniImagem(dados.logo, 44)
            Column(Modifier.weight(1f)) {
                Text(dados.nomeExibido, style = OdTema.tipografia.uiMedio, color = OdTema.cores.texto)
                val sub = listOf(Documento.formatar(dados.documento), dados.telefone).filter { it.isNotBlank() }.joinToString(" · ")
                if (sub.isNotEmpty()) Text(sub, style = OdTema.tipografia.uiPequeno, color = OdTema.cores.texto2)
            }
        }
        if (editar) {
            Campo("Nome ou razão social", dados.nome, { aoMudar(dados.copy(nome = it), null) }, tipo = TipoCampo.Nome)
            Campo("Nome fantasia (opcional)", dados.fantasia, { aoMudar(dados.copy(fantasia = it), null) }, tipo = TipoCampo.Nome)
            Campo("CPF ou CNPJ", dados.documento, { aoMudar(dados.copy(documento = it), null) }, tipo = TipoCampo.Inteiro, erro = Documento.erro(dados.documento))
            Campo("Endereço", dados.endereco, { aoMudar(dados.copy(endereco = it), null) })
            Campo("Cidade/UF", dados.cidadeUf, { aoMudar(dados.copy(cidadeUf = it), null) }, tipo = TipoCampo.Nome)
            Campo("Telefone", dados.telefone, { aoMudar(dados.copy(telefone = it), null) }, tipo = TipoCampo.Telefone)
            Campo("E-mail", dados.email, { aoMudar(dados.copy(email = it), null) }, tipo = TipoCampo.Email)
            Campo("Chave Pix", dados.pix, { aoMudar(dados.copy(pix = it), null) }, tipo = TipoCampo.Email)
        }
        LinhaBotoes { m ->
            OdBotao("Escolher", { escolher = true }, m, icone = Icones.Empresa)
            OdBotao(if (editar) "Pronto" else "Digitar", { editar = !editar }, m, tipo = OdTipoBotao.Contornado, icone = Icones.Editar)
        }
    }
    if (escolher) OdFolhaInferior({ escolher = false }, "Escolher emissor") {
        cadastrados.forEach { e ->
            OdItemFolha(e.dados.nomeExibido + if (e.padrao) " (padrão)" else "", Icones.Empresa) { aoMudar(e.dados, e.id); escolher = false; editar = false }
        }
        if (cadastrados.isEmpty()) OdAjuda("Nenhum emissor cadastrado ainda.")
        OdItemFolha("Cadastrar emissor", OdIcones.Somar, navega = true) { escolher = false; abrirCadastro() }
        OdItemFolha("Digitar só neste documento", Icones.Editar) { aoMudar(DadosEmissor(), null); escolher = false; editar = true }
    }
}

/** Bloco de cliente/pagador com sugestões do cadastro e o botão de salvar quem é novo. */
@Composable
fun BlocoCliente(titulo: String, dados: DadosCliente, aoMudar: (DadosCliente) -> Unit, aoSalvarNovo: (() -> Unit)? = null) {
    val clientes by app().repositorio.clientes.collectAsState(emptyList())
    val lista = clientes.map { it.dados }
    OdPainel(titulo = titulo) {
        CamposCliente(dados, aoMudar, lista)
        val novo = dados.nome.isNotBlank() && lista.none { it.nome.equals(dados.nome.trim(), ignoreCase = true) }
        if (novo && aoSalvarNovo != null) OdBotao("Salvar ${dados.nome.trim()} nos clientes", aoSalvarNovo, Modifier.fillMaxWidth(), tipo = OdTipoBotao.Contornado, icone = Icones.Pessoa)
    }
}
