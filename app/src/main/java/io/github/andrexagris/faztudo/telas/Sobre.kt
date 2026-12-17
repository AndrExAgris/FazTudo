package io.github.andrexagris.faztudo.telas

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import io.github.andrexagris.faztudo.BuildConfig
import io.github.andrexagris.opendesign.OdAjuda
import io.github.andrexagris.opendesign.OdColuna
import io.github.andrexagris.opendesign.OdGrupoConfig
import io.github.andrexagris.opendesign.OdLinhaConfig
import io.github.andrexagris.opendesign.OdPainel
import io.github.andrexagris.opendesign.OdTelaApp
import io.github.andrexagris.opendesign.OdTema

@Composable
fun TelaSobre(aoVoltar: () -> Unit) {
    OdTelaApp("Sobre", aoVoltar = aoVoltar) { padding ->
        OdColuna(padding) {
            OdPainel(titulo = "Faz Tudo") {
                Text(
                    "Ferramentas offline para autônomos, serralheiros, marceneiros e quem trabalha em obra: orçamento, recibo, " +
                        "triângulo retângulo, peso de metal e conversor de medidas.",
                    style = OdTema.tipografia.bodyMdParagrafo,
                )
            }
            OdGrupoConfig(null) {
                OdLinhaConfig("Idealização e design", descricao = "André") {}
                OdLinhaConfig("Programação", descricao = "Claude Code") {}
                OdLinhaConfig("Versão") { Text(BuildConfig.VERSION_NAME, style = OdTema.tipografia.ui) }
                OdLinhaConfig("Licença", descricao = "GNU GPL 3.0: software livre, código aberto") {}
                OdLinhaConfig("Visual", descricao = "Open Design") {}
            }
            OdAjuda("Sem conta, sem anúncios, sem internet e sem coleta de dados. Tudo fica guardado só neste aparelho.")
        }
    }
}

@Composable
fun TelaEmBreve(titulo: String, aoVoltar: () -> Unit) {
    OdTelaApp(titulo, aoVoltar = aoVoltar) { padding ->
        OdColuna(padding) { OdAjuda("Em construção.") }
    }
}
