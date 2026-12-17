package io.github.andrexagris.faztudo

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import io.github.andrexagris.faztudo.telas.TelaConfiguracoes
import io.github.andrexagris.faztudo.telas.TelaEmBreve
import io.github.andrexagris.faztudo.telas.TelaInicio
import io.github.andrexagris.faztudo.telas.TelaSobre
import io.github.andrexagris.opendesign.OdPreferencias

/** Rotas do app. */
object Rotas {
    const val INICIO = "inicio"
    const val ORCAMENTOS = "orcamentos"
    const val RECIBOS = "recibos"
    const val TRIANGULO = "triangulo"
    const val PESO = "peso"
    const val CONVERSOR = "conversor"
    const val CONFIGURACOES = "configuracoes"
    const val SOBRE = "sobre"
}

@Composable
fun Navegacao(prefs: OdPreferencias, aoMudarPrefs: (OdPreferencias) -> Unit) {
    val nav = rememberNavController()
    val app = LocalContext.current.applicationContext as FazTudoApp
    val voltar: () -> Unit = { nav.popBackStack() }
    NavHost(nav, startDestination = Rotas.INICIO) {
        composable(Rotas.INICIO) { TelaInicio(abrir = { nav.navigate(it) }) }
        composable(Rotas.CONFIGURACOES) {
            TelaConfiguracoes(prefs, aoMudarPrefs, app.ajustes, aoVoltar = voltar, abrir = { nav.navigate(it) })
        }
        composable(Rotas.SOBRE) { TelaSobre(aoVoltar = voltar) }
        listOf(
            Rotas.ORCAMENTOS to "Orçamentos", Rotas.RECIBOS to "Recibos", Rotas.TRIANGULO to "Triângulo retângulo",
            Rotas.PESO to "Peso de metal", Rotas.CONVERSOR to "Conversor",
        ).forEach { (rota, titulo) -> composable(rota) { TelaEmBreve(titulo, voltar) } }
    }
}
