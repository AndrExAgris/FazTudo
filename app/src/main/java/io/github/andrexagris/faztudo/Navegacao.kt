package io.github.andrexagris.faztudo

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.andrexagris.faztudo.telas.TelaCliente
import io.github.andrexagris.faztudo.telas.TelaClientes
import io.github.andrexagris.faztudo.telas.TelaConfiguracoes
import io.github.andrexagris.faztudo.telas.TelaConversor
import io.github.andrexagris.faztudo.telas.TelaEmissor
import io.github.andrexagris.faztudo.telas.TelaEmissores
import io.github.andrexagris.faztudo.telas.TelaInicio
import io.github.andrexagris.faztudo.telas.TelaOrcamento
import io.github.andrexagris.faztudo.telas.TelaOrcamentos
import io.github.andrexagris.faztudo.telas.TelaPerfilCustomizado
import io.github.andrexagris.faztudo.telas.TelaPeca
import io.github.andrexagris.faztudo.telas.TelaPeso
import io.github.andrexagris.faztudo.telas.TelaRecibo
import io.github.andrexagris.faztudo.telas.TelaRecibos
import io.github.andrexagris.faztudo.telas.TelaSobre
import io.github.andrexagris.faztudo.telas.TelaTriangulo
import io.github.andrexagris.opendesign.OdPreferencias

/** Rotas do app. Ids -1 = novo. */
object Rotas {
    const val INICIO = "inicio"
    const val ORCAMENTOS = "orcamentos"
    const val RECIBOS = "recibos"
    const val TRIANGULO = "triangulo"
    const val PESO = "peso"
    const val CONVERSOR = "conversor"
    const val CONFIGURACOES = "configuracoes"
    const val SOBRE = "sobre"
    const val EMISSORES = "emissores"
    const val CLIENTES = "clientes"

    fun orcamento(id: Long, duplicar: Long = -1) = "orcamento/$id?duplicar=$duplicar"
    fun recibo(id: Long, duplicar: Long = -1, orcamento: Long = -1) = "recibo/$id?duplicar=$duplicar&orcamento=$orcamento"
    fun emissor(id: Long) = "emissor/$id"
    fun cliente(id: Long) = "cliente/$id"
    fun perfil(id: Long) = "perfil/$id"
    fun peca(id: Long) = "peso/peca/$id"
}

private fun longo(nome: String) = navArgument(nome) { type = NavType.LongType; defaultValue = -1L }
private fun NavBackStackEntry.arg(nome: String) = arguments?.getLong(nome) ?: -1L

@Composable
fun Navegacao(prefs: OdPreferencias, aoMudarPrefs: (OdPreferencias) -> Unit) {
    val nav = rememberNavController()
    val app = LocalContext.current.applicationContext as FazTudoApp
    val voltar: () -> Unit = { nav.popBackStack() }
    val ir: (String) -> Unit = { nav.navigate(it) { launchSingleTop = true } }
    NavHost(nav, startDestination = Rotas.INICIO) {
        composable(Rotas.INICIO) { TelaInicio(abrir = ir) }
        composable(Rotas.CONFIGURACOES) { TelaConfiguracoes(prefs, aoMudarPrefs, app.ajustes, aoVoltar = voltar, abrir = ir) }
        composable(Rotas.SOBRE) { TelaSobre(aoVoltar = voltar) }

        composable(Rotas.ORCAMENTOS) {
            TelaOrcamentos(voltar, { ir(Rotas.orcamento(it)) }, { ir(Rotas.orcamento(-1, duplicar = it)) }, { ir(Rotas.recibo(-1, orcamento = it)) })
        }
        composable("orcamento/{id}?duplicar={duplicar}", listOf(longo("id"), longo("duplicar"))) { e ->
            TelaOrcamento(e.arg("id"), e.arg("duplicar"), voltar, { ir(Rotas.emissor(-1)) }, { ir(Rotas.recibo(-1, orcamento = it)) })
        }
        composable(Rotas.RECIBOS) { TelaRecibos(voltar, { ir(Rotas.recibo(it)) }, { ir(Rotas.recibo(-1, duplicar = it)) }) }
        composable("recibo/{id}?duplicar={duplicar}&orcamento={orcamento}", listOf(longo("id"), longo("duplicar"), longo("orcamento"))) { e ->
            TelaRecibo(e.arg("id"), e.arg("duplicar"), e.arg("orcamento"), voltar, { ir(Rotas.emissor(-1)) })
        }

        composable(Rotas.EMISSORES) { TelaEmissores(voltar) { ir(Rotas.emissor(it)) } }
        composable("emissor/{id}", listOf(longo("id"))) { e -> TelaEmissor(e.arg("id"), voltar) }
        composable(Rotas.CLIENTES) { TelaClientes(voltar) { ir(Rotas.cliente(it)) } }
        composable("cliente/{id}", listOf(longo("id"))) { e -> TelaCliente(e.arg("id"), voltar) }

        composable(Rotas.TRIANGULO) { TelaTriangulo(voltar) }
        composable(Rotas.PESO) { TelaPeso(voltar) { ir(Rotas.peca(it)) } }
        composable("peso/peca/{id}", listOf(longo("id"))) { e -> TelaPeca(e.arg("id"), voltar) { ir(Rotas.perfil(it)) } }
        composable("perfil/{id}", listOf(longo("id"))) { e -> TelaPerfilCustomizado(e.arg("id"), voltar) }
        composable(Rotas.CONVERSOR) { TelaConversor(voltar) }
    }
}
