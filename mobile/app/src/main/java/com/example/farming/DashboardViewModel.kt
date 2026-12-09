package com.example.farming

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

data class UserStats(
    val posts: Int = 0,
    val views: Int = 0,
    val likes: Int = 0,
    val comments: Int = 0,
    val ratingAvg: Double = 0.0,
    val ratingCount: Int = 0
)

class DashboardViewModel : ViewModel() {

    private val api = ApiClient.create("content", ContentApi::class.java)
    private val socialApi = ApiClient.create("social", SocialApi::class.java)

    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var ratingsError by mutableStateOf<String?>(null)
        private set
    var stats by mutableStateOf(UserStats())
        private set
    var posts by mutableStateOf<List<Post>>(emptyList())
        private set
    var ratings by mutableStateOf(RatingHistogram())
        private set

    fun reset() {
        stats = UserStats()
        posts = emptyList()
        ratings = RatingHistogram()
        error = null
        ratingsError = null
    }

    fun load(userId: Int) {
        viewModelScope.launch {
            loading = true
            error = null
            ratingsError = null
            try {
                stats = api.userStats(userId)
                posts = api.posts(authorId = userId, sort = "recent", limit = 100)
            } catch (e: Exception) {
                error = e.message ?: "Could not load statistics"
            }
            try {
                ratings = socialApi.userRatings(userId)
            } catch (e: Exception) {
                ratingsError = "Ratings are unavailable right now"
            }
            loading = false
        }
    }
}