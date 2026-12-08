package com.example.farming

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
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
fun MessagingScreen(vm: MessagingViewModel, userId: Int) {
    var otherId by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }

    LaunchedEffect(userId) {
        vm.reset()
        otherId = ""
        vm.load()
    }

    LaunchedEffect(vm.openUserId) {
        vm.openUserId?.let { otherId = it.toString() }
    }

    Column(modifier = Modifier.padding(top = 16.dp)) {
        Text("Messages (unread: " + vm.unread + ")")
        Button(onClick = { vm.load() }) { Text("Refresh") }

        if (vm.conversations.isEmpty()) Text("No conversations")
        vm.conversations.forEach { c ->
            Column(modifier = Modifier.padding(top = 4.dp)) {
                Text(
                    "User #" + c.userId +
                            (if (c.unread > 0) " (" + c.unread + " new)" else "") +
                            ": " + (c.lastMessage?.text ?: "")
                )
                Button(onClick = { vm.openThread(c.userId) }) { Text("Open chat") }
            }
        }

        OutlinedTextField(
            value = otherId,
            onValueChange = { otherId = it },
            label = { Text("Other user id (number)") }
        )
        Button(onClick = { otherId.toIntOrNull()?.let { vm.openThread(it) } }) {
            Text("Open thread")
        }

        vm.openUserId?.let { id ->
            Text("Chat with user #" + id)
            if (vm.thread.isEmpty()) Text("No messages yet")
            vm.thread.forEach { m ->
                val who = if (m.senderId == id) m.senderUsername.ifEmpty { "them" } else "me"
                Text(who + ": " + m.text)
            }
        }

        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text("Message") }
        )
        Button(onClick = {
            val id = vm.openUserId ?: otherId.toIntOrNull()
            if (id != null && text.isNotBlank()) {
                vm.send(id, text)
                text = ""
            }
        }) { Text("Send") }

        vm.error?.let { Text("Error: " + it) }
    }
}