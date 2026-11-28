package com.cristo.scanf.features.notifications.data.remote

import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class DeviceRequestDto(val fcmToken: String, val platform: String = "android")

@Serializable
data class NotificationDto(
    val id: Int,
    val title: String,
    val body: String,
    val type: String = "system",
    val refId: Int? = null,
    val barcode: String? = null,
    val isRead: Boolean = false,
    val createdAt: String = "",
)

@Serializable
data class NotificationsPageDto(val data: List<NotificationDto> = emptyList())

interface NotificationsApi {

    /** Registra (o actualiza) el token FCM del dispositivo para el usuario con sesión. */
    @POST("devices")
    suspend fun registerDevice(@Body body: DeviceRequestDto)

    @DELETE("devices/{fcmToken}")
    suspend fun unregisterDevice(@Path("fcmToken") fcmToken: String)

    @GET("notifications")
    suspend fun getNotifications(
        @Query("page") page: Int,
        @Query("limit") limit: Int,
    ): NotificationsPageDto

    @PATCH("notifications/{id}/read")
    suspend fun markRead(@Path("id") id: Int): NotificationDto

    @DELETE("notifications/{id}")
    suspend fun deleteNotification(@Path("id") id: Int)
}
