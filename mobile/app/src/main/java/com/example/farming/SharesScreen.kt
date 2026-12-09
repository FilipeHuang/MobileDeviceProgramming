package com.example.farming

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SharesScreen(vm: SharesViewModel, userId: Int) {
    LaunchedEffect(userId) {
        vm.reset()
        vm.loadReceived()
    }

    Column(modifier = Modifier.padding(top = 16.dp, bottom = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("📨 Shared with me", style = MaterialTheme.typography.headlineSmall)
            TextButton(onClick = { vm.loadReceived() }) { Text("↻") }
        }

        if (vm.received.isEmpty()) {
            Text(
                "Nothing shared with you yet",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        vm.received.forEach { s ->
            Card(modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        "From " + s.fromUsername + " · " + s.createdAt.take(10),
                        style = MaterialTheme.typography.labelLarge
                    )
                    val p = vm.receivedPosts[s.postId]
                    if (p != null) {
                        Text(
                            p.authorUsername + " in " + p.category,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        Text(p.text)
                    } else {
                        Text(
                            "Post " + s.postId + " is no longer available",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        if (vm.message.isNotEmpty()) {
            Text(vm.message, style = MaterialTheme.typography.labelLarge)
        }
        vm.error?.let { Text("⚠ " + it, color = MaterialTheme.colorScheme.error) }
    }
}