package com.example.farming

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp

@Composable
fun MessagingScreen(vm: MessagingViewModel, userId: Int) {
    var other by remember { mutableStateOf("") }
    var newChatOpen by remember { mutableStateOf(false) }

    LaunchedEffect(userId) {
        vm.reset()
        other = ""
        vm.load()
    }

    Column(modifier = Modifier.padding(top = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "💬 Messages" + (if (vm.unread > 0) " (" + vm.unread + ")" else ""),
                style = MaterialTheme.typography.headlineSmall
            )
            Row {
                TextButton(onClick = { newChatOpen = !newChatOpen }) { Text("＋ New chat") }
                TextButton(onClick = { vm.load() }) { Text("↻") }
            }
        }

        if (newChatOpen) {
            Card(modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = other,
                        onValueChange = { other = it },
                        label = { Text("Username") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val t = other.trim()
                            if (t.isNotEmpty()) {
                                val asId = t.toIntOrNull()
                                if (asId != null) vm.openThread(asId) else vm.openByUsername(t)
                                other = ""
                                newChatOpen = false
                            }
                        },
                        modifier = Modifier.padding(start = 8.dp)
                    ) { Text("Open") }
                }
            }
        }

        if (vm.conversations.isEmpty()) {
            Text(
                "No conversations yet",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        vm.conversations.forEach { c ->
            val name = vm.nameOf(c.userId)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clickable { vm.openThread(c.userId) }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            name.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 12.dp)
                    ) {
                        Text(name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            c.lastMessage?.text ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1
                        )
                    }
                    if (c.unread > 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.error
                        ) {
                            Text(
                                c.unread.toString(),
                                color = MaterialTheme.colorScheme.onError,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        vm.error?.let {
            Text("⚠ " + it, color = MaterialTheme.colorScheme.error)
        }
    }
}