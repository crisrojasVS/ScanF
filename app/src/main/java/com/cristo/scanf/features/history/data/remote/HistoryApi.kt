package com.cristo.scanf.features.history.data.remote

import com.cristo.scanf.features.history.data.remote.dto.ScansPageDto
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface HistoryApi {

    @GET("scans")
    suspend fun getHistory(
        @Query("page") page: Int,
        @Query("limit") limit: Int,
    ): ScansPageDto

    @DELETE("scans/{id}")
    suspend fun deleteScan(@Path("id") id: Int)

    @DELETE("scans")
    suspend fun clearHistory()
}
