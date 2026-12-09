package com.example.farming

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SharesScreen(vm: SharesViewModel, userId: Int) {
    LaunchedEffect(userId) {
        vm.reset()
        vm.loadReceived()
    }

    Column(modifier = Modifier.padding(top = 16.dp)) {
        Text("Shared with me")
        Button(onClick = { vm.loadReceived() }) { Text("Refresh shared") }

        if (vm.received.isEmpty()) Text("Nothing shared with you yet")
        vm.received.forEach { s ->
            Column(modifier = Modifier.padding(top = 8.dp)) {
                Text("From " + s.fromUsername + " (" + s.createdAt.take(10) + ")")
                val p = vm.receivedPosts[s.postId]
                if (p != null) {
                    Text(p.authorUsername + " in " + p.category)
                    Text(p.text)
                } else {
                    Text("Post " + s.postId + " is no longer available")
                }
            }
        }

        if (vm.message.isNotEmpty()) Text(vm.message)
        vm.error?.let { Text("Error: " + it) }
    }
}