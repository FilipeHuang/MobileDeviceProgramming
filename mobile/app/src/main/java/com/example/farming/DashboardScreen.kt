package com.example.farming

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun DashboardScreen(vm: DashboardViewModel, userId: Int) {
    LaunchedEffect(userId) {
        vm.reset()
        vm.load(userId)
    }

    val green = Color(0xFF4CAF50)
    val blue = Color(0xFF2196F3)
    val orange = Color(0xFFFF9800)

    Column(modifier = Modifier.padding(top = 16.dp)) {
        Text("My dashboard")
        Button(onClick = { vm.load(userId) }) { Text("Refresh statistics") }

        if (vm.loading) Text("Loading...")
        vm.error?.let { Text("Error: " + it) }

        Text("Posts: " + vm.stats.posts)
        Text("Total views: " + vm.stats.views)
        Text("Total likes: " + vm.stats.likes)
        Text("Total comments: " + vm.stats.comments)
        Text(
            "Average rating: " + (if (vm.stats.ratingCount > 0)
                vm.stats.ratingAvg.toString() + " / 5 (" + vm.stats.ratingCount + " ratings)"
            else "no ratings yet")
        )

        Text(
            "Likes (green) and comments (blue) per post, oldest to newest",
            modifier = Modifier.padding(top = 12.dp)
        )
        val shown = vm.posts.take(8).reversed()
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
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
                        "#" + p.id + "\n" + p.likes + "/" + p.comments,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                }
            }
            Text("Labels: post id, then likes/comments")
        }

        Text(
            "Ratings histogram (number of 1 to 5 star ratings)",
            modifier = Modifier.padding(top = 12.dp)
        )
        vm.ratingsError?.let { Text(it) }
        if (vm.ratingsError == null && vm.ratings.count == 0) Text("No ratings yet")
        val counts = (1..5).map { vm.ratings.histogram[it.toString()] ?: 0 }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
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
                    textAlign = TextAlign.Center
                )
            }
        }

        Text("My published posts", modifier = Modifier.padding(top = 12.dp))
        if (vm.posts.isEmpty()) Text("No posts yet")
        vm.posts.forEach { p ->
            Column(modifier = Modifier.padding(top = 6.dp)) {
                Text("#" + p.id + " " + p.category + " (" + p.createdAt.take(10) + ")")
                Text(p.text.take(60))
                Text(
                    "Views " + p.views + "  Likes " + p.likes + "  Comments " + p.comments +
                            "  Rating " + (if (p.ratingCount > 0)
                        p.ratingAvg.toString() + " (" + p.ratingCount + ")"
                    else "none")
                )
            }
        }
    }
}