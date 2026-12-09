package com.example.farming

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class MessagingViewModel : ViewModel() {

    private val api = ApiClient.create("messaging", MessagingApi::class.java)
    private val usersApi = ApiClient.create("users", UsersApi::class.java)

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
    var names by mutableStateOf<Map<Int, String>>(emptyMap())
        private set

    fun nameOf(id: Int): String = names[id] ?: ("User #" + id)

    private suspend fun resolveNames(ids: Collection<Int>) {
        for (id in ids.distinct()) {
            if (names.containsKey(id)) continue
            try {
                val u = usersApi.getUser(id)
                names = names + (id to u.username)
            } catch (e: Exception) {
            }
        }
    }

    fun reset() {
        conversations = emptyList()
        thread = emptyList()
        unread = 0
        openUserId = null
        error = null
    }

    fun closeThread() {
        openUserId = null
        thread = emptyList()
        load()
    }

    fun load() {
        viewModelScope.launch {
            error = null
            try {
                conversations = api.conversations()
                unread = api.unreadCount().unread
                resolveNames(conversations.map { it.userId })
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
                resolveNames(listOf(userId))
                load()
            } catch (e: Exception) {
                error = e.message ?: "Could not load thread"
            }
        }
    }

    fun openByUsername(name: String) {
        viewModelScope.launch {
            error = null
            try {
                val wanted = name.trim().lowercase()
                val match = usersApi.searchUsers(wanted).firstOrNull { it.username == wanted }
                if (match == null) {
                    error = "User not found: " + wanted
                } else {
                    names = names + (match.id to match.username)
                    openThread(match.id)
                }
            } catch (e: Exception) {
                error = e.message ?: "Could not find user"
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