package com.example.farming

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class PublicProfileViewModel : ViewModel() {

    private val usersApi = ApiClient.create("users", UsersApi::class.java)
    private val contentApi = ApiClient.create("content", ContentApi::class.java)
    private val socialApi = ApiClient.create("social", SocialApi::class.java)

    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var user by mutableStateOf<User?>(null)
        private set
    var posts by mutableStateOf<List<Post>>(emptyList())
        private set
    var stats by mutableStateOf<UserStats?>(null)
        private set
    var social by mutableStateOf(UserSocial())
        private set

    fun load(userId: Int) {
        viewModelScope.launch {
            if (user?.id != userId) {
                user = null
                posts = emptyList()
                stats = null
                social = UserSocial()
            }
            loading = true
            error = null
            try {
                user = usersApi.getUser(userId)
                posts = contentApi.posts(authorId = userId, limit = 50)
            } catch (e: Exception) {
                error = e.message ?: "Could not load profile"
            }
            try {
                stats = contentApi.userStats(userId)
            } catch (e: Exception) {
            }
            loadSocial(userId)
            loading = false
        }
    }

    private suspend fun loadSocial(userId: Int) {
        try {
            social = socialApi.userSocial(userId)
        } catch (e: Exception) {
        }
    }

    fun follow(userId: Int) {
        viewModelScope.launch {
            error = null
            try {
                socialApi.follow(userId)
                loadSocial(userId)
            } catch (e: Exception) {
                error = e.message ?: "Could not follow"
            }
        }
    }

    fun unfollow(userId: Int) {
        viewModelScope.launch {
            error = null
            try {
                socialApi.unfollow(userId)
                loadSocial(userId)
            } catch (e: Exception) {
                error = e.message ?: "Could not unfollow"
            }
        }
    }
}