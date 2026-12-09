package com.example.farming

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class AuthViewModel : ViewModel() {

    private val repo = UsersRepository()

    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var currentUser by mutableStateOf<User?>(null)
        private set
    var isVisitor by mutableStateOf(false)
        private set

    init {
        SessionStore.load()?.let { (token, user) ->
            TokenStore.token = token
            currentUser = user
        }
    }

    fun login(username: String, password: String) {
        viewModelScope.launch {
            loading = true
            error = null
            repo.login(username.trim(), password)
                .onSuccess {
                    currentUser = it
                    isVisitor = false
                }
                .onFailure { error = it.message }
            loading = false
        }
    }

    fun register(username: String, password: String) {
        viewModelScope.launch {
            loading = true
            error = null
            repo.register(username.trim(), password)
                .onSuccess { login(username, password) }
                .onFailure {
                    error = it.message
                    loading = false
                }
        }
    }

    fun continueAsVisitor() {
        error = null
        isVisitor = true
    }

    fun exitVisitor() {
        isVisitor = false
    }

    fun clearError() {
        error = null
    }

    fun logout() {
        repo.logout()
        currentUser = null
        isVisitor = false
    }
}