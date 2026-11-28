package com.cristo.scanf.features.admin.data.remote

import com.cristo.scanf.features.product.data.remote.dto.ProductDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Endpoints protegidos con rol admin (la API responde 403 a un usuario normal). */
interface AdminApi {

    // Estadísticas y alertas
    @GET("admin/stats")
    suspend fun getStats(): AdminStatsDto

    @POST("admin/notifications")
    suspend fun sendAlert(@Body body: AlertRequestDto)

    // Usuarios
    @GET("admin/users")
    suspend fun getUsers(@Query("q") query: String?): AdminUsersResponseDto

    @POST("admin/users")
    suspend fun createUser(@Body body: CreateUserRequestDto): AdminUserDto

    @PATCH("admin/users/{id}")
    suspend fun updateUser(@Path("id") id: Int, @Body body: UpdateUserRequestDto): AdminUserDto

    @DELETE("admin/users/{id}")
    suspend fun deleteUser(@Path("id") id: Int)

    // Productos (CRUD)
    @GET("products")
    suspend fun getProducts(@Query("q") query: String?, @Query("limit") limit: Int): AdminProductsResponseDto

    @GET("products/{id}")
    suspend fun getProduct(@Path("id") id: Int): ProductDto

    @POST("products")
    suspend fun createProduct(@Body body: ProductRequestDto): ProductDto

    @PUT("products/{id}")
    suspend fun updateProduct(@Path("id") id: Int, @Body body: ProductRequestDto): ProductDto

    @DELETE("products/{id}")
    suspend fun deleteProduct(@Path("id") id: Int)

    // Reportes
    @GET("reports")
    suspend fun getReports(@Query("status") status: String): AdminReportsResponseDto

    @PATCH("reports/{id}/resolve")
    suspend fun resolveReport(@Path("id") id: Int, @Body body: ResolveReportRequestDto): ResolveReportResponseDto

    @DELETE("reports/{id}")
    suspend fun deleteReport(@Path("id") id: Int)

    // Mensajes de Contáctame
    @GET("contact")
    suspend fun getMessages(@Query("status") status: String): AdminMessagesResponseDto

    @PATCH("contact/{id}")
    suspend fun updateMessage(@Path("id") id: Int, @Body body: UpdateMessageRequestDto): AdminMessageDto

    @DELETE("contact/{id}")
    suspend fun deleteMessage(@Path("id") id: Int)
}
