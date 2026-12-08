package com.cristo.scanf.features.voice.domain.usecase

/** Convierte una frase dictada ("agrega leche, pan y huevos") en nombres de artículos. */
object SpokenItemsParser {

    private const val MAX_ITEMS = 20
    private const val MAX_NAME_LENGTH = 80

    private val leadingFillers = listOf(
        "agrega a la lista", "agregar a la lista", "añade a la lista", "añadir a la lista",
        "agrega", "agregar", "agregue", "añade", "añadir", "pon", "poner", "compra", "comprar",
        "necesito", "necesitamos", "quiero", "me falta", "me faltan", "apunta", "apuntar",
    )

    private val separators = Regex("""\s*(?:,|;|\s+y\s+|\s+e\s+|\s+más\s+|\s+ademas\s+|\s+además\s+)\s*""", RegexOption.IGNORE_CASE)

    fun parse(spoken: String): List<String> {
        var text = spoken.trim().lowercase()
        if (text.isEmpty()) return emptyList()

        // Quita "agrega…", "necesito…" al inicio (puede venir más de una muletilla).
        var changed = true
        while (changed) {
            changed = false
            for (filler in leadingFillers) {
                if (text == filler) return emptyList()
                if (text.startsWith("$filler ")) {
                    text = text.removePrefix("$filler ").trim()
                    changed = true
                    break
                }
            }
        }

        return text.split(separators)
            .map { it.trim().removePrefix("y ").removePrefix("e ").trim() }
            .filter { it.isNotEmpty() }
            .map { it.take(MAX_NAME_LENGTH).replaceFirstChar { c -> c.uppercase() } }
            .distinct()
            .take(MAX_ITEMS)
    }
}
