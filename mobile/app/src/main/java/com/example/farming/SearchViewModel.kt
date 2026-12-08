package com.example.farming

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class SearchViewModel : ViewModel() {

    private val repo = UsersRepository()

    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var results by mutableStateOf<List<User>>(emptyList())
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
}