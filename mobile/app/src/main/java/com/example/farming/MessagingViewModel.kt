package com.example.farming

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class MessagingViewModel : ViewModel() {

    private val api = ApiClient.create("messaging", MessagingApi::class.java)

    var conversations by mutableStateOf<List<Conversation>>(emptyList())
        private set
    var thread by mutableStateOf<List<ChatMessage>>(emptyList())
        private set
    var unread by mutableStateOf(0)
        private set
    var openUserId by mutableStateOf<Int?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun reset() {
        conversations = emptyList()
        thread = emptyList()
        unread = 0
        openUserId = null
        error = null
    }

    fun load() {
        viewModelScope.launch {
            error = null
            try {
                conversations = api.conversations()
                unread = api.unreadCount().unread
            } catch (e: Exception) {
                error = e.message ?: "Could not load messages"
            }
        }
    }

    fun openThread(userId: Int) {
        viewModelScope.launch {
            error = null
            try {
                openUserId = userId
                thread = api.thread(userId)
                load()
            } catch (e: Exception) {
                error = e.message ?: "Could not load thread"
            }
        }
    }

    fun send(toUserId: Int, text: String) {
        viewModelScope.launch {
            error = null
            try {
                api.send(MessageIn(toUserId, text))
                openThread(toUserId)
            } catch (e: Exception) {
                error = e.message ?: "Could not send"
            }
        }
    }
}