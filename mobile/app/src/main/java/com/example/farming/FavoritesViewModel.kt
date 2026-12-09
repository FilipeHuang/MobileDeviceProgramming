package com.example.farming

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class FavoritesViewModel : ViewModel() {

    private val api = ApiClient.create("social", FavoritesApi::class.java)
    private val contentApi = ApiClient.create("content", ContentApi::class.java)

    var lists by mutableStateOf<List<FavoriteList>>(emptyList())
        private set
    var openListId by mutableStateOf<Int?>(null)
        private set
    var openPosts by mutableStateOf<List<Post>>(emptyList())
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var message by mutableStateOf("")
        private set

    fun reset() {
        lists = emptyList()
        openListId = null
        openPosts = emptyList()
        error = null
        message = ""
    }

    fun load() {
        viewModelScope.launch {
            error = null
            try {
                refresh()
            } catch (e: Exception) {
                error = e.message ?: "Could not load lists"
            }
        }
    }

    fun create(name: String) {
        viewModelScope.launch {
            error = null
            try {
                api.createList(FavoriteListCreate(name))
                message = "List created: " + name
                refresh()
            } catch (e: Exception) {
                error = e.message ?: "Could not create list"
            }
        }
    }

    fun delete(id: Int) {
        viewModelScope.launch {
            error = null
            try {
                api.deleteList(id)
                if (openListId == id) {
                    openListId = null
                    openPosts = emptyList()
                }
                message = "List deleted"
                refresh()
            } catch (e: Exception) {
                error = e.message ?: "Could not delete list"
            }
        }
    }

    fun open(id: Int) {
        viewModelScope.launch {
            error = null
            try {
                openListId = id
                refresh()
            } catch (e: Exception) {
                error = e.message ?: "Could not open list"
            }
        }
    }

    fun close() {
        openListId = null
        openPosts = emptyList()
    }

    fun addPost(listId: Int, postId: Int) {
        viewModelScope.launch {
            error = null
            try {
                api.addItem(listId, FavoriteItemBody(postId))
                message = "Post " + postId + " saved"
                refresh()
            } catch (e: Exception) {
                error = e.message ?: "Could not save post"
            }
        }
    }

    fun removePost(listId: Int, postId: Int) {
        viewModelScope.launch {
            error = null
            try {
                api.removeItem(listId, postId)
                message = "Post " + postId + " removed"
                refresh()
            } catch (e: Exception) {
                error = e.message ?: "Could not remove post"
            }
        }
    }

    private suspend fun refresh() {
        lists = api.lists()
        val id = openListId
        if (id != null) {
            val ids = lists.firstOrNull { it.id == id }?.postIds ?: emptyList()
            openPosts = ids.mapNotNull {
                try {
                    contentApi.post(it)
                } catch (e: Exception) {
                    null
                }
            }
        }
    }
}