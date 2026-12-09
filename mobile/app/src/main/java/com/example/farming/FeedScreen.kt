package com.example.farming

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import java.io.File

@Composable
private fun ChoiceButton(label: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) {
        Button(onClick = onClick, modifier = Modifier.padding(end = 6.dp)) { Text(label) }
    } else {
        OutlinedButton(onClick = onClick, modifier = Modifier.padding(end = 6.dp)) {
            Text(label)
        }
    }
}

@Composable
fun FeedScreen(
    vm: FeedViewModel,
    social: SocialViewModel,
    currentUserId: Int,
    readOnly: Boolean = false,
    favorites: FavoritesViewModel? = null,
    shares: SharesViewModel? = null,
    onOpenProfile: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val online = Connectivity.online

    var menuOpen by remember { mutableStateOf(false) }
    var composeOpen by remember { mutableStateOf(false) }

    var text by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("General") }
    var tags by remember { mutableStateOf("") }
    var commentText by remember { mutableStateOf("") }
    var searchText by remember { mutableStateOf("") }
    var savePostId by remember { mutableStateOf<Int?>(null) }
    var sharePostId by remember { mutableStateOf<Int?>(null) }
    var shareQuery by remember { mutableStateOf("") }
    var lat by remember { mutableStateOf<Double?>(null) }
    var lon by remember { mutableStateOf<Double?>(null) }
    var locStatus by remember { mutableStateOf("") }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }

    val getLocation = {
        locStatus = "Getting location..."
        fetchLocation(
            context,
            { la, lo ->
                lat = la
                lon = lo
                locStatus = "Location attached"
            },
            { msg -> locStatus = msg }
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) getLocation()
        else locStatus = "Location permission denied"
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        val uri = cameraUri
        if (ok && uri != null) vm.attachPhoto(context, uri)
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) vm.attachPhoto(context, uri)
    }

    LaunchedEffect(currentUserId, readOnly) {
        if (readOnly) vm.clearUser() else vm.setUser(currentUserId)
    }
    LaunchedEffect(online) { vm.load() }

    Column(modifier = Modifier.padding(top = 12.dp)) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Feed", style = MaterialTheme.typography.headlineSmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!readOnly) {
                    TextButton(onClick = { composeOpen = !composeOpen }) {
                        Text(if (composeOpen) "✕ Close" else "✏ New post")
                    }
                }
                IconButton(onClick = { menuOpen = !menuOpen }) {
                    Text("☰", style = MaterialTheme.typography.titleLarge)
                }
            }
        }

        Text(
            "Filter: " + (vm.selectedCategory ?: "All") + "   Sort: " + vm.sort,
            style = MaterialTheme.typography.bodySmall
        )
        if (vm.fromCache) {
            Text(
                "📦 Saved copy from " + vm.cachedAt + " (offline)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.tertiary
            )
        }

        if (menuOpen) {
            Card(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Category", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        ChoiceButton("All", vm.selectedCategory == null) {
                            vm.selectCategory(null)
                        }
                        vm.categories.forEach {
                            ChoiceButton(it, vm.selectedCategory == it) {
                                vm.selectCategory(it)
                            }
                        }
                    }

                    Text(
                        "Sort by",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        ChoiceButton("Recent", vm.sort == "recent") { vm.selectSort("recent") }
                        ChoiceButton("Popular", vm.sort == "popular") { vm.selectSort("popular") }
                        ChoiceButton("Top rated", vm.sort == "toprated") {
                            vm.selectSort("toprated")
                        }
                        ChoiceButton("Most viewed", vm.sort == "views") {
                            vm.selectSort("views")
                        }
                        if (!readOnly) {
                            ChoiceButton("For you", vm.sort == "foryou") { vm.selectForYou() }
                        }
                    }

                    OutlinedTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        label = { Text("Search posts") },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    )
                    Row(modifier = Modifier.padding(top = 4.dp)) {
                        Button(
                            onClick = { vm.applySearch(searchText) },
                            modifier = Modifier.padding(end = 6.dp)
                        ) { Text("Search") }
                        OutlinedButton(onClick = {
                            searchText = ""
                            vm.applySearch("")
                        }) { Text("Clear") }
                    }
                }
            }
        }

        if (!readOnly && composeOpen) {
            Card(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("New post", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = text,
                        onValueChange = { if (it.length <= 1000) text = it },
                        label = { Text("Text (1-1000)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Category",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        vm.categories.forEach {
                            ChoiceButton(it, category == it) { category = it }
                        }
                    }
                    OutlinedTextField(
                        value = tags,
                        onValueChange = { tags = it },
                        label = { Text("Tags, comma separated (max 5)") },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    )

                    Row(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .horizontalScroll(rememberScrollState())
                    ) {
                        OutlinedButton(
                            onClick = {
                                val dir = File(context.cacheDir, "images").apply { mkdirs() }
                                val file = File(
                                    dir, "photo_" + System.currentTimeMillis() + ".jpg"
                                )
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    context.packageName + ".fileprovider",
                                    file
                                )
                                cameraUri = uri
                                cameraLauncher.launch(uri)
                            },
                            modifier = Modifier.padding(end = 6.dp)
                        ) { Text("📷 Take photo") }
                        OutlinedButton(
                            onClick = { galleryLauncher.launch("image/*") },
                            modifier = Modifier.padding(end = 6.dp)
                        ) { Text("🖼 Gallery") }
                        if (vm.pendingPhoto != null) {
                            OutlinedButton(onClick = { vm.clearPhoto() }) {
                                Text("Remove photo")
                            }
                        }
                    }
                    if (vm.uploading) Text("Uploading photo...")
                    val pending = ImageUrls.full(vm.pendingPhoto)
                    if (pending != null) {
                        AsyncImage(
                            model = pending,
                            contentDescription = "Attached photo",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .padding(top = 6.dp),
                            contentScale = ContentScale.Crop
                        )
                    }

                    Row(modifier = Modifier.padding(top = 4.dp)) {
                        OutlinedButton(
                            onClick = {
                                val fine = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.ACCESS_FINE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                val coarse = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (fine || coarse) {
                                    getLocation()
                                } else {
                                    permLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.padding(end = 6.dp)
                        ) { Text("📍 My location") }
                        if (lat != null) {
                            OutlinedButton(onClick = {
                                lat = null
                                lon = null
                                locStatus = ""
                            }) { Text("Remove location") }
                        }
                    }
                    val curLat = lat
                    val curLon = lon
                    if (curLat != null && curLon != null) {
                        Text("Location: " + String.format("%.5f, %.5f", curLat, curLon))
                    }
                    if (locStatus.isNotEmpty()) Text(locStatus)

                    Button(
                        enabled = text.isNotBlank() && !vm.uploading && online,
                        modifier = Modifier.padding(top = 8.dp),
                        onClick = {
                            val tagList = tags.split(",")
                                .map { it.trim().removePrefix("#") }
                                .filter { it.isNotEmpty() }
                                .take(5)
                            vm.createPost(text.trim(), category, tagList, lat, lon)
                            text = ""
                            tags = ""
                            lat = null
                            lon = null
                            locStatus = ""
                            composeOpen = false
                        }
                    ) { Text(if (online) "Post" else "Offline - cannot post") }
                }
            }
        }

        if (vm.loading) Text("Loading...")
        vm.error?.let { Text("Error: " + it) }
        social.error?.let { Text("Error: " + it) }
        shares?.let {
            if (it.message.isNotEmpty()) Text(it.message)
            it.error?.let { e -> Text("Error: " + e) }
        }

        vm.posts.forEach { post ->
            Card(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        "👤 " + post.authorUsername + " in " + post.category,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { onOpenProfile(post.authorId) }
                    )
                    Text(post.text, modifier = Modifier.padding(top = 4.dp))
                    val photo = ImageUrls.full(post.photoUrl)
                    if (photo != null) {
                        AsyncImage(
                            model = photo,
                            contentDescription = "Post photo",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .padding(top = 6.dp),
                            contentScale = ContentScale.Crop
                        )
                    }
                    if (post.tags.isNotEmpty()) {
                        Text(
                            post.tags.joinToString(" ") { "#" + it },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    val pLat = post.lat
                    val pLon = post.lon
                    if (pLat != null && pLon != null) {
                        TextButton(onClick = {
                            try {
                                val uri = Uri.parse(
                                    "https://www.google.com/maps?q=" + pLat + "," + pLon
                                )
                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                            } catch (e: Exception) {
                                locStatus = "No app available to open the map"
                            }
                        }) {
                            Text(
                                "📍 " + String.format("%.4f, %.4f", pLat, pLon) +
                                        " - open map"
                            )
                        }
                    }
                    Text(
                        "❤ " + post.likes + "   💬 " + post.comments + "   👁 " + post.views +
                                "   ⭐ " + (if (post.ratingCount > 0)
                            post.ratingAvg.toString() + " (" + post.ratingCount + ")"
                        else "-"),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    if (!readOnly) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Rate:", modifier = Modifier.padding(end = 8.dp))
                            (1..5).forEach { s ->
                                OutlinedButton(
                                    enabled = online,
                                    onClick = { social.rate(post.id, s) { vm.load() } },
                                    modifier = Modifier.padding(end = 4.dp)
                                ) { Text(s.toString() + "★") }
                            }
                        }
                    }

                    Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        if (!readOnly) {
                            Button(
                                enabled = online,
                                onClick = { social.like(post.id) { vm.load() } },
                                modifier = Modifier.padding(end = 6.dp)
                            ) { Text("Like") }
                            OutlinedButton(
                                enabled = online,
                                onClick = { social.unlike(post.id) { vm.load() } },
                                modifier = Modifier.padding(end = 6.dp)
                            ) { Text("Unlike") }
                        }
                        OutlinedButton(
                            enabled = online,
                            onClick = {
                                if (social.openPostId == post.id) social.closeComments()
                                else social.openComments(post.id)
                            },
                            modifier = Modifier.padding(end = 6.dp)
                        ) { Text("Comments") }
                        if (!readOnly && favorites != null) {
                            OutlinedButton(
                                enabled = online,
                                onClick = {
                                    savePostId = if (savePostId == post.id) null else post.id
                                },
                                modifier = Modifier.padding(end = 6.dp)
                            ) { Text("Save") }
                        }
                        if (!readOnly && shares != null) {
                            OutlinedButton(
                                enabled = online,
                                onClick = {
                                    if (sharePostId == post.id) {
                                        sharePostId = null
                                        shares.clearUsers()
                                    } else {
                                        sharePostId = post.id
                                        shareQuery = ""
                                        shares.clearUsers()
                                    }
                                },
                                modifier = Modifier.padding(end = 6.dp)
                            ) { Text("Share") }
                        }
                        if (!readOnly && post.authorId == currentUserId) {
                            OutlinedButton(
                                enabled = online,
                                onClick = { vm.deletePost(post.id) }
                            ) { Text("Delete") }
                        }
                    }

                    if (favorites != null && savePostId == post.id) {
                        if (favorites.lists.isEmpty()) {
                            Text("Create a list first in Favourite lists")
                        } else {
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                favorites.lists.forEach { l ->
                                    OutlinedButton(
                                        onClick = {
                                            favorites.addPost(l.id, post.id)
                                            savePostId = null
                                        },
                                        modifier = Modifier.padding(end = 6.dp)
                                    ) { Text(l.name) }
                                }
                            }
                        }
                    }

                    if (shares != null && sharePostId == post.id) {
                        Column(modifier = Modifier.padding(start = 12.dp)) {
                            OutlinedTextField(
                                value = shareQuery,
                                onValueChange = { shareQuery = it },
                                label = { Text("Search user to share with") }
                            )
                            Button(onClick = {
                                shares.searchUsers(shareQuery, currentUserId)
                            }) { Text("Find user") }
                            shares.userResults.forEach { u ->
                                OutlinedButton(onClick = {
                                    shares.share(post.id, u.id, u.username)
                                    sharePostId = null
                                }) { Text("Send to " + u.username) }
                            }
                        }
                    }

                    if (social.openPostId == post.id) {
                        Column(modifier = Modifier.padding(start = 12.dp, top = 8.dp)) {
                            social.comments.forEach { c ->
                                Text(c.username + ": " + c.text)
                                if (!readOnly && c.userId == currentUserId) {
                                    TextButton(
                                        enabled = online,
                                        onClick = {
                                            social.deleteComment(c.id) { vm.load() }
                                        }
                                    ) { Text("Delete comment") }
                                }
                            }
                            if (!readOnly) {
                                OutlinedTextField(
                                    value = commentText,
                                    onValueChange = { if (it.length <= 500) commentText = it },
                                    label = { Text("Write a comment") }
                                )
                                Button(
                                    enabled = commentText.isNotBlank() && online,
                                    onClick = {
                                        social.addComment(commentText.trim()) { vm.load() }
                                        commentText = ""
                                    }
                                ) { Text("Send comment") }
                            }
                        }
                    }
                }
            }
        }
    }
}