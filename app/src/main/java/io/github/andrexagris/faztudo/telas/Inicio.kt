package io.github.andrexagris.faztudo.telas

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.andrexagris.faztudo.Rotas
import io.github.andrexagris.faztudo.ui.Icones
import io.github.andrexagris.opendesign.OdBotao
import io.github.andrexagris.opendesign.OdBotaoIcone
import io.github.andrexagris.opendesign.OdCartaoAtalho
import io.github.andrexagris.opendesign.OdColuna
import io.github.andrexagris.opendesign.OdCor
import io.github.andrexagris.opendesign.OdEspacos
import io.github.andrexagris.opendesign.OdEstiloAtalho
import io.github.andrexagris.opendesign.OdGradeAtalhos
import io.github.andrexagris.opendesign.OdIcones
import io.github.andrexagris.opendesign.OdTelaApp
import io.github.andrexagris.opendesign.OdTipoBotao
import io.github.andrexagris.opendesign.OdTituloSecao
import io.github.andrexagris.opendesign.odCorCategoria
import androidx.compose.foundation.layout.Arrangement

private data class Ferramenta(val rota: String, val nome: String, val texto: String, val icone: ImageVector, val cor: OdCor)

private val documentos = listOf(
    Ferramenta(Rotas.ORCAMENTOS, "Orçamento", "Itens, totais e PDF para o cliente", Icones.Orcamento, OdCor.Laranja),
    Ferramenta(Rotas.RECIBOS, "Recibo", "Valor por extenso, assinatura e PDF", Icones.Recibo, OdCor.Esmeralda),
)

private val calculos = listOf(
    Ferramenta(Rotas.TRIANGULO, "Triângulo retângulo", "Telhado, rampa, esquadro", Icones.Triangulo, OdCor.Violeta),
    Ferramenta(Rotas.PESO, "Peso de metal", "Barras, tubos, perfis, chapas e telas", Icones.Peso, OdCor.Cobre),
    Ferramenta(Rotas.CONVERSOR, "Conversor", "Milímetro e polegada", Icones.Regua, OdCor.VerdePetroleo),
)

@Composable
fun TelaInicio(abrir: (String) -> Unit) {
    OdTelaApp("Faz Tudo", acoes = {
        OdBotaoIcone(OdIcones.Configuracoes, "Configurações", { abrir(Rotas.CONFIGURACOES) }, navega = true)
    }) { padding ->
        OdColuna(padding) {
            OdTituloSecao("Documentos")
            Grade(documentos, abrir)
            OdTituloSecao("Cálculos")
            Grade(calculos, abrir)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(OdEspacos.e3)) {
                OdBotao("Configurações", { abrir(Rotas.CONFIGURACOES) }, Modifier.weight(1f), tipo = OdTipoBotao.Terciario, icone = OdIcones.Configuracoes, navega = true)
                OdBotao("Sobre", { abrir(Rotas.SOBRE) }, Modifier.weight(1f), tipo = OdTipoBotao.Terciario, icone = OdIcones.Info, navega = true)
            }
        }
    }
}

@Composable
private fun Grade(itens: List<Ferramenta>, abrir: (String) -> Unit) {
    OdGradeAtalhos(itens, colunas = 2) { f, mod ->
        OdCartaoAtalho(f.icone, odCorCategoria(f.cor), f.nome, { abrir(f.rota) }, mod, texto = f.texto, estilo = OdEstiloAtalho.Quadro)
    }
}
