package com.cristo.scanf.features.lists.data.remote

import com.cristo.scanf.features.lists.data.remote.dto.AddItemRequestDto
import com.cristo.scanf.features.lists.data.remote.dto.ListItemDto
import com.cristo.scanf.features.lists.data.remote.dto.ListNameRequestDto
import com.cristo.scanf.features.lists.data.remote.dto.ShoppingListDetailDto
import com.cristo.scanf.features.lists.data.remote.dto.ShoppingListDto
import com.cristo.scanf.features.lists.data.remote.dto.ShoppingListsResponseDto
import com.cristo.scanf.features.lists.data.remote.dto.UpdateItemRequestDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ListsApi {

    @GET("lists")
    suspend fun getLists(): ShoppingListsResponseDto

    @POST("lists")
    suspend fun createList(@Body body: ListNameRequestDto): ShoppingListDto

    @GET("lists/{id}")
    suspend fun getList(@Path("id") id: Int): ShoppingListDetailDto

    @PUT("lists/{id}")
    suspend fun renameList(@Path("id") id: Int, @Body body: ListNameRequestDto): ShoppingListDto

    @DELETE("lists/{id}")
    suspend fun deleteList(@Path("id") id: Int)

    @POST("lists/{id}/items")
    suspend fun addItem(@Path("id") id: Int, @Body body: AddItemRequestDto): ListItemDto

    @PATCH("lists/{id}/items/{itemId}")
    suspend fun updateItem(
        @Path("id") id: Int,
        @Path("itemId") itemId: Int,
        @Body body: UpdateItemRequestDto,
    ): ListItemDto

    @DELETE("lists/{id}/items/{itemId}")
    suspend fun removeItem(@Path("id") id: Int, @Path("itemId") itemId: Int)

    @DELETE("lists/{id}/items")
    suspend fun clearChecked(@Path("id") id: Int, @Query("checked") checked: Boolean = true)
}
