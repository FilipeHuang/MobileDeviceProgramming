package com.example.farming

data class Post(
    val id: Int,
    val authorId: Int,
    val authorUsername: String,
    val text: String,
    val category: String,
    val photoUrl: String? = null,
    val tags: List<String> = emptyList(),
    val views: Int = 0,
    val score: Int = 0,
    val likes: Int = 0,
    val comments: Int = 0,
    val ratingAvg: Double = 0.0,
    val ratingCount: Int = 0,
    val lat: Double? = null,
    val lon: Double? = null,
    val farmEventId: Int? = null,
    val tradeId: Int? = null,
    val createdAt: String = ""
)

data class PostCreate(
    val text: String,
    val category: String,
    val tags: List<String> = emptyList(),
    val photoUrl: String? = null,
    val lat: Double? = null,
    val lon: Double? = null
)