package com.cristo.scanf.features.favorites.domain.usecase

import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.features.favorites.domain.repository.FavoritesRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveIsFavoriteUseCase @Inject constructor(
    private val repository: FavoritesRepository,
) {
    operator fun invoke(productId: Int): Flow<Boolean> = repository.observeIsFavorite(productId)
}

class SetFavoriteUseCase @Inject constructor(
    private val repository: FavoritesRepository,
) {
    suspend operator fun invoke(productId: Int, favorite: Boolean): AppResult<Unit> =
        repository.setFavorite(productId, favorite)
}
