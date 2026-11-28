package com.cristo.scanf.features.reports.domain.repository

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.features.reports.domain.model.Report
import com.cristo.scanf.features.reports.domain.model.ReportType

interface ReportsRepository {
    suspend fun createReport(productId: Int, type: ReportType, description: String): AppResult<Unit>
    suspend fun getMyReports(): AppResult<List<Report>>
}
