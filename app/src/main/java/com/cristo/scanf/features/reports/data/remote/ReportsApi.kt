package com.cristo.scanf.features.reports.data.remote

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

@Serializable
data class CreateReportRequestDto(
    val productId: Int,
    val type: String,
    val description: String,
)

@Serializable
data class CreateReportResponseDto(val id: Int, val status: String = "pending")

@Serializable
data class ReportProductDto(
    val id: Int,
    val barcode: String? = null,
    val name: String = "",
)

@Serializable
data class ReportDto(
    val id: Int,
    val type: String = "other",
    val description: String = "",
    val status: String = "pending",
    val adminResponse: String? = null,
    val createdAt: String = "",
    val product: ReportProductDto? = null,
)

@Serializable
data class ReportsResponseDto(val data: List<ReportDto> = emptyList())

interface ReportsApi {

    @POST("reports")
    suspend fun createReport(@Body body: CreateReportRequestDto): CreateReportResponseDto

    @GET("reports/mine")
    suspend fun getMyReports(): ReportsResponseDto
}
