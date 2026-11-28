package com.cristo.scanf.features.favorites.domain.repository

import com.cristo.scanf.core.common.AppResult
import kotlinx.coroutines.flow.Flow

interface FavoritesRepository {
    fun observeIsFavorite(productId: Int): Flow<Boolean>

    /** Marca o desmarca un producto como favorito en el servidor y en la caché. */
    suspend fun setFavorite(productId: Int, favorite: Boolean): AppResult<Unit>
}
