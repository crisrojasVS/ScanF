package com.cristo.scanf.features.reports.domain.model

enum class ReportType(val value: String, val label: String) {
    WRONG_NUTRITION("wrong_nutrition", "Valores nutricionales"),
    WRONG_INGREDIENTS("wrong_ingredients", "Ingredientes"),
    WRONG_NAME("wrong_name", "Nombre o marca"),
    WRONG_IMAGE("wrong_image", "Imagen"),
    OTHER("other", "Otro");

    companion object {
        fun fromValue(value: String?): ReportType = entries.firstOrNull { it.value == value } ?: OTHER
    }
}

enum class ReportStatus(val value: String, val label: String) {
    PENDING("pending", "En revisión"),
    RESOLVED("resolved", "Resuelto"),
    REJECTED("rejected", "Rechazado");

    companion object {
        fun fromValue(value: String?): ReportStatus = entries.firstOrNull { it.value == value } ?: PENDING
    }
}

data class Report(
    val id: Int,
    val productName: String,
    val type: ReportType,
    val description: String,
    val status: ReportStatus,
    val adminResponse: String?,
    val createdAt: Long,
)

const val MIN_REPORT_LENGTH = 10
const val MAX_REPORT_LENGTH = 500
