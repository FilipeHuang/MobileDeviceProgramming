package com.example.farming

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

data class PostShare(
    val id: Int,
    val postId: Int,
    val fromUserId: Int,
    val fromUsername: String,
    val toUserId: Int,
    val createdAt: String
)

data class PostShareBody(
    val postId: Int,
    val toUserId: Int
)

interface SharesApi {

    @POST("shares")
    suspend fun share(@Body body: PostShareBody): PostShare

    @GET("shares/received")
    suspend fun received(): List<PostShare>
}