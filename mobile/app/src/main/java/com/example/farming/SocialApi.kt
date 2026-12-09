package com.example.farming

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.POST
import retrofit2.http.Path

data class Comment(
    val id: Int,
    val postId: Int,
    val userId: Int,
    val username: String = "",
    val text: String = "",
    val createdAt: String = ""
)

data class CommentIn(val text: String)

data class RatingIn(val stars: Int)

data class RatingHistogram(
    val histogram: Map<String, Int> = emptyMap(),
    val count: Int = 0,
    val average: Double = 0.0
)

data class UserSocial(
    val followers: Int = 0,
    val following: Int = 0,
    val isFollowing: Boolean = false
)

interface SocialApi {

    @PUT("posts/{id}/like")
    suspend fun like(@Path("id") id: Int)

    @DELETE("posts/{id}/like")
    suspend fun unlike(@Path("id") id: Int)

    @PUT("posts/{id}/rating")
    suspend fun rate(@Path("id") id: Int, @Body body: RatingIn)

    @GET("users/{id}/ratings")
    suspend fun userRatings(@Path("id") id: Int): RatingHistogram

    @GET("users/{id}/social")
    suspend fun userSocial(@Path("id") id: Int): UserSocial

    @GET("posts/{id}/comments")
    suspend fun comments(@Path("id") id: Int): List<Comment>

    @POST("posts/{id}/comments")
    suspend fun addComment(@Path("id") id: Int, @Body body: CommentIn)

    @DELETE("comments/{id}")
    suspend fun deleteComment(@Path("id") id: Int)

    @POST("follows/{id}")
    suspend fun follow(@Path("id") id: Int)

    @DELETE("follows/{id}")
    suspend fun unfollow(@Path("id") id: Int)

    @GET("users/{id}/following")
    suspend fun following(@Path("id") id: Int): List<Int>
}