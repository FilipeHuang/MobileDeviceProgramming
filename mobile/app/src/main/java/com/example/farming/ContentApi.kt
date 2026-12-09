package com.example.farming

import okhttp3.MultipartBody
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

data class UploadResponse(val url: String)

interface ContentApi {

    @GET("categories")
    suspend fun categories(): List<String>

    @GET("posts")
    suspend fun posts(
        @Query("category") category: String? = null,
        @Query("sort") sort: String = "recent",
        @Query("search") search: String = "",
        @Query("authorId") authorId: Int? = null,
        @Query("limit") limit: Int = 50,
        @Query("followed") followed: String? = null,
        @Query("categories") categories: String? = null,
        @Query("userId") userId: Int? = null
    ): List<Post>

    @GET("posts/{id}")
    suspend fun post(@Path("id") id: Int): Post

    @POST("posts/{id}/view")
    suspend fun registerView(@Path("id") id: Int): ResponseBody

    @GET("users/{id}/stats")
    suspend fun userStats(@Path("id") id: Int): UserStats

    @Multipart
    @POST("uploads")
    suspend fun upload(@Part file: MultipartBody.Part): UploadResponse

    @POST("posts")
    suspend fun createPost(@Body body: PostCreate): ResponseBody

    @DELETE("posts/{id}")
    suspend fun deletePost(@Path("id") id: Int): ResponseBody
}