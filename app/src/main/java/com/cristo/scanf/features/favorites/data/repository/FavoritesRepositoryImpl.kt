package com.cristo.scanf.features.favorites.data.repository

import com.cristo.scanf.core.common.AppError
import com.cristo.scanf.core.common.AppResult
import com.cristo.scanf.core.database.ScanDao
import com.cristo.scanf.core.network.safeApiCall
import com.cristo.scanf.features.favorites.data.remote.FavoriteRequestDto
import com.cristo.scanf.features.favorites.data.remote.FavoritesApi
import com.cristo.scanf.features.favorites.domain.repository.FavoritesRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class FavoritesRepositoryImpl @Inject constructor(
    private val api: FavoritesApi,
    private val dao: ScanDao,
) : FavoritesRepository {

    override fun observeIsFavorite(productId: Int): Flow<Boolean> = dao.observeIsFavorite(productId)

    override suspend fun setFavorite(productId: Int, favorite: Boolean): AppResult<Unit> {
        val result = safeApiCall {
            if (favorite) api.addFavorite(FavoriteRequestDto(productId)) else api.removeFavorite(productId)
        }
        return when {
            result is AppResult.Success || result.isAlreadyInDesiredState(favorite) -> {
                dao.setFavorite(productId, favorite)
                AppResult.Success(Unit)
            }
            else -> result
        }
    }

    /** 409 al agregar (ya era favorito) o 404 al quitar (ya no lo era): el resultado es el deseado. */
    private fun AppResult<Unit>.isAlreadyInDesiredState(favorite: Boolean): Boolean {
        val error = (this as? AppResult.Failure)?.error ?: return false
        return if (favorite) {
            error is AppError.Server && error.code == 409
        } else {
            error is AppError.NotFound || (error is AppError.Server && error.code == 404)
        }
    }
}
