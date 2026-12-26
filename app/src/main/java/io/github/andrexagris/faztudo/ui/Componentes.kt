package io.github.andrexagris.faztudo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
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

/** Tela estreita ou letra grande: o que fica lado a lado não cabe mais. */
@Composable
fun telaApertada(): Boolean = LocalConfiguration.current.screenWidthDp / LocalDensity.current.fontScale < 330

/** Botões lado a lado, com a mesma largura; empilhados quando a tela está apertada. Passe o modificador recebido a cada um. */
@Composable
fun LinhaBotoes(botoes: @Composable (Modifier) -> Unit) {
    if (telaApertada()) Column(verticalArrangement = Arrangement.spacedBy(OdEspacos.e2)) { botoes(Modifier.fillMaxWidth()) }
    else Row(horizontalArrangement = Arrangement.spacedBy(OdEspacos.e2)) { botoes(Modifier.weight(1f)) }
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
    // Apertado, o valor vai para baixo do título, que precisa da largura toda.
    val apertado = valor != null && telaApertada()
    Row(
        modifier.fillMaxWidth().heightIn(min = OdMedidas.alvoToque + 8.dp()).odClicavel(aoClicar)
            .padding(horizontal = OdEspacos.e4, vertical = OdEspacos.e2),
        horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icone != null) Icon(icone, null, tint = corIcone ?: c.texto2)
        Column(Modifier.weight(1f)) {
            Text(titulo, style = OdTema.tipografia.uiMedio, color = c.texto, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (descricao != null) Text(descricao, style = OdTema.tipografia.uiPequeno, color = c.texto2, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (apertado) Text(valor.orEmpty(), style = OdTema.tipografia.uiMedio, color = c.texto)
        }
        if (valor != null && !apertado) Text(valor, style = OdTema.tipografia.uiMedio, color = c.texto)
        final()
    }
}

private const val LINHAS_POR_VEZ = 40

/** Linhas de uma lista comprida, um tanto por vez: com centenas de documentos a tela continua abrindo rápido. */
@Composable
fun <T> LinhasAosPoucos(itens: List<T>, linha: @Composable (T) -> Unit) {
    var mostrar by rememberSaveable { mutableIntStateOf(LINHAS_POR_VEZ) }
    itens.take(mostrar).forEach { linha(it) }
    if (itens.size > mostrar) LinhaLista("Mostrar mais", { mostrar += LINHAS_POR_VEZ }, Modifier.background(OdTema.cores.superficie), descricao = "Faltam ${itens.size - mostrar}")
}

/** Linha com caixa de marcar; a linha inteira responde ao toque e o leitor de tela diz se está marcada. */
@Composable
fun LinhaMarcavel(titulo: String, marcada: Boolean, aoMudar: (Boolean) -> Unit, descricao: String? = null, modifier: Modifier = Modifier, riscada: Boolean = false) {
    val c = OdTema.cores
    Row(
        modifier.fillMaxWidth().heightIn(min = OdMedidas.alvoToque).toggleable(marcada, role = Role.Checkbox, onValueChange = aoMudar).padding(vertical = OdEspacos.e1),
        horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3), verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(marcada, null, colors = CheckboxDefaults.colors(checkedColor = c.primaria.cor, checkmarkColor = c.primaria.sobre, uncheckedColor = c.bordaControle))
        Column(Modifier.weight(1f)) {
            Text(titulo, style = OdTema.tipografia.uiMedio, color = if (riscada) c.texto2 else c.texto, textDecoration = if (riscada) TextDecoration.LineThrough else null)
            if (descricao != null) Text(descricao, style = OdTema.tipografia.uiPequeno, color = c.texto2)
        }
    }
}

private fun Int.dp() = androidx.compose.ui.unit.Dp(this.toFloat())
