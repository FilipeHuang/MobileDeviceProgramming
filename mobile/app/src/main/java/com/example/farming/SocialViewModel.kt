package com.example.farming

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class SocialViewModel : ViewModel() {

    private val api = ApiClient.create("social", SocialApi::class.java)

    var error by mutableStateOf<String?>(null)
        private set
    var openPostId by mutableStateOf<Int?>(null)
        private set
    var comments by mutableStateOf<List<Comment>>(emptyList())
        private set

    fun like(postId: Int, onDone: () -> Unit) = run({ api.like(postId) }, onDone)

    fun unlike(postId: Int, onDone: () -> Unit) = run({ api.unlike(postId) }, onDone)

    fun rate(postId: Int, stars: Int, onDone: () -> Unit) =
        run({ api.rate(postId, RatingIn(stars)) }, onDone)

    fun openComments(postId: Int) {
        openPostId = postId
        loadComments()
    }

    fun closeComments() {
        openPostId = null
        comments = emptyList()
    }

    fun addComment(text: String, onDone: () -> Unit) {
        val id = openPostId ?: return
        run({ api.addComment(id, CommentIn(text)) }) {
            loadComments()
            onDone()
        }
    }

    fun deleteComment(commentId: Int, onDone: () -> Unit) {
        run({ api.deleteComment(commentId) }) {
            loadComments()
            onDone()
        }
    }

    private fun loadComments() {
        val id = openPostId ?: return
        viewModelScope.launch {
            try {
                comments = api.comments(id)
            } catch (e: Exception) {
                error = e.message ?: "Could not load comments"
            }
        }
    }

    private fun run(call: suspend () -> Unit, onDone: () -> Unit) {
        viewModelScope.launch {
            error = null
            try {
                call()
                onDone()
            } catch (e: Exception) {
                error = e.message ?: "Request failed"
            }
        }
    }
}