package com.example.farming

import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

data class FavoriteList(
    val id: Int,
    val name: String,
    val postIds: List<Int> = emptyList()
)

data class FavoriteListCreate(val name: String)

data class FavoriteItemBody(val postId: Int)

interface FavoritesApi {

    @GET("lists")
    suspend fun lists(): List<FavoriteList>

    @POST("lists")
    suspend fun createList(@Body body: FavoriteListCreate): FavoriteList

    @DELETE("lists/{id}")
    suspend fun deleteList(@Path("id") id: Int): ResponseBody

    @POST("lists/{id}/items")
    suspend fun addItem(@Path("id") id: Int, @Body body: FavoriteItemBody): FavoriteList

    @DELETE("lists/{id}/items/{postId}")
    suspend fun removeItem(
        @Path("id") id: Int,
        @Path("postId") postId: Int
    ): ResponseBody
}