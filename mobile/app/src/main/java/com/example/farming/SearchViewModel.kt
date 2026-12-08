package com.example.farming

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class SearchViewModel : ViewModel() {

    private val repo = UsersRepository()
    private val social = ApiClient.create("social", SocialApi::class.java)

    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var results by mutableStateOf<List<User>>(emptyList())
        private set
    var following by mutableStateOf<Set<Int>>(emptySet())
        private set

    fun search(text: String) {
        viewModelScope.launch {
            loading = true
            error = null
            repo.search(text.trim())
                .onSuccess { results = it }
                .onFailure { error = it.message }
            loading = false
        }
    }

    fun loadFollowing(myId: Int) {
        viewModelScope.launch {
            try {
                following = social.following(myId).toSet()
            } catch (e: Exception) {
                error = e.message ?: "Could not load following"
            }
        }
    }

    fun follow(userId: Int, myId: Int) {
        viewModelScope.launch {
            error = null
            try {
                social.follow(userId)
                loadFollowing(myId)
            } catch (e: Exception) {
                error = e.message ?: "Could not follow"
            }
        }
    }

    fun unfollow(userId: Int, myId: Int) {
        viewModelScope.launch {
            error = null
            try {
                social.unfollow(userId)
                loadFollowing(myId)
            } catch (e: Exception) {
                error = e.message ?: "Could not unfollow"
            }
        }
    }
}