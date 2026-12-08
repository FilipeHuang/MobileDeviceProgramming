package com.example.farming

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

data class MessageIn(val toUserId: Int, val text: String)

data class ChatMessage(
    val id: Int = 0,
    val senderId: Int = 0,
    val senderUsername: String = "",
    val recipientId: Int = 0,
    val text: String = "",
    val read: Boolean = false,
    val createdAt: String = ""
)

data class Conversation(
    val userId: Int = 0,
    val lastMessage: ChatMessage? = null,
    val unread: Int = 0
)

data class MessageUnread(val unread: Int = 0)

interface MessagingApi {

    @GET("conversations")
    suspend fun conversations(): List<Conversation>

    @GET("messages/unread-count")
    suspend fun unreadCount(): MessageUnread

    @GET("messages/with/{id}")
    suspend fun thread(
        @Path("id") id: Int,
        @Query("limit") limit: Int = 50
    ): List<ChatMessage>

    @POST("messages")
    suspend fun send(@Body body: MessageIn): ChatMessage
}