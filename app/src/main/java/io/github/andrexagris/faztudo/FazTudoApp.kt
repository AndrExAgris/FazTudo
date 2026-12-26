package io.github.andrexagris.faztudo

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import io.github.andrexagris.faztudo.dados.Banco
import io.github.andrexagris.faztudo.dados.Imagens
import io.github.andrexagris.faztudo.dados.Repositorio
import io.github.andrexagris.faztudo.logica.Bitolas

class FazTudoApp : Application() {
    val ajustes by lazy { Ajustes(this) }
    val repositorio by lazy { Repositorio(Banco.abrir(this).dao(), Imagens(this)) }
    val bitolas by lazy { Bitolas.ler(assets.open("bitolas.json").bufferedReader().use { it.readText() }) }

    override fun onCreate() {
        super.onCreate()
        // Fotos e assinaturas de documentos excluídos. Com folga, para não disputar com a abertura do app.
        CoroutineScope(Dispatchers.IO).launch {
            delay(5_000)
            try { repositorio.limparImagens() } catch (_: Exception) { /* fica para a próxima abertura */ }
        }
    }
}
