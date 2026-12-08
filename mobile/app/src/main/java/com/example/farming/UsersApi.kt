package com.example.farming

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

data class Credentials(
    val username: String,
    val password: String
)

data class User(
    val id: Int,
    val username: String,
    val description: String?,
    val avatarUrl: String?
)

data class LoginResponse(
    val token: String,
    val user: User
)

data class ProfileUpdate(
    val description: String?,
    val avatarUrl: String?
)

interface UsersApi {
    @POST("auth/register")
    suspend fun register(@Body body: Credentials): User

    @POST("auth/login")
    suspend fun login(@Body body: Credentials): LoginResponse

    @GET("users")
    suspend fun searchUsers(@Query("search") search: String = ""): List<User>

    @GET("users/{id}")
    suspend fun getUser(@Path("id") id: Int): User

    @PUT("users/me")
    suspend fun updateMe(@Body body: ProfileUpdate): User
}