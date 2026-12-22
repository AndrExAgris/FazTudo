package io.github.andrexagris.faztudo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdMedidas
import io.github.andrexagris.opendesign.OdTema
import io.github.andrexagris.opendesign.odClicavel

/** Tipo de teclado de um campo. */
enum class TipoCampo { Texto, Nome, Numero, Inteiro, Telefone, Email, TextoLongo }

/**
 * Campo de texto. O Open Design ainda não tem campo no Android: este usa o OutlinedTextField do Material 3, que já
 * recebe as cores e fontes do tema (candidato ao design system, ver PENDENCIAS.md).
 */
@Composable
fun Campo(
    rotulo: String,
    valor: String,
    aoMudar: (String) -> Unit,
    modifier: Modifier = Modifier,
    tipo: TipoCampo = TipoCampo.Texto,
    erro: String? = null,
    ajuda: String? = null,
    sufixo: String? = null,
    linhas: Int = 1,
    habilitado: Boolean = true,
    final: (@Composable () -> Unit)? = null,
) {
    val c = OdTema.cores
    val teclado = when (tipo) {
        TipoCampo.Numero -> KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next)
        TipoCampo.Inteiro -> KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)
        TipoCampo.Telefone -> KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next)
        TipoCampo.Email -> KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)
        TipoCampo.Nome -> KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next)
        TipoCampo.TextoLongo -> KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
        TipoCampo.Texto -> KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next)
    }
    OutlinedTextField(
        value = valor,
        onValueChange = aoMudar,
        modifier = modifier.fillMaxWidth(),
        label = { Text(rotulo, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        isError = erro != null,
        supportingText = (erro ?: ajuda)?.let { { Text(it) } },
        suffix = sufixo?.let { { Text(it) } },
        trailingIcon = final,
        singleLine = tipo != TipoCampo.TextoLongo && linhas == 1,
        minLines = if (tipo == TipoCampo.TextoLongo) maxOf(2, linhas) else 1,
        keyboardOptions = teclado,
        enabled = habilitado,
        textStyle = OdTema.tipografia.bodyLg,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = c.primaria.cor,
            unfocusedBorderColor = c.bordaControle,
            focusedLabelColor = c.primaria.texto,
            cursorColor = c.primaria.cor,
        ),
    )
}

/** Linha de lista tocável: título, descrição, valor à direita. Usada nas listas de documentos e cadastros. */
@Composable
fun LinhaLista(
    titulo: String,
    aoClicar: () -> Unit,
    modifier: Modifier = Modifier,
    descricao: String? = null,
    valor: String? = null,
    icone: ImageVector? = null,
    corIcone: Color? = null,
    final: @Composable RowScope.() -> Unit = {},
) {
    val c = OdTema.cores
    Row(
        modifier.fillMaxWidth().heightIn(min = OdMedidas.alvoToque + 8.dp()).odClicavel(aoClicar)
            .padding(horizontal = OdEspacos.e4, vertical = OdEspacos.e2),
        horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icone != null) Icon(icone, null, tint = corIcone ?: c.texto2)
        Column(Modifier.weight(1f)) {
            Text(titulo, style = OdTema.tipografia.uiMedio, color = c.texto, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (descricao != null) Text(descricao, style = OdTema.tipografia.uiPequeno, color = c.texto2, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (valor != null) Text(valor, style = OdTema.tipografia.uiMedio, color = c.texto)
        final()
    }
}

private fun Int.dp() = androidx.compose.ui.unit.Dp(this.toFloat())
