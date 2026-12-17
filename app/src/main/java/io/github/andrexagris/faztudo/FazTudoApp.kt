package io.github.andrexagris.faztudo

import android.app.Application

class FazTudoApp : Application() {
    val ajustes by lazy { Ajustes(this) }
}
