package com.example.farming

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

class FeedViewModel : ViewModel() {

    private val api = ApiClient.create("content", ContentApi::class.java)
    private val socialApi = ApiClient.create("social", SocialApi::class.java)

    private var interestsUserId: Int? = null
    private var followedIds: List<Int> = emptyList()
    private var myCategories: List<String> = emptyList()
    private val viewed = mutableSetOf<Int>()

    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var posts by mutableStateOf<List<Post>>(emptyList())
        private set
    var fromCache by mutableStateOf(false)
        private set
    var cachedAt by mutableStateOf("")
        private set
    var categories by mutableStateOf<List<String>>(emptyList())
        private set
    var selectedCategory by mutableStateOf<String?>(null)
        private set
    var sort by mutableStateOf("recent")
        private set
    var search by mutableStateOf("")
        private set
    var pendingPhoto by mutableStateOf<String?>(null)
        private set
    var uploading by mutableStateOf(false)
        private set

    private fun registerViews(list: List<Post>) {
        val me = interestsUserId
        val fresh = list.filter { it.id !in viewed && it.authorId != me }
        if (fresh.isEmpty()) return
        fresh.forEach { viewed.add(it.id) }
        viewModelScope.launch {
            fresh.forEach {
                try {
                    api.registerView(it.id).string()
                } catch (e: Exception) {
                }
            }
        }
    }

    fun load() {
        viewModelScope.launch {
            loading = true
            error = null
            try {
                if (categories.isEmpty()) categories = api.categories()
                val forYou = sort == "foryou" && interestsUserId != null
                posts = api.posts(
                    category = selectedCategory,
                    sort = if (sort == "foryou" && !forYou) "popular" else sort,
                    search = search,
                    followed = if (forYou) followedIds.joinToString(",") else null,
                    categories = if (forYou) myCategories.joinToString(",") else null,
                    userId = if (forYou) interestsUserId else null
                )
                fromCache = false
                if (selectedCategory == null && search.isEmpty()) FeedCache.save(posts)
                registerViews(posts)
            } catch (e: Exception) {
                val saved = FeedCache.load()
                if (posts.isEmpty() && saved != null) {
                    posts = saved.posts
                    fromCache = true
                    cachedAt = saved.savedAt
                } else {
                    error = e.message ?: "Could not load posts"
                }
            }
            loading = false
        }
    }

    fun setUser(userId: Int) {
        if (interestsUserId != userId) viewed.clear()
        interestsUserId = userId
    }

    fun clearUser() {
        interestsUserId = null
        followedIds = emptyList()
        myCategories = emptyList()
        viewed.clear()
        if (sort == "foryou") sort = "popular"
    }

    fun selectForYou() {
        val uid = interestsUserId ?: return
        sort = "foryou"
        viewModelScope.launch {
            followedIds = try {
                socialApi.following(uid)
            } catch (e: Exception) {
                emptyList()
            }
            myCategories = try {
                api.posts(authorId = uid, limit = 50).map { it.category }.distinct()
            } catch (e: Exception) {
                emptyList()
            }
            load()
        }
    }

    fun selectCategory(category: String?) {
        selectedCategory = category
        load()
    }

    fun selectSort(value: String) {
        sort = value
        load()
    }

    fun applySearch(value: String) {
        search = value.trim()
        load()
    }

    fun attachPhoto(context: Context, uri: Uri) {
        viewModelScope.launch {
            uploading = true
            error = null
            try {
                val app = context.applicationContext
                val bytes = withContext(Dispatchers.IO) { compressImage(app, uri) }
                    ?: throw Exception("Could not read the image")
                val body = bytes.toRequestBody("image/jpeg".toMediaTypeOrNull())
                val part = MultipartBody.Part.createFormData("file", "photo.jpg", body)
                pendingPhoto = api.upload(part).url
            } catch (e: Exception) {
                error = e.message ?: "Could not upload photo"
            }
            uploading = false
        }
    }

    fun clearPhoto() {
        pendingPhoto = null
    }

    fun createPost(
        text: String,
        category: String,
        tags: List<String>,
        lat: Double? = null,
        lon: Double? = null
    ) {
        viewModelScope.launch {
            error = null
            try {
                api.createPost(
                    PostCreate(
                        text = text,
                        category = category,
                        tags = tags,
                        photoUrl = pendingPhoto,
                        lat = lat,
                        lon = lon
                    )
                )
                pendingPhoto = null
                load()
            } catch (e: Exception) {
                error = e.message ?: "Could not create post"
            }
        }
    }

    fun deletePost(id: Int) {
        viewModelScope.launch {
            error = null
            try {
                api.deletePost(id)
                load()
            } catch (e: Exception) {
                error = e.message ?: "Could not delete post"
            }
        }
    }
}