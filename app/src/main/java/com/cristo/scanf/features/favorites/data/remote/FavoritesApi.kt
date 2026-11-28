package com.cristo.scanf.features.favorites.data.remote

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.POST
import retrofit2.http.Path

@Serializable
data class FavoriteRequestDto(val productId: Int)

interface FavoritesApi {

    @POST("favorites")
    suspend fun addFavorite(@Body body: FavoriteRequestDto)

    @DELETE("favorites/{productId}")
    suspend fun removeFavorite(@Path("productId") productId: Int)
}
