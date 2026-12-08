package com.example.farming

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class FeedViewModel : ViewModel() {

    private val api = ApiClient.create("content", ContentApi::class.java)

    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var posts by mutableStateOf<List<Post>>(emptyList())
        private set
    var categories by mutableStateOf<List<String>>(emptyList())
        private set
    var selectedCategory by mutableStateOf<String?>(null)
        private set

    fun load() {
        viewModelScope.launch {
            loading = true
            error = null
            try {
                if (categories.isEmpty()) categories = api.categories()
                posts = api.posts(category = selectedCategory)
            } catch (e: Exception) {
                error = e.message ?: "Could not load posts"
            }
            loading = false
        }
    }

    fun selectCategory(category: String?) {
        selectedCategory = category
        load()
    }

    fun createPost(text: String, category: String, tags: List<String>) {
        viewModelScope.launch {
            error = null
            try {
                api.createPost(PostCreate(text = text, category = category, tags = tags))
                load()
            } catch (e: Exception) {
                error = e.message ?: "Could not create post"
            }
        }
    }

    fun deletePost(id: Int) {
        viewModelScope.launch {
            error = null
            try {
                api.deletePost(id)
                load()
            } catch (e: Exception) {
                error = e.message ?: "Could not delete post"
            }
        }
    }
}