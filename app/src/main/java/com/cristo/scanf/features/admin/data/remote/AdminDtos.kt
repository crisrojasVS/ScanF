package com.cristo.scanf.features.admin.data.remote

import com.cristo.scanf.features.product.data.remote.dto.NutritionDto
import com.cristo.scanf.features.product.data.remote.dto.ProductDto
import com.cristo.scanf.features.reports.data.remote.ReportProductDto
import kotlinx.serialization.Serializable

// --- Estadísticas y alertas ---------------------------------------------

@Serializable
data class TopProductDto(val productId: Int, val name: String, val scans: Int = 0)

@Serializable
data class AdminStatsDto(
    val totalUsers: Int = 0,
    val totalScans: Int = 0,
    val totalProducts: Int = 0,
    val pendingReports: Int = 0,
    val newMessages: Int = 0,
    val topProducts: List<TopProductDto> = emptyList(),
)

/** Con barcode: solo a quienes escanearon ese producto. Sin barcode: audience = "all". */
@Serializable
data class AlertRequestDto(
    val title: String,
    val body: String,
    val barcode: String? = null,
    val audience: String? = null,
)

// --- Usuarios -------------------------------------------------------------

@Serializable
data class AdminUserDto(
    val id: Int,
    val name: String,
    val email: String,
    val role: String = "user",
    val isActive: Boolean = true,
    val createdAt: String = "",
)

@Serializable
data class AdminUsersResponseDto(val data: List<AdminUserDto> = emptyList())

@Serializable
data class CreateUserRequestDto(
    val name: String,
    val email: String,
    val password: String,
    val role: String,
)

@Serializable
data class UpdateUserRequestDto(val role: String? = null, val isActive: Boolean? = null)

// --- Productos ------------------------------------------------------------

@Serializable
data class AdminProductsResponseDto(val data: List<ProductDto> = emptyList())

@Serializable
data class ProductRequestDto(
    val barcode: String,
    val name: String,
    val brand: String? = null,
    val quantity: String? = null,
    val imageUrl: String? = null,
    val nutriscore: String? = null,
    val novaGroup: Int? = null,
    val nutrition: NutritionDto? = null,
    val ingredients: String? = null,
)

// --- Reportes -------------------------------------------------------------

@Serializable
data class ReportUserDto(val id: Int, val name: String = "", val email: String = "")

@Serializable
data class AdminReportDto(
    val id: Int,
    val type: String = "other",
    val description: String = "",
    val status: String = "pending",
    val adminResponse: String? = null,
    val createdAt: String = "",
    val product: ReportProductDto? = null,
    val user: ReportUserDto? = null,
)

@Serializable
data class AdminReportsResponseDto(val data: List<AdminReportDto> = emptyList())

@Serializable
data class ResolveReportRequestDto(
    val status: String,
    val adminResponse: String,
    val productChanges: NutritionDto? = null,
)

@Serializable
data class ResolveReportResponseDto(val id: Int, val status: String = "resolved")

// --- Mensajes de Contáctame -----------------------------------------------

@Serializable
data class AdminMessageDto(
    val id: Int,
    val name: String = "",
    val email: String = "",
    val subject: String = "",
    val message: String = "",
    val status: String = "new",
    val adminResponse: String? = null,
    val createdAt: String = "",
)

@Serializable
data class AdminMessagesResponseDto(val data: List<AdminMessageDto> = emptyList())

@Serializable
data class UpdateMessageRequestDto(val status: String? = null, val adminResponse: String? = null)
