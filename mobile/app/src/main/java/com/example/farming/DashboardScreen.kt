package com.example.farming

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.dp

@Composable
fun DashboardScreen(vm: DashboardViewModel, userId: Int) {
    LaunchedEffect(userId) {
        vm.reset()
        vm.load(userId)
    }

    val green = Color(0xFF4CAF50)
    val blue = Color(0xFF2196F3)

    Column(modifier = Modifier.padding(top = 16.dp)) {
        Text("My dashboard")
        Button(onClick = { vm.load(userId) }) { Text("Refresh statistics") }

        if (vm.loading) Text("Loading...")
        vm.error?.let { Text("Error: " + it) }

        Text("Posts: " + vm.stats.posts)
        Text("Total views: " + vm.stats.views)
        Text("Total likes: " + vm.stats.likes)
        Text("Total comments: " + vm.stats.comments)

        Text("Likes (green) and comments (blue) per post, oldest to newest")
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .padding(top = 8.dp)
        ) {
            val shown = vm.posts.take(8).reversed()
            if (shown.isEmpty()) return@Canvas
            val maxV = maxOf(1, shown.maxOf { maxOf(it.likes, it.comments) })
            val group = size.width / shown.size
            val barW = group * 0.3f
            shown.forEachIndexed { i, p ->
                val x0 = i * group + group * 0.15f
                val lh = size.height * p.likes / maxV
                drawRect(green, Offset(x0, size.height - lh), Size(barW, lh))
                val ch = size.height * p.comments / maxV
                drawRect(
                    blue,
                    Offset(x0 + barW + group * 0.05f, size.height - ch),
                    Size(barW, ch)
                )
            }
        }

        Text("My published posts")
        if (vm.posts.isEmpty()) Text("No posts yet")
        vm.posts.forEach { p ->
            Column(modifier = Modifier.padding(top = 6.dp)) {
                Text("#" + p.id + " " + p.category + " (" + p.createdAt.take(10) + ")")
                Text(p.text.take(60))
                Text("Views " + p.views + "  Likes " + p.likes + "  Comments " + p.comments)
            }
        }
    }
}