package io.github.andrexagris.faztudo

import android.app.Application
import io.github.andrexagris.faztudo.dados.Banco
import io.github.andrexagris.faztudo.dados.Imagens
import io.github.andrexagris.faztudo.dados.Repositorio
import io.github.andrexagris.faztudo.logica.Bitolas

class FazTudoApp : Application() {
    val ajustes by lazy { Ajustes(this) }
    val repositorio by lazy { Repositorio(Banco.abrir(this).dao(), Imagens(this)) }
    val bitolas by lazy { Bitolas.ler(assets.open("bitolas.json").bufferedReader().use { it.readText() }) }
}
