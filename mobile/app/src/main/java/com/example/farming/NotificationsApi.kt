package com.example.farming

import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

data class AppNotification(
    val id: Int,
    val userId: Int,
    val type: String = "",
    val text: String = "",
    val fromUserId: Int? = null,
    val postId: Int? = null,
    val read: Boolean = false,
    val createdAt: String = ""
)

data class UnreadCount(val unread: Int = 0)

interface NotificationsApi {

    @GET("notifications")
    suspend fun list(
        @Query("unreadOnly") unreadOnly: Boolean = false,
        @Query("limit") limit: Int = 30,
        @Query("offset") offset: Int = 0
    ): List<AppNotification>

    @GET("notifications/unread-count")
    suspend fun unreadCount(): UnreadCount

    @PATCH("notifications/{id}/read")
    suspend fun markRead(@Path("id") id: Int)

    @POST("notifications/read-all")
    suspend fun markAllRead()
}