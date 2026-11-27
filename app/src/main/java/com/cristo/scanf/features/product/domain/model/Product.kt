package com.cristo.scanf.features.product.domain.model

enum class NutriScore(val letter: String, val label: String) {
    A("A", "Excelente"),
    B("B", "Buena"),
    C("C", "Regular"),
    D("D", "Poco saludable"),
    E("E", "Mala");

    companion object {
        fun fromValue(value: String?): NutriScore? =
            entries.firstOrNull { it.letter.equals(value, ignoreCase = true) }
    }
}

data class Nutrition(
    val calories: Double?,
    val fat: Double?,
    val sugars: Double?,
    val salt: Double?,
    val proteins: Double?,
)

data class Product(
    val id: Int,
    val barcode: String,
    val name: String,
    val brand: String?,
    val quantity: String?,
    val imageUrl: String?,
    val nutriScore: NutriScore?,
    val novaGroup: Int?,
    val nutrition: Nutrition,
    val ingredients: String?,
) {
    /** "Nestlé · 100 g" */
    val subtitle: String
        get() = listOfNotNull(brand?.takeIf { it.isNotBlank() }, quantity?.takeIf { it.isNotBlank() })
            .joinToString(" · ")
}

fun novaLabel(group: Int?): String = when (group) {
    1 -> "Sin procesar"
    2 -> "Ingrediente culinario"
    3 -> "Procesado"
    4 -> "Ultraprocesado"
    else -> "Sin dato"
}
