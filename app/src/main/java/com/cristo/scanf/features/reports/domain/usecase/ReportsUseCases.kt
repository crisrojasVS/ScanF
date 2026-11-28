package com.cristo.scanf.features.reports.domain.usecase

import com.cristo.scanf.core.common.AppError
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.features.reports.domain.model.MAX_REPORT_LENGTH
import com.cristo.scanf.features.reports.domain.model.MIN_REPORT_LENGTH
import com.cristo.scanf.features.reports.domain.model.Report
import com.cristo.scanf.features.reports.domain.model.ReportType
import com.cristo.scanf.features.reports.domain.repository.ReportsRepository
import javax.inject.Inject

/** El usuario reporta un dato incorrecto de un producto (proceso de moderación). */
class CreateReportUseCase @Inject constructor(private val repository: ReportsRepository) {
    suspend operator fun invoke(productId: Int, type: ReportType, description: String): AppResult<Unit> {
        val text = description.trim()
        if (text.length !in MIN_REPORT_LENGTH..MAX_REPORT_LENGTH) {
            return AppResult.Failure(
                AppError.Server(400, "Describe el problema ($MIN_REPORT_LENGTH a $MAX_REPORT_LENGTH caracteres)"),
            )
        }
        return repository.createReport(productId, type, text)
    }
}

class GetMyReportsUseCase @Inject constructor(private val repository: ReportsRepository) {
    suspend operator fun invoke(): AppResult<List<Report>> = repository.getMyReports()
}
