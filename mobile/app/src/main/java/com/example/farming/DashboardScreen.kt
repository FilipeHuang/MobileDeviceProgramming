package com.example.farming

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun StatTile(icon: String, value: String, label: String, modifier: Modifier) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(icon, fontSize = 24.sp)
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun DashboardScreen(vm: DashboardViewModel, userId: Int) {
    var postsOpen by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(userId) {
        vm.reset()
        vm.load(userId)
    }

    val green = Color(0xFF4CAF50)
    val blue = Color(0xFF2196F3)
    val orange = Color(0xFFFF9800)

    Column(modifier = Modifier.padding(top = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "📊 My dashboard",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { vm.load(userId) }) { Text("↻") }
        }

        if (vm.loading) Text("Loading...")
        vm.error?.let { Text("⚠ " + it, color = MaterialTheme.colorScheme.error) }

        Row(modifier = Modifier.fillMaxWidth()) {
            StatTile("📝", vm.stats.posts.toString(), "Posts",
                Modifier.weight(1f).padding(4.dp))
            StatTile("👁", vm.stats.views.toString(), "Views",
                Modifier.weight(1f).padding(4.dp))
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            StatTile("❤", vm.stats.likes.toString(), "Likes",
                Modifier.weight(1f).padding(4.dp))
            StatTile("💬", vm.stats.comments.toString(), "Comments",
                Modifier.weight(1f).padding(4.dp))
        }
        Card(modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp)) {
            Text(
                "⭐ Average rating: " + (if (vm.stats.ratingCount > 0)
                    vm.stats.ratingAvg.toString() + " / 5 (" + vm.stats.ratingCount + " ratings)"
                else "no ratings yet"),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(14.dp)
            )
        }

        val shown = vm.posts.take(8).reversed()
        Card(modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp)) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("Likes vs comments per post", style = MaterialTheme.typography.titleSmall)
                Row {
                    Text("■ likes  ", color = green, style = MaterialTheme.typography.bodySmall)
                    Text("■ comments", color = blue, style = MaterialTheme.typography.bodySmall)
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .padding(top = 8.dp)
                ) {
                    if (shown.isEmpty()) return@Canvas
                    val maxV = maxOf(1, shown.maxOf { maxOf(it.likes, it.comments) })
                    val group = size.width / shown.size
                    val barW = group * 0.3f
                    shown.forEachIndexed { i, p ->
                        val x0 = i * group + group * 0.2f
                        val lh = size.height * p.likes / maxV
                        drawRect(green, Offset(x0, size.height - lh), Size(barW, lh))
                        val ch = size.height * p.comments / maxV
                        drawRect(
                            blue,
                            Offset(x0 + barW + group * 0.1f, size.height - ch),
                            Size(barW, ch)
                        )
                    }
                }
                if (shown.isNotEmpty()) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        shown.forEach { p ->
                            Text(
                                "#" + p.id,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                } else {
                    Text("No posts yet", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        val counts = (1..5).map { vm.ratings.histogram[it.toString()] ?: 0 }
        Card(modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp)) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("Ratings received", style = MaterialTheme.typography.titleSmall)
                vm.ratingsError?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                if (vm.ratingsError == null && vm.ratings.count == 0) {
                    Text("No ratings yet", style = MaterialTheme.typography.bodySmall)
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .padding(top = 8.dp)
                ) {
                    val maxR = maxOf(1, counts.max())
                    val group = size.width / 5f
                    val barW = group * 0.6f
                    counts.forEachIndexed { i, n ->
                        val h = size.height * n / maxR
                        drawRect(
                            orange,
                            Offset(i * group + group * 0.2f, size.height - h),
                            Size(barW, h)
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    counts.forEachIndexed { i, n ->
                        Text(
                            (i + 1).toString() + "★\n" + n,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { postsOpen = !postsOpen },
            modifier = Modifier.padding(top = 6.dp)
        ) { Text((if (postsOpen) "▲ " else "▼ ") + "My published posts (" + vm.posts.size + ")") }

        if (postsOpen) {
            if (vm.posts.isEmpty()) Text("No posts yet", style = MaterialTheme.typography.bodySmall)
            vm.posts.forEach { p ->
                Card(modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "#" + p.id + " · " + p.category + " · " + p.createdAt.take(10),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(p.text.take(60))
                        Text(
                            "👁 " + p.views + "   ❤ " + p.likes + "   💬 " + p.comments +
                                    "   ⭐ " + (if (p.ratingCount > 0)
                                p.ratingAvg.toString() + " (" + p.ratingCount + ")"
                            else "-"),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}