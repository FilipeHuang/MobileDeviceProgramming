package com.example.farming

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class SharesViewModel : ViewModel() {

    private val api = ApiClient.create("social", SharesApi::class.java)
    private val contentApi = ApiClient.create("content", ContentApi::class.java)
    private val repo = UsersRepository()

    var received by mutableStateOf<List<PostShare>>(emptyList())
        private set
    var receivedPosts by mutableStateOf<Map<Int, Post>>(emptyMap())
        private set
    var userResults by mutableStateOf<List<User>>(emptyList())
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var message by mutableStateOf("")
        private set

    fun reset() {
        received = emptyList()
        receivedPosts = emptyMap()
        userResults = emptyList()
        error = null
        message = ""
    }

    fun loadReceived() {
        viewModelScope.launch {
            error = null
            try {
                val shares = api.received()
                val posts = mutableMapOf<Int, Post>()
                shares.map { it.postId }.distinct().forEach { id ->
                    try {
                        posts[id] = contentApi.post(id)
                    } catch (e: Exception) {
                    }
                }
                received = shares
                receivedPosts = posts
            } catch (e: Exception) {
                error = e.message ?: "Could not load shares"
            }
        }
    }

    fun searchUsers(text: String, myId: Int) {
        viewModelScope.launch {
            error = null
            repo.search(text.trim())
                .onSuccess { list -> userResults = list.filter { it.id != myId } }
                .onFailure { error = it.message }
        }
    }

    fun clearUsers() {
        userResults = emptyList()
    }

    fun share(postId: Int, toUserId: Int, toUsername: String) {
        viewModelScope.launch {
            error = null
            try {
                api.share(PostShareBody(postId, toUserId))
                message = "Post " + postId + " shared with " + toUsername
                userResults = emptyList()
            } catch (e: Exception) {
                error = e.message ?: "Could not share"
            }
        }
    }
}