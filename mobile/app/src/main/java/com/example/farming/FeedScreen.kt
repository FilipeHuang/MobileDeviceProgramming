package com.example.farming

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import java.io.File

@Composable
fun FeedScreen(
    vm: FeedViewModel,
    social: SocialViewModel,
    currentUserId: Int,
    readOnly: Boolean = false,
    favorites: FavoritesViewModel? = null,
    shares: SharesViewModel? = null
) {
    val context = LocalContext.current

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
    LaunchedEffect(Unit) { vm.load() }

    Column(modifier = Modifier.padding(top = 16.dp)) {
        Text("Feed")

        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Button(onClick = { vm.selectCategory(null) }) { Text("All") }
            vm.categories.forEach {
                Button(onClick = { vm.selectCategory(it) }) { Text(it) }
            }
        }
        Text("Filter: " + (vm.selectedCategory ?: "All"))

        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Button(onClick = { vm.selectSort("recent") }) { Text("Recent") }
            Button(onClick = { vm.selectSort("popular") }) { Text("Popular") }
            if (!readOnly) {
                Button(onClick = { vm.selectForYou() }) { Text("For you") }
            }
        }
        Text("Sort: " + vm.sort)
        OutlinedTextField(
            value = searchText,
            onValueChange = { searchText = it },
            label = { Text("Search posts") }
        )
        Row {
            Button(onClick = { vm.applySearch(searchText) }) { Text("Search") }
            Button(onClick = {
                searchText = ""
                vm.applySearch("")
            }) { Text("Clear") }
        }

        if (!readOnly) {
            Text("New post")
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 1000) text = it },
                label = { Text("Text (1-1000)") }
            )
            Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                vm.categories.forEach {
                    Button(onClick = { category = it }) { Text(it) }
                }
            }
            Text("Category: " + category)
            OutlinedTextField(
                value = tags,
                onValueChange = { tags = it },
                label = { Text("Tags, comma separated (max 5)") }
            )

            Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                Button(onClick = {
                    val dir = File(context.cacheDir, "images").apply { mkdirs() }
                    val file = File(dir, "photo_" + System.currentTimeMillis() + ".jpg")
                    val uri = FileProvider.getUriForFile(
                        context,
                        context.packageName + ".fileprovider",
                        file
                    )
                    cameraUri = uri
                    cameraLauncher.launch(uri)
                }) { Text("Take photo") }
                Button(onClick = { galleryLauncher.launch("image/*") }) {
                    Text("Choose from gallery")
                }
                if (vm.pendingPhoto != null) {
                    Button(onClick = { vm.clearPhoto() }) { Text("Remove photo") }
                }
            }
            if (vm.uploading) Text("Uploading photo...")
            val pending = ImageUrls.full(vm.pendingPhoto)
            if (pending != null) {
                Text("Photo attached")
                AsyncImage(
                    model = pending,
                    contentDescription = "Attached photo",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentScale = ContentScale.Crop
                )
            }

            Row {
                Button(onClick = {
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
                }) { Text("Attach my location") }
                if (lat != null) {
                    Button(onClick = {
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
                enabled = text.isNotBlank() && !vm.uploading,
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
                }
            ) { Text("Post") }
        }

        if (vm.loading) Text("Loading...")
        vm.error?.let { Text("Error: " + it) }
        social.error?.let { Text("Error: " + it) }
        shares?.let {
            if (it.message.isNotEmpty()) Text(it.message)
            it.error?.let { e -> Text("Error: " + e) }
        }

        vm.posts.forEach { post ->
            Column(modifier = Modifier.padding(top = 12.dp)) {
                Text(post.authorUsername + " in " + post.category)
                Text(post.text)
                val photo = ImageUrls.full(post.photoUrl)
                if (photo != null) {
                    AsyncImage(
                        model = photo,
                        contentDescription = "Post photo",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .padding(top = 4.dp),
                        contentScale = ContentScale.Crop
                    )
                }
                if (post.tags.isNotEmpty()) {
                    Text(post.tags.joinToString(" ") { "#" + it })
                }
                val pLat = post.lat
                val pLon = post.lon
                if (pLat != null && pLon != null) {
                    Text("Location: " + String.format("%.5f, %.5f", pLat, pLon))
                    Button(onClick = {
                        try {
                            val uri = Uri.parse("https://www.google.com/maps?q=" + pLat + "," + pLon)
                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                        } catch (e: Exception) {
                            locStatus = "No app available to open the map"
                        }
                    }) { Text("Open map") }
                }
                Text("Likes " + post.likes + "  Comments " + post.comments + "  Views " + post.views)
                Text(
                    "Rating: " + (if (post.ratingCount > 0)
                        post.ratingAvg.toString() + " / 5 (" + post.ratingCount + ")"
                    else "none yet")
                )
                if (!readOnly) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        Text("Rate:", modifier = Modifier.padding(end = 8.dp))
                        (1..5).forEach { s ->
                            Button(onClick = { social.rate(post.id, s) { vm.load() } }) {
                                Text(s.toString() + "★")
                            }
                        }
                    }
                }

                Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    if (!readOnly) {
                        Button(onClick = { social.like(post.id) { vm.load() } }) { Text("Like") }
                        Button(onClick = { social.unlike(post.id) { vm.load() } }) { Text("Unlike") }
                    }
                    Button(onClick = {
                        if (social.openPostId == post.id) social.closeComments()
                        else social.openComments(post.id)
                    }) { Text("Comments") }
                    if (!readOnly && favorites != null) {
                        Button(onClick = {
                            savePostId = if (savePostId == post.id) null else post.id
                        }) { Text("Save to list") }
                    }
                    if (!readOnly && shares != null) {
                        Button(onClick = {
                            if (sharePostId == post.id) {
                                sharePostId = null
                                shares.clearUsers()
                            } else {
                                sharePostId = post.id
                                shareQuery = ""
                                shares.clearUsers()
                            }
                        }) { Text("Share") }
                    }
                    if (!readOnly && post.authorId == currentUserId) {
                        Button(onClick = { vm.deletePost(post.id) }) { Text("Delete") }
                    }
                }

                if (favorites != null && savePostId == post.id) {
                    if (favorites.lists.isEmpty()) {
                        Text("Create a list first in Favourite lists")
                    } else {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            favorites.lists.forEach { l ->
                                Button(onClick = {
                                    favorites.addPost(l.id, post.id)
                                    savePostId = null
                                }) { Text(l.name) }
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
                            Button(onClick = {
                                shares.share(post.id, u.id, u.username)
                                sharePostId = null
                            }) { Text("Send to " + u.username) }
                        }
                    }
                }

                if (social.openPostId == post.id) {
                    Column(modifier = Modifier.padding(start = 12.dp)) {
                        social.comments.forEach { c ->
                            Text(c.username + ": " + c.text)
                            if (!readOnly && c.userId == currentUserId) {
                                Button(onClick = {
                                    social.deleteComment(c.id) { vm.load() }
                                }) { Text("Delete comment") }
                            }
                        }
                        if (!readOnly) {
                            OutlinedTextField(
                                value = commentText,
                                onValueChange = { if (it.length <= 500) commentText = it },
                                label = { Text("Write a comment") }
                            )
                            Button(
                                enabled = commentText.isNotBlank(),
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