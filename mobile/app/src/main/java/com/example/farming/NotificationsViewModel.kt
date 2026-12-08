package com.example.farming

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class NotificationsViewModel : ViewModel() {

    private val api = ApiClient.create("notifications", NotificationsApi::class.java)

    var items by mutableStateOf<List<AppNotification>>(emptyList())
        private set
    var unread by mutableStateOf(0)
        private set
    var unreadOnly by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun load() {
        viewModelScope.launch {
            error = null
            try {
                items = api.list(unreadOnly = unreadOnly)
                unread = api.unreadCount().unread
            } catch (e: Exception) {
                error = e.message ?: "Could not load notifications"
            }
        }
    }

    fun toggleUnreadOnly() {
        unreadOnly = !unreadOnly
        load()
    }

    fun markRead(id: Int) {
        viewModelScope.launch {
            error = null
            try {
                api.markRead(id)
                load()
            } catch (e: Exception) {
                error = e.message ?: "Could not mark as read"
            }
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            error = null
            try {
                api.markAllRead()
                load()
            } catch (e: Exception) {
                error = e.message ?: "Could not mark all as read"
            }
        }
    }
}