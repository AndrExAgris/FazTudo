package io.github.andrexagris.faztudo.telas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.andrexagris.faztudo.logica.Formatos
import io.github.andrexagris.faztudo.logica.Polegada
import io.github.andrexagris.faztudo.ui.Campo
import io.github.andrexagris.faztudo.ui.TipoCampo
import io.github.andrexagris.opendesign.OdAjuda
import io.github.andrexagris.opendesign.OdColuna
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdPainel
import io.github.andrexagris.opendesign.OdResultado
import io.github.andrexagris.opendesign.OdTelaApp
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.odClicavel
import kotlin.math.abs

/** Três campos ligados: mm, polegada decimal e polegada fracionária (até 1/64). */
@Composable
fun TelaConversor(aoVoltar: () -> Unit) {
    var mm by rememberSaveable { mutableStateOf("") }
    var dec by rememberSaveable { mutableStateOf("") }
    var frac by rememberSaveable { mutableStateOf("") }
    var valorMm by rememberSaveable { mutableStateOf<Double?>(null) }
    var origem by rememberSaveable { mutableStateOf("") }

    fun aplicar(v: Double?, de: String) {
        valorMm = v
        origem = de
        if (de != "mm") mm = v?.let { Formatos.numeroCurto(it, 3) } ?: ""
        if (de != "dec") dec = v?.let { Formatos.numeroCurto(Polegada.mmParaPol(it), 4) } ?: ""
        if (de != "frac") frac = v?.let { Polegada.fracao(Polegada.mmParaPol(it)).texto() } ?: ""
    }

    OdTelaApp("Conversor", aoVoltar = aoVoltar, acoes = {
        OdBotaoIcone(OdIcones.Restaurar, "Limpar", { mm = ""; dec = ""; frac = ""; valorMm = null })
    }) { padding ->
        OdColuna(padding) {
            OdPainel {
                Campo("Milímetros", mm, { mm = it; aplicar(Formatos.lerNumero(it), "mm") }, tipo = TipoCampo.Numero, sufixo = "mm",
                    erro = if (mm.isNotBlank() && Formatos.lerNumero(mm) == null) "Número inválido" else null)
                Campo("Polegada decimal", dec, { dec = it; aplicar(Formatos.lerNumero(it)?.let(Polegada::polParaMm), "dec") }, tipo = TipoCampo.Numero, sufixo = "\"",
                    erro = if (dec.isNotBlank() && Formatos.lerNumero(dec) == null) "Número inválido" else null)
                Campo("Polegada fracionária", frac, { frac = it; aplicar(Polegada.lerFracao(it)?.let(Polegada::polParaMm), "frac") }, tipo = TipoCampo.Texto,
                    ajuda = "Ex.: 1 3/8 ou 3/4", erro = if (frac.isNotBlank() && Polegada.lerFracao(frac) == null) "Use o formato 1 3/8" else null)
            }
            valorMm?.let { v ->
                val f = Polegada.fracao(Polegada.mmParaPol(v))
                val dif = Polegada.polParaMm(f.valor) - v
                OdResultado(f.texto(), legenda = "Fração mais próxima de ${Formatos.numeroCurto(v, 3)} mm" +
                    if (abs(dif) < 0.0005) " (exata)" else " · diferença de ${if (dif > 0) "+" else "−"}${Formatos.numeroCurto(abs(dif), 3)} mm")
            }
            OdPainel(titulo = "Frações comuns") {
                OdAjuda("Toque numa linha para converter.")
                Polegada.tabela().forEachIndexed { i, (f, v) ->
                    Row(
                        Modifier.fillMaxWidth().then(if (i % 2 == 0) Modifier.background(OdTema.cores.superficieAlta) else Modifier)
                            .odClicavel({ aplicar(v, ""); }).padding(horizontal = OdEspacos.e2, vertical = OdEspacos.e1),
                    ) {
                        Text(f.texto(), style = OdTema.tipografia.ui, color = OdTema.cores.texto, modifier = Modifier.weight(1f))
                        Text("${Formatos.numero(v, 3)} mm", style = OdTema.tipografia.ui, color = OdTema.cores.texto2)
                    }
                }
            }
        }
    }
}
