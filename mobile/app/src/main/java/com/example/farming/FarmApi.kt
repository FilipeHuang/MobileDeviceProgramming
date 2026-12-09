package com.example.farming

import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

data class PlantIn(val crop: String)

data class TradeIn(
    val offerCrop: String,
    val offerQty: Int,
    val wantCrop: String,
    val wantQty: Int
)

data class CropInfo(val seconds: Int = 0, val yield: Int = 0, val cost: Int = 0)

data class Plot(
    val id: Int = 0,
    val userId: Int = 0,
    val username: String = "",
    val crop: String = "",
    val plantedAt: String = "",
    val readyAt: String = "",
    val secondsLeft: Int = 0,
    val ready: Boolean = false,
    val harvested: Boolean = false,
    val stolen: Int = 0
)

data class FarmData(
    val plots: List<Plot> = emptyList(),
    val inventory: Map<String, Int> = emptyMap(),
    val coins: Int = 0,
    val coinsEarned: Int = 0
)

data class FarmEvent(
    val id: Int = 0,
    val type: String = "",
    val userId: Int = 0,
    val username: String = "",
    val crop: String? = null,
    val quantity: Int? = null,
    val targetUserId: Int? = null,
    val targetUsername: String? = null,
    val createdAt: String = ""
)

interface FarmApi {

    @GET("crops")
    suspend fun crops(): Map<String, CropInfo>

    @GET("farm")
    suspend fun myFarm(): FarmData

    @GET("users/{id}/farm")
    suspend fun visitFarm(@Path("id") id: Int): List<Plot>

    @GET("inventory")
    suspend fun inventory(): Map<String, Int>

    @GET("events")
    suspend fun events(
        @Query("userId") userId: Int? = null,
        @Query("limit") limit: Int = 20
    ): List<FarmEvent>

    @GET("trades")
    suspend fun trades(
        @Query("status") status: String = "open",
        @Query("limit") limit: Int = 30
    ): ResponseBody

    @POST("plots")
    suspend fun plant(@Body body: PlantIn): ResponseBody

    @POST("plots/{id}/harvest")
    suspend fun harvest(@Path("id") id: Int): ResponseBody

    @POST("plots/{id}/steal")
    suspend fun steal(@Path("id") id: Int): ResponseBody

    @POST("trades")
    suspend fun createTrade(@Body body: TradeIn): ResponseBody

    @POST("trades/{id}/accept")
    suspend fun acceptTrade(@Path("id") id: Int): ResponseBody

    @POST("trades/{id}/cancel")
    suspend fun cancelTrade(@Path("id") id: Int): ResponseBody
}