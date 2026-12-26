package io.github.andrexagris.faztudo.ui

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import io.github.andrexagris.faztudo.logica.Formatos
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdIcones
import kotlin.math.roundToLong

/** Campo de número que aceita "1.234,5" ou "1234.5". O texto digitado fica como está; o valor vai em [aoMudar]. */
@Composable
fun CampoNumero(
    rotulo: String,
    valor: Double?,
    aoMudar: (Double?) -> Unit,
    modifier: Modifier = Modifier,
    casas: Int = 3,
    sufixo: String? = null,
    erro: String? = null,
    ajuda: String? = null,
    inteiro: Boolean = false,
) {
    var texto by remember { mutableStateOf(valor?.let { Formatos.numeroCurto(it, casas) } ?: "") }
    var focado by remember { mutableStateOf(false) }
    // Enquanto a pessoa digita, o texto é dela; fora do foco, acompanha o valor (que pode mudar por outro caminho).
    LaunchedEffect(valor, focado) {
        if (focado) return@LaunchedEffect
        val lido = Formatos.lerNumero(texto)
        if (lido == null || valor == null || kotlin.math.abs(lido - valor) > 1e-9) texto = valor?.let { Formatos.numeroCurto(it, casas) } ?: ""
    }
    Campo(
        rotulo, texto, { texto = it; aoMudar(Formatos.lerNumero(it)) }, modifier.onFocusChanged { focado = it.isFocused },
        tipo = if (inteiro) TipoCampo.Inteiro else TipoCampo.Numero, sufixo = sufixo,
        erro = erro ?: if (texto.isNotBlank() && Formatos.lerNumero(texto) == null) "Número inválido" else null, ajuda = ajuda,
    )
}

/** Campo de valor em reais; guarda centavos. */
@Composable
fun CampoMoeda(rotulo: String, centavos: Long, aoMudar: (Long) -> Unit, modifier: Modifier = Modifier, ajuda: String? = null) {
    var texto by remember { mutableStateOf(if (centavos == 0L) "" else Formatos.moedaSemSimbolo(centavos)) }
    var focado by remember { mutableStateOf(false) }
    LaunchedEffect(centavos, focado) {
        if (focado) return@LaunchedEffect
        val lido = Formatos.lerMoeda(texto) ?: 0L
        if (lido != centavos || texto.isNotBlank()) texto = if (centavos == 0L) "" else Formatos.moedaSemSimbolo(centavos)
    }
    Campo(
        "$rotulo (R$)", texto, { texto = it; aoMudar(Formatos.lerMoeda(it) ?: 0L) }, modifier.onFocusChanged { focado = it.isFocused }, tipo = TipoCampo.Numero,
        erro = if (texto.isNotBlank() && Formatos.lerMoeda(texto) == null) "Valor inválido" else null, ajuda = ajuda,
    )
}

/** Campo de data (dd/mm/aaaa) que abre o calendário. [opcional]: mostra um X para limpar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampoData(rotulo: String, dia: Long?, aoMudar: (Long?) -> Unit, modifier: Modifier = Modifier, opcional: Boolean = false) {
    var aberto by remember { mutableStateOf(false) }
    Box(modifier) {
        Campo(
            rotulo, dia?.let { Formatos.data(it) } ?: "", {}, habilitado = true,
            final = {
                if (opcional && dia != null) OdBotaoIcone(OdIcones.Fechar, "Limpar $rotulo", { aoMudar(null) })
                else Icon(Icones.Calendario, null)
            },
        )
        // camada por cima para abrir o calendário sem abrir o teclado (deixa o X clicável)
        Box(
            Modifier.matchParentSize().padding(end = if (opcional && dia != null) 56.dp else 0.dp)
                .clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Escolher data", role = Role.Button) { aberto = true }
                .semantics { contentDescription = "$rotulo, " + (dia?.let { Formatos.data(it) } ?: "sem data") },
        )
    }
    if (aberto) {
        val estado = rememberDatePickerState(initialSelectedDateMillis = (dia ?: java.time.LocalDate.now().toEpochDay()) * 86_400_000L)
        DatePickerDialog(
            onDismissRequest = { aberto = false },
            confirmButton = {
                TextButton({
                    estado.selectedDateMillis?.let { aoMudar((it.toDouble() / 86_400_000L).roundToLong()) }
                    aberto = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton({ aberto = false }) { Text("Cancelar") } },
        ) { DatePicker(estado) }
    }
}

