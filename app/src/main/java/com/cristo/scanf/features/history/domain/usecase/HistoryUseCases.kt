package com.cristo.scanf.features.history.domain.usecase

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.features.history.domain.model.ScanItem
import com.cristo.scanf.features.history.domain.model.ScanSummary
import com.cristo.scanf.features.history.domain.repository.HistoryRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveHistoryUseCase @Inject constructor(
    private val repository: HistoryRepository,
) {
    operator fun invoke(query: String = "", onlyFavorites: Boolean = false): Flow<List<ScanItem>> =
        repository.observeHistory(query, onlyFavorites)
}

class ObserveSummaryUseCase @Inject constructor(
    private val repository: HistoryRepository,
) {
    operator fun invoke(): Flow<ScanSummary> = repository.observeSummary()
}

class RefreshHistoryUseCase @Inject constructor(
    private val repository: HistoryRepository,
) {
    suspend operator fun invoke(): AppResult<Unit> = repository.refresh()
}

class DeleteScanUseCase @Inject constructor(
    private val repository: HistoryRepository,
) {
    suspend operator fun invoke(id: Int): AppResult<Unit> = repository.deleteScan(id)
}

class ClearHistoryUseCase @Inject constructor(
    private val repository: HistoryRepository,
) {
    suspend operator fun invoke(): AppResult<Unit> = repository.clearHistory()
}
