package io.github.andrexagris.faztudo.logica

/** Unidade de comprimento das calculadoras. [mm] = quantos milímetros vale 1 unidade. */
enum class Unidade(val id: String, val sigla: String, val mm: Double) {
    Mm("mm", "mm", 1.0), Cm("cm", "cm", 10.0), M("m", "m", 1000.0);

    companion object { fun deId(id: String?) = entries.firstOrNull { it.id == id } ?: Cm }
}
