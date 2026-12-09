package com.example.farming

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.json.JSONObject
import retrofit2.HttpException

class FarmViewModel : ViewModel() {

    private val api = ApiClient.create("farming", FarmApi::class.java)
    private val usersApi = ApiClient.create("users", UsersApi::class.java)

    private var loadedUser: Int? = null

    var crops by mutableStateOf<Map<String, CropInfo>>(emptyMap())
        private set
    var plots by mutableStateOf<List<Plot>>(emptyList())
        private set
    var inventory by mutableStateOf<Map<String, Int>>(emptyMap())
        private set
    var coins by mutableStateOf(0)
        private set
    var events by mutableStateOf<List<FarmEvent>>(emptyList())
        private set
    var rawTrades by mutableStateOf("")
        private set
    var lastAction by mutableStateOf("")
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var visitedUserId by mutableStateOf<Int?>(null)
        private set
    var visitedName by mutableStateOf("")
        private set
    var visitedPlots by mutableStateOf<List<Plot>>(emptyList())
        private set

    private fun friendly(e: Exception, action: String): String {
        if (e is HttpException) {
            val body = try {
                e.response()?.errorBody()?.string()
            } catch (x: Exception) {
                null
            }
            val serverMsg = try {
                JSONObject(body ?: "").optString("error", "")
            } catch (x: Exception) {
                ""
            }
            if (serverMsg.isNotEmpty()) return serverMsg
            return when (e.code()) {
                409 -> "Cannot " + action + " right now (not ready or already done)"
                401 -> "Please log in again"
                403 -> "Not allowed to " + action
                404 -> "Not found"
                else -> "Server error " + e.code()
            }
        }
        return e.message ?: "Could not " + action
    }

    fun reset() {
        crops = emptyMap()
        plots = emptyList()
        inventory = emptyMap()
        coins = 0
        events = emptyList()
        rawTrades = ""
        lastAction = ""
        error = null
        visitedUserId = null
        visitedName = ""
        visitedPlots = emptyList()
        loadedUser = null
    }

    fun start(userId: Int) {
        if (loadedUser != userId) {
            reset()
            loadedUser = userId
        }
        loadAll()
    }

    fun loadAll() {
        viewModelScope.launch {
            error = null
            try {
                crops = api.crops()
                val farm = api.myFarm()
                plots = farm.plots.filter { !it.harvested }
                inventory = farm.inventory
                coins = farm.coins
                if (farm.coinsEarned > 0) {
                    lastAction = "Earned " + farm.coinsEarned + " coins from your posts"
                }
                events = api.events()
                rawTrades = api.trades().string()
            } catch (e: Exception) {
                error = friendly(e, "load farm data")
            }
        }
    }

    fun plant(crop: String) {
        viewModelScope.launch {
            error = null
            try {
                api.plant(PlantIn(crop)).string()
                lastAction = "Planted " + crop
                loadAll()
            } catch (e: Exception) {
                error = friendly(e, "plant")
                loadAll()
            }
        }
    }

    fun harvest(plotId: Int) {
        viewModelScope.launch {
            error = null
            try {
                api.harvest(plotId).string()
                lastAction = "Harvested plot #" + plotId
                loadAll()
            } catch (e: Exception) {
                error = friendly(e, "harvest")
                loadAll()
            }
        }
    }

    fun visit(userId: Int) {
        viewModelScope.launch {
            error = null
            try {
                if (visitedUserId != userId) {
                    visitedPlots = emptyList()
                    visitedName = ""
                }
                visitedUserId = userId
                if (visitedName.isEmpty()) {
                    try {
                        visitedName = usersApi.getUser(userId).username
                    } catch (e: Exception) {
                        visitedName = "user #" + userId
                    }
                }
                visitedPlots = api.visitFarm(userId).filter { !it.harvested }
            } catch (e: Exception) {
                error = friendly(e, "visit farm")
            }
        }
    }

    fun closeVisit() {
        visitedUserId = null
        visitedName = ""
        visitedPlots = emptyList()
    }

    fun steal(plotId: Int) {
        viewModelScope.launch {
            error = null
            try {
                api.steal(plotId).string()
                lastAction = "Stole from plot #" + plotId
                visitedUserId?.let { visit(it) }
                loadAll()
            } catch (e: Exception) {
                error = friendly(e, "steal")
                visitedUserId?.let { visit(it) }
            }
        }
    }
}