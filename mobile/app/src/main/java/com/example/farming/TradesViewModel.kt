package com.example.farming

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class Trade(
    val id: Int = 0,
    val sellerId: Int = 0,
    val sellerUsername: String = "",
    val offerCrop: String = "",
    val offerQty: Int = 0,
    val wantCrop: String = "",
    val wantQty: Int = 0,
    val status: String = "",
    val buyerId: Int? = null,
    val createdAt: String = ""
)

class TradesViewModel : ViewModel() {

    private val api = ApiClient.create("farming", FarmApi::class.java)
    private val gson = Gson()

    var trades by mutableStateOf<List<Trade>>(emptyList())
        private set
    var lastAction by mutableStateOf("")
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private fun friendly(e: Exception, action: String): String {
        if (e is HttpException) {
            return when (e.code()) {
                400 -> "Cannot " + action + ": invalid request"
                401 -> "Please log in again"
                403 -> "Not allowed to " + action
                404 -> "Trade not found"
                409 -> "Cannot " + action + " (not enough items or trade closed)"
                422 -> "Invalid values for " + action
                else -> "Server error " + e.code()
            }
        }
        return e.message ?: "Could not " + action
    }

    fun reset() {
        trades = emptyList()
        lastAction = ""
        error = null
    }

    fun load() {
        viewModelScope.launch {
            error = null
            try {
                val raw = api.trades().string()
                trades = gson.fromJson(raw, Array<Trade>::class.java).toList()
            } catch (e: Exception) {
                error = friendly(e, "load trades")
            }
        }
    }

    fun create(offerCrop: String, offerQty: Int, wantCrop: String, wantQty: Int) {
        viewModelScope.launch {
            error = null
            try {
                api.createTrade(TradeIn(offerCrop, offerQty, wantCrop, wantQty)).string()
                lastAction = "Trade created"
                load()
            } catch (e: Exception) {
                error = friendly(e, "create trade")
            }
        }
    }

    fun accept(id: Int) {
        viewModelScope.launch {
            error = null
            try {
                api.acceptTrade(id).string()
                lastAction = "Trade #" + id + " accepted"
                load()
            } catch (e: Exception) {
                error = friendly(e, "accept trade")
                load()
            }
        }
    }

    fun cancel(id: Int) {
        viewModelScope.launch {
            error = null
            try {
                api.cancelTrade(id).string()
                lastAction = "Trade #" + id + " cancelled"
                load()
            } catch (e: Exception) {
                error = friendly(e, "cancel trade")
                load()
            }
        }
    }
}