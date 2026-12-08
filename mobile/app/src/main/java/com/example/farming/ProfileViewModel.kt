package com.example.farming

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class ProfileViewModel : ViewModel() {

    private val repo = UsersRepository()

    var loading by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set
    var saved by mutableStateOf<User?>(null)
        private set

    fun save(description: String, avatarUrl: String) {
        viewModelScope.launch {
            loading = true
            message = null
            repo.updateProfile(description, avatarUrl)
                .onSuccess {
                    saved = it
                    message = "Saved"
                }
                .onFailure { message = it.message }
            loading = false
        }
    }
}