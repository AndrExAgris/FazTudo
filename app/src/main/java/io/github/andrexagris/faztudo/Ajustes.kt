package io.github.andrexagris.faztudo

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.andrexagris.faztudo.logica.Unidade

/** Formato do PDF do recibo: bloquinho (210 × 99 mm, passa sozinho para A5 deitado se não couber) ou A4. */
enum class FormatoRecibo(val id: String, val nome: String) {
    Bloquinho("bloquinho", "Bloquinho (1/3 de A4)"), A4("a4", "A4");

    companion object { fun deId(id: String?) = entries.firstOrNull { it.id == id } ?: Bloquinho }
}

/** Configurações do app (as de aparência ficam com o Open Design). Observáveis pelo Compose. */
class Ajustes(contexto: Context) {
    private val sp = contexto.getSharedPreferences("faztudo", Context.MODE_PRIVATE)

    var unidade by mutableStateOf(Unidade.deId(sp.getString("unidade", null)))
        private set
    var formatoRecibo by mutableStateOf(FormatoRecibo.deId(sp.getString("formatoRecibo", null)))
        private set
    var rodapeRecibo by mutableStateOf(sp.getBoolean("rodapeRecibo", true))
        private set

    fun mudarUnidade(u: Unidade) { unidade = u; sp.edit().putString("unidade", u.id).apply() }
    fun mudarFormatoRecibo(f: FormatoRecibo) { formatoRecibo = f; sp.edit().putString("formatoRecibo", f.id).apply() }
    fun mudarRodapeRecibo(v: Boolean) { rodapeRecibo = v; sp.edit().putBoolean("rodapeRecibo", v).apply() }
}
