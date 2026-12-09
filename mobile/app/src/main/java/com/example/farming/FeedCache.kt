package com.example.farming

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FeedCache {

    data class Saved(val posts: List<Post>, val savedAt: String)

    private var prefs: SharedPreferences? = null
    private val gson = Gson()

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext
                .getSharedPreferences("feed_cache", Context.MODE_PRIVATE)
        }
    }

    fun save(posts: List<Post>) {
        if (posts.isEmpty()) return
        val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        prefs?.edit()
            ?.putString("posts", gson.toJson(posts))
            ?.putString("savedAt", time)
            ?.apply()
    }

    fun load(): Saved? {
        val p = prefs ?: return null
        val json = p.getString("posts", null) ?: return null
        return try {
            val list = gson.fromJson(json, Array<Post>::class.java).toList()
            Saved(list, p.getString("savedAt", "") ?: "")
        } catch (e: Exception) {
            null
        }
    }
}