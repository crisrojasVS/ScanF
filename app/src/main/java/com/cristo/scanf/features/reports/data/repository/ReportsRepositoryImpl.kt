package com.cristo.scanf.features.reports.data.repository

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.map
import com.cristo.scanf.core.network.safeApiCall
import com.cristo.scanf.features.reports.data.remote.CreateReportRequestDto
import com.cristo.scanf.features.reports.data.remote.ReportDto
import com.cristo.scanf.features.reports.data.remote.ReportsApi
import com.cristo.scanf.features.reports.domain.model.Report
import com.cristo.scanf.features.reports.domain.model.ReportStatus
import com.cristo.scanf.features.reports.domain.model.ReportType
import com.cristo.scanf.features.reports.domain.repository.ReportsRepository
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReportsRepositoryImpl @Inject constructor(
    private val api: ReportsApi,
) : ReportsRepository {

    override suspend fun createReport(productId: Int, type: ReportType, description: String): AppResult<Unit> =
        safeApiCall { api.createReport(CreateReportRequestDto(productId, type.value, description)) }
            .map { }

    override suspend fun getMyReports(): AppResult<List<Report>> =
        safeApiCall { api.getMyReports() }.map { response -> response.data.map { it.toDomain() } }
}

private fun ReportDto.toDomain() = Report(
    id = id,
    productName = product?.name.orEmpty(),
    type = ReportType.fromValue(type),
    description = description,
    status = ReportStatus.fromValue(status),
    adminResponse = adminResponse,
    createdAt = runCatching { Instant.parse(createdAt).toEpochMilli() }.getOrDefault(0L),
)
