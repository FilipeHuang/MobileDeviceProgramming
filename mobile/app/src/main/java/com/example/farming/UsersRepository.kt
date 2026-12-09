package com.example.farming

import org.json.JSONObject
import retrofit2.HttpException

class UsersRepository {

    private val api: UsersApi = ApiClient.create("users", UsersApi::class.java)

    suspend fun register(username: String, password: String): Result<User> =
        call { api.register(Credentials(username, password)) }

    suspend fun login(username: String, password: String): Result<User> =
        call {
            val res = api.login(Credentials(username, password))
            TokenStore.token = res.token
            SessionStore.save(res.token, res.user)
            res.user
        }

    fun logout() {
        TokenStore.token = null
        SessionStore.clear()
    }

    suspend fun search(text: String): Result<List<User>> =
        call { api.searchUsers(text) }

    suspend fun updateProfile(description: String?, avatarUrl: String?): Result<User> =
        call { api.updateMe(ProfileUpdate(description, avatarUrl)) }

    private suspend fun <T> call(block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: HttpException) {
            val body = e.response()?.errorBody()?.string()
            val msg = try {
                JSONObject(body ?: "").optString("detail", "")
            } catch (x: Exception) {
                ""
            }
            Result.failure(Exception(if (msg.isNotEmpty()) msg else "Error " + e.code()))
        } catch (e: Exception) {
            Result.failure(Exception("Network error: " + (e.message ?: "")))
        }
    }
}