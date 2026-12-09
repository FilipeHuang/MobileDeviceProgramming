package com.example.farming

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

@Composable
private fun CountTile(value: String, label: String, modifier: Modifier) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge)
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun PublicProfileScreen(
    vm: PublicProfileViewModel,
    userId: Int,
    myId: Int?,
    onBack: () -> Unit,
    onMessage: (Int) -> Unit,
    onVisitFarm: (Int) -> Unit
) {
    LaunchedEffect(userId) { vm.load(userId) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) {
                Text("←", style = MaterialTheme.typography.titleLarge)
            }
            Text("Profile", style = MaterialTheme.typography.titleLarge)
        }

        if (vm.loading && vm.user == null) Text("Loading...")
        vm.error?.let { Text("⚠ " + it, color = MaterialTheme.colorScheme.error) }

        val u = vm.user
        if (u != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val avatar = u.avatarUrl ?: ""
                    if (avatar.isNotBlank()) {
                        AsyncImage(
                            model = avatar,
                            contentDescription = "Avatar",
                            modifier = Modifier
                                .size(96.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) {
                            Box(
                                modifier = Modifier.size(96.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(u.username.take(1).uppercase(), fontSize = 42.sp)
                            }
                        }
                    }
                    Text(
                        u.username,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                    val d = u.description ?: ""
                    Text(
                        if (d.isBlank()) "No description yet" else d,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    if (myId != null && myId != u.id) {
                        Row(modifier = Modifier.padding(top = 12.dp)) {
                            if (vm.social.isFollowing) {
                                OutlinedButton(
                                    onClick = { vm.unfollow(u.id) },
                                    modifier = Modifier.padding(end = 6.dp)
                                ) { Text("✓ Following") }
                            } else {
                                Button(
                                    onClick = { vm.follow(u.id) },
                                    modifier = Modifier.padding(end = 6.dp)
                                ) { Text("＋ Follow") }
                            }
                            OutlinedButton(
                                onClick = { onMessage(u.id) },
                                modifier = Modifier.padding(end = 6.dp)
                            ) { Text("💬") }
                            OutlinedButton(onClick = { onVisitFarm(u.id) }) { Text("🌾 Farm") }
                        }
                    } else if (myId == null) {
                        Text(
                            "Log in to follow, message or visit this farm",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CountTile(
                    (vm.stats?.posts ?: vm.posts.size).toString(), "Posts",
                    Modifier.weight(1f)
                )
                CountTile(vm.social.followers.toString(), "Followers", Modifier.weight(1f))
                CountTile(vm.social.following.toString(), "Following", Modifier.weight(1f))
            }

            vm.stats?.let { s ->
                Text(
                    "👁 " + s.views + "   ❤ " + s.likes + "   💬 " + s.comments +
                            "   ⭐ " + (if (s.ratingCount > 0)
                        s.ratingAvg.toString() + " (" + s.ratingCount + ")"
                    else "-"),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }

            Text(
                "Published posts",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 14.dp)
            )
            if (vm.posts.isEmpty()) {
                Text("No posts yet", style = MaterialTheme.typography.bodySmall)
            }
            vm.posts.forEach { p ->
                Card(modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            p.category + " · " + p.createdAt.take(10),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(p.text, modifier = Modifier.padding(top = 4.dp))
                        val photo = ImageUrls.full(p.photoUrl)
                        if (photo != null) {
                            AsyncImage(
                                model = photo,
                                contentDescription = "Post photo",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .padding(top = 6.dp),
                                contentScale = ContentScale.Crop
                            )
                        }
                        if (p.tags.isNotEmpty()) {
                            Text(
                                p.tags.joinToString(" ") { "#" + it },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(
                            "❤ " + p.likes + "   💬 " + p.comments + "   👁 " + p.views +
                                    "   ⭐ " + (if (p.ratingCount > 0)
                                p.ratingAvg.toString() + " (" + p.ratingCount + ")"
                            else "-"),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
            Box(modifier = Modifier.height(24.dp))
        }
    }
}