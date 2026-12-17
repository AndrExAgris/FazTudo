package io.github.andrexagris.faztudo.telas

import androidx.compose.runtime.Composable
import io.github.andrexagris.faztudo.Ajustes
import io.github.andrexagris.faztudo.FormatoRecibo
import io.github.andrexagris.faztudo.Rotas
import io.github.andrexagris.faztudo.logica.Unidade
import io.github.andrexagris.faztudo.ui.Icones
import io.github.andrexagris.opendesign.OdGrupoConfig
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdLinhaEmpilhada
import io.github.andrexagris.opendesign.OdLinhaInterruptor
import io.github.andrexagris.opendesign.OdLinhaValor
import io.github.andrexagris.opendesign.OdPreferencias
import io.github.andrexagris.opendesign.OdSegmentado
import io.github.andrexagris.opendesign.OdTelaConfiguracoes
import io.github.andrexagris.opendesign.rememberOdToasts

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
        }
        extras()
        OdGrupoConfig(null) {
            OdLinhaValor("Sobre o Faz Tudo", null, { abrir(Rotas.SOBRE) }, icone = OdIcones.Info)
        }
    }
}
