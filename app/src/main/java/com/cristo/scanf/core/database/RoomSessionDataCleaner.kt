package com.cristo.scanf.core.database

import com.cristo.scanf.core.session.SessionDataCleaner
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class RoomSessionDataCleaner @Inject constructor(
    private val database: AppDatabase,
) : SessionDataCleaner {

    override suspend fun clearUserData() = withContext(Dispatchers.IO) {
        database.clearAllTables()
    }
}
