package com.example.farming

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import retrofit2.HttpException

class FarmViewModel : ViewModel() {

    private val api = ApiClient.create("farming", FarmApi::class.java)

    var crops by mutableStateOf<Map<String, CropInfo>>(emptyMap())
        private set
    var plots by mutableStateOf<List<Plot>>(emptyList())
        private set
    var inventory by mutableStateOf<Map<String, Int>>(emptyMap())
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
    var visitedPlots by mutableStateOf<List<Plot>>(emptyList())
        private set

    private fun friendly(e: Exception, action: String): String {
        if (e is HttpException) {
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
        events = emptyList()
        rawTrades = ""
        lastAction = ""
        error = null
        visitedUserId = null
        visitedPlots = emptyList()
    }

    fun loadAll() {
        viewModelScope.launch {
            error = null
            try {
                crops = api.crops()
                val farm = api.myFarm()
                plots = farm.plots.filter { !it.harvested }
                inventory = farm.inventory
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
                visitedUserId = userId
                visitedPlots = api.visitFarm(userId).filter { !it.harvested }
            } catch (e: Exception) {
                error = friendly(e, "visit farm")
            }
        }
    }

    fun closeVisit() {
        visitedUserId = null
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