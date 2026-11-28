package com.cristo.scanf.features.admin.domain.model

import com.cristo.scanf.core.session.UserRole
import com.cristo.scanf.features.reports.domain.model.ReportStatus
import com.cristo.scanf.features.reports.domain.model.ReportType

data class TopProduct(val productId: Int, val name: String, val scans: Int)

data class AdminStats(
    val totalUsers: Int,
    val totalScans: Int,
    val totalProducts: Int,
    val pendingReports: Int,
    val newMessages: Int,
    val topProducts: List<TopProduct>,
)

data class AdminUser(
    val id: Int,
    val name: String,
    val email: String,
    val role: UserRole,
    val isActive: Boolean,
)

data class AdminReport(
    val id: Int,
    val type: ReportType,
    val description: String,
    val status: ReportStatus,
    val adminResponse: String?,
    val createdAt: Long,
    val productName: String,
    val barcode: String?,
    val userName: String,
    val userEmail: String,
)

/** Valores nutricionales corregidos por el administrador al resolver un reporte. */
data class NutritionChanges(
    val calories: Double? = null,
    val fat: Double? = null,
    val sugars: Double? = null,
    val salt: Double? = null,
    val proteins: Double? = null,
) {
    val isEmpty: Boolean
        get() = calories == null && fat == null && sugars == null && salt == null && proteins == null
}

enum class MessageStatus(val value: String, val label: String) {
    NEW("new", "Nuevos"),
    READ("read", "Leídos"),
    ANSWERED("answered", "Respondidos");

    companion object {
        fun fromValue(value: String?): MessageStatus = entries.firstOrNull { it.value == value } ?: NEW
    }
}

data class AdminMessage(
    val id: Int,
    val name: String,
    val email: String,
    val subject: String,
    val message: String,
    val status: MessageStatus,
    val adminResponse: String?,
    val createdAt: Long,
)

/** Datos del formulario de producto (crear o editar). */
data class ProductDraft(
    val barcode: String,
    val name: String,
    val brand: String?,
    val quantity: String?,
    val imageUrl: String?,
    val nutriScore: String?,
    val novaGroup: Int?,
    val calories: Double?,
    val fat: Double?,
    val sugars: Double?,
    val salt: Double?,
    val proteins: Double?,
    val ingredients: String?,
)
