package io.github.andrexagris.faztudo.telas

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import io.github.andrexagris.faztudo.Ajustes
import io.github.andrexagris.faztudo.FormatoRecibo
import io.github.andrexagris.faztudo.Rotas
import io.github.andrexagris.faztudo.logica.Unidade
import io.github.andrexagris.faztudo.ui.Icones
import io.github.andrexagris.opendesign.OdDialogo
import io.github.andrexagris.opendesign.OdGrupoConfig
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdLinhaAcao
import io.github.andrexagris.opendesign.OdLinhaEmpilhada
import io.github.andrexagris.opendesign.OdLinhaInterruptor
import io.github.andrexagris.opendesign.OdLinhaValor
import io.github.andrexagris.opendesign.OdPreferencias
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTelaConfiguracoes
import io.github.andrexagris.opendesign.OdTipoToast
import io.github.andrexagris.opendesign.rememberOdToasts
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TelaConfiguracoes(
    prefs: OdPreferencias,
    aoMudarPrefs: (OdPreferencias) -> Unit,
    ajustes: Ajustes,
    aoVoltar: () -> Unit,
    abrir: (String) -> Unit,
    extras: @Composable () -> Unit = {},
) {
    val toasts = rememberOdToasts()
    val repo = io.github.andrexagris.faztudo.ui.app().repositorio
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    var importar by remember { mutableStateOf<Uri?>(null) }
    val exportar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) escopo.launch {
            try {
                withContext(Dispatchers.IO) {
                    val saida = contexto.contentResolver.openOutputStream(uri, "wt") ?: error("sem acesso ao arquivo")
                    saida.use { repo.exportar(it, LocalDateTime.now().toString()) }
                }
                toasts.mostrar("Backup salvo.")
            } catch (e: Exception) {
                toasts.mostrar("Não deu para salvar o backup.", OdTipoToast.Erro)
            }
        }
    }
    val abrir_ = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> importar = uri }
    OdTelaConfiguracoes(prefs, aoMudarPrefs, toasts = toasts, aoVoltar = aoVoltar) {
        OdGrupoConfig("Cálculos") {
            OdLinhaEmpilhada("Unidade padrão", "Usada ao abrir o triângulo retângulo", Icones.Regua) {
                OdSegmentado(Unidade.entries.map { it to it.sigla }, ajustes.unidade, ajustes::mudarUnidade)
            }
        }
        OdGrupoConfig("Recibo") {
            OdLinhaEmpilhada("Formato do PDF", "O bloquinho passa sozinho para A5 deitado quando o texto não cabe", Icones.Recibo) {
                OdSegmentado(FormatoRecibo.entries.map { it to if (it == FormatoRecibo.A4) "A4" else "Bloquinho" }, ajustes.formatoRecibo, ajustes::mudarFormatoRecibo)
            }
            OdLinhaInterruptor(
                "Aviso de nota fiscal", ajustes.rodapeRecibo, ajustes::mudarRodapeRecibo,
                "Novos recibos saem com \"Este recibo não substitui nota fiscal.\"", OdIcones.Info,
            )
        }
        OdGrupoConfig("Cadastros") {
            OdLinhaValor("Emissores", null, { abrir(Rotas.EMISSORES) }, "Seus dados, logo, Pix e assinatura", Icones.Empresa)
            OdLinhaValor("Clientes", null, { abrir(Rotas.CLIENTES) }, "Sugeridos ao digitar o nome", Icones.Pessoa)
            OdLinhaValor("Itens e serviços", null, { abrir(Rotas.CATALOGO) }, "Para reutilizar nos orçamentos", Icones.Livro)
        }
        OdGrupoConfig("Backup") {
            OdLinhaAcao("Exportar dados", {
                exportar.launch("faztudo-backup-${LocalDate.now()}.zip")
            }, Icones.Exportar, descricao = "Cadastros, orçamentos com fotos, recibos, ordens de serviço, perfis e a lista de peças num arquivo")
            OdLinhaAcao("Importar dados", { abrir_.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/json", "application/octet-stream", "text/plain")) }, Icones.Importar,
                descricao = "Substitui os dados deste aparelho pelos do arquivo. Abre também os backups antigos (.json)")
        }
        extras()
        OdGrupoConfig(null) {
            OdLinhaValor("Sobre o Faz Tudo", null, { abrir(Rotas.SOBRE) }, icone = OdIcones.Info)
        }
    }
    importar?.let { uri ->
        OdDialogo(
            "Substituir os dados?", "Tudo o que está salvo neste aparelho será trocado pelo conteúdo do backup. Não dá para desfazer.", "Substituir",
            {
                importar = null
                escopo.launch {
                    try {
                        val b = withContext(Dispatchers.IO) { contexto.contentResolver.openInputStream(uri)?.use { repo.importar(it) } } ?: error("vazio")
                        toasts.mostrar("Backup importado: ${b.orcamentos.size} orçamento(s), ${b.recibos.size} recibo(s), ${b.ordens.size} ordem(ns) de serviço, ${b.emissores.size} emissor(es), ${b.clientes.size} cliente(s).")
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: IllegalArgumentException) {
                        toasts.mostrar(e.message ?: "Arquivo inválido.", OdTipoToast.Erro)
                    } catch (e: Exception) {
                        toasts.mostrar("Não deu para ler o arquivo.", OdTipoToast.Erro)
                    }
                }
            },
            { importar = null }, destrutivo = true,
        )
    }
}
