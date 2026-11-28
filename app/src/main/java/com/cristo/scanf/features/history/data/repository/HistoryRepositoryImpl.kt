package com.cristo.scanf.features.history.data.repository

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.common.map
import com.cristo.scanf.core.common.onSuccess
import com.cristo.scanf.core.database.ScanDao
import com.cristo.scanf.core.network.safeApiCall
import com.cristo.scanf.features.history.data.mapper.toDomain
import com.cristo.scanf.features.history.data.mapper.toEntity
import com.cristo.scanf.features.history.data.remote.HistoryApi
import com.cristo.scanf.features.history.domain.model.ScanItem
import com.cristo.scanf.features.history.domain.model.ScanSummary
import com.cristo.scanf.features.history.domain.repository.HistoryRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

@Singleton
class HistoryRepositoryImpl @Inject constructor(
    private val api: HistoryApi,
    private val dao: ScanDao,
) : HistoryRepository {

    override fun observeHistory(query: String, onlyFavorites: Boolean): Flow<List<ScanItem>> =
        dao.observe(query.trim(), onlyFavorites).map { list -> list.map { it.toDomain() } }

    override fun observeSummary(): Flow<ScanSummary> =
        combine(dao.observeTotal(), dao.observeFavoriteCount()) { total, favorites ->
            ScanSummary(totalScans = total, totalFavorites = favorites)
        }

    override suspend fun refresh(): AppResult<Unit> =
        safeApiCall { api.getHistory(page = 1, limit = PAGE_SIZE) }
            .map { page -> page.data.map { it.toEntity() } }
            .onSuccess { dao.replaceAll(it) }
            .map { }

    override suspend fun deleteScan(id: Int): AppResult<Unit> =
        safeApiCall { api.deleteScan(id) }
            .onSuccess { dao.deleteById(id) }

    override suspend fun clearHistory(): AppResult<Unit> =
        safeApiCall { api.clearHistory() }
            .onSuccess { dao.clear() }

    private companion object {
        const val PAGE_SIZE = 100
    }
}
