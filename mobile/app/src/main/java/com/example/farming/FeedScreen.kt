package com.example.farming

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.unit.dp

@Composable
fun FeedScreen(
    vm: FeedViewModel,
    social: SocialViewModel,
    currentUserId: Int,
    readOnly: Boolean = false,
    favorites: FavoritesViewModel? = null,
    shares: SharesViewModel? = null
) {
    var text by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("General") }
    var tags by remember { mutableStateOf("") }
    var commentText by remember { mutableStateOf("") }
    var searchText by remember { mutableStateOf("") }
    var savePostId by remember { mutableStateOf<Int?>(null) }
    var sharePostId by remember { mutableStateOf<Int?>(null) }
    var shareQuery by remember { mutableStateOf("") }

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

        Row {
            Button(onClick = { vm.selectSort("recent") }) { Text("Recent") }
            Button(onClick = { vm.selectSort("popular") }) { Text("Popular") }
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
            Button(
                enabled = text.isNotBlank(),
                onClick = {
                    val tagList = tags.split(",")
                        .map { it.trim().removePrefix("#") }
                        .filter { it.isNotEmpty() }
                        .take(5)
                    vm.createPost(text.trim(), category, tagList)
                    text = ""
                    tags = ""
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
                if (post.tags.isNotEmpty()) {
                    Text(post.tags.joinToString(" ") { "#" + it })
                }
                Text("Likes " + post.likes + "  Comments " + post.comments + "  Views " + post.views)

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