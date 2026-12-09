package com.example.farming

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class NotificationsViewModel : ViewModel() {

    private val api = ApiClient.create("notifications", NotificationsApi::class.java)

    private val seenIds = mutableSetOf<Int>()
    private var primed = false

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

    fun resetPolling() {
        seenIds.clear()
        primed = false
        items = emptyList()
        unread = 0
    }

    fun poll(context: Context) {
        viewModelScope.launch {
            try {
                val unreadList = api.list(unreadOnly = true, limit = 30)
                if (!primed) {
                    seenIds.addAll(unreadList.map { it.id })
                    primed = true
                } else {
                    val fresh = unreadList.filter { it.id !in seenIds }
                    fresh.forEach {
                        NotificationHelper.show(context, it.id, "Farming", it.text)
                        seenIds.add(it.id)
                    }
                    if (fresh.isNotEmpty()) load()
                }
                unread = api.unreadCount().unread
            } catch (e: Exception) {
                // Silent: polling must never disturb the user when offline.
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