package com.example.farming

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ContentApi {

    @GET("categories")
    suspend fun categories(): List<String>

    @GET("posts")
    suspend fun posts(
        @Query("category") category: String? = null,
        @Query("sort") sort: String = "recent",
        @Query("search") search: String = "",
        @Query("authorId") authorId: Int? = null,
        @Query("tag") tag: String? = null,
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0
    ): List<Post>

    @GET("posts/{id}")
    suspend fun post(@Path("id") id: Int): Post

    @POST("posts")
    suspend fun createPost(@Body body: PostCreate): Post

    @DELETE("posts/{id}")
    suspend fun deletePost(@Path("id") id: Int)
}