package com.example.farming

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import com.google.gson.Gson
import org.json.JSONObject

object SessionStore {

    private var prefs: SharedPreferences? = null
    private val gson = Gson()

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences("session", Context.MODE_PRIVATE)
        }
    }

    fun save(token: String, user: User) {
        prefs?.edit()
            ?.putString("token", token)
            ?.putString("user", gson.toJson(user))
            ?.apply()
    }

    fun clear() {
        prefs?.edit()?.clear()?.apply()
    }

    fun load(): Pair<String, User>? {
        val p = prefs ?: return null
        val token = p.getString("token", null) ?: return null
        val userJson = p.getString("user", null) ?: return null
        if (isExpired(token)) {
            clear()
            return null
        }
        return try {
            Pair(token, gson.fromJson(userJson, User::class.java))
        } catch (e: Exception) {
            clear()
            null
        }
    }

    private fun isExpired(token: String): Boolean {
        return try {
            val payload = token.split(".")[1]
            val json = String(
                Base64.decode(payload, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
            )
            val exp = JSONObject(json).getLong("exp")
            System.currentTimeMillis() / 1000 >= exp - 60
        } catch (e: Exception) {
            true
        }
    }
}