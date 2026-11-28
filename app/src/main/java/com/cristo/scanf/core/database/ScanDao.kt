package com.cristo.scanf.core.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ScanDao {

    @Query(
        """
        SELECT * FROM scan_history
        WHERE (:query = '' OR name LIKE '%' || :query || '%' OR brand LIKE '%' || :query || '%')
          AND (:onlyFavorites = 0 OR isFavorite = 1)
        ORDER BY scannedAt DESC
        """,
    )
    abstract fun observe(query: String, onlyFavorites: Boolean): Flow<List<ScanEntity>>

    @Query("SELECT COUNT(*) FROM scan_history")
    abstract fun observeTotal(): Flow<Int>

    @Query("SELECT COUNT(DISTINCT productId) FROM scan_history WHERE isFavorite = 1")
    abstract fun observeFavoriteCount(): Flow<Int>

    @Query("SELECT COUNT(*) > 0 FROM scan_history WHERE productId = :productId AND isFavorite = 1")
    abstract fun observeIsFavorite(productId: Int): Flow<Boolean>

    @Upsert
    abstract suspend fun upsertAll(items: List<ScanEntity>)

    @Query("DELETE FROM scan_history")
    abstract suspend fun clear()

    @Query("DELETE FROM scan_history WHERE id = :id")
    abstract suspend fun deleteById(id: Int)

    @Query("UPDATE scan_history SET isFavorite = :favorite WHERE productId = :productId")
    abstract suspend fun setFavorite(productId: Int, favorite: Boolean)

    /** Sustituye la caché por la lista más reciente del servidor. */
    @Transaction
    open suspend fun replaceAll(items: List<ScanEntity>) {
        clear()
        upsertAll(items)
    }
}
