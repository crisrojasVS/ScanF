package com.cristo.scanf.features.history.domain.repository

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.features.history.domain.model.ScanItem
import com.cristo.scanf.features.history.domain.model.ScanSummary
import kotlinx.coroutines.flow.Flow

/**
 * Historial offline-first: la UI siempre observa la caché local (Room);
 * [refresh] la actualiza con el servidor cuando hay red.
 */
interface HistoryRepository {
    fun observeHistory(query: String, onlyFavorites: Boolean): Flow<List<ScanItem>>
    fun observeSummary(): Flow<ScanSummary>

    suspend fun refresh(): AppResult<Unit>
    suspend fun deleteScan(id: Int): AppResult<Unit>
    suspend fun clearHistory(): AppResult<Unit>
}
