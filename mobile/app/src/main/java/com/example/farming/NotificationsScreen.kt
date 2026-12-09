package com.example.farming

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp

private fun notifIcon(type: String): String = when (type) {
    "comment" -> "💬"
    "like" -> "❤"
    "follow" -> "👤"
    "share" -> "📨"
    "trade" -> "🤝"
    "steal" -> "🥷"
    "message" -> "✉"
    "new_post" -> "📝"
    else -> "🔔"
}

@Composable
fun NotificationsScreen(vm: NotificationsViewModel) {
    var open by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.load() }

    Column(modifier = Modifier.padding(top = 16.dp, bottom = 16.dp)) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { open = !open }
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("🔔 Activity log", style = MaterialTheme.typography.titleMedium)
                if (vm.unread > 0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Text(
                            vm.unread.toString(),
                            color = MaterialTheme.colorScheme.onError,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(if (open) "▲" else "▼")
                }
            }
        }

        if (open) {
            Row(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .horizontalScroll(rememberScrollState())
            ) {
                OutlinedButton(
                    onClick = { vm.load() },
                    modifier = Modifier.padding(end = 6.dp)
                ) { Text("↻ Refresh") }
                OutlinedButton(
                    onClick = { vm.toggleUnreadOnly() },
                    modifier = Modifier.padding(end = 6.dp)
                ) { Text(if (vm.unreadOnly) "Show all" else "Unread only") }
                OutlinedButton(onClick = { vm.markAllRead() }) { Text("✓ Mark all read") }
            }

            vm.error?.let {
                Text("⚠ " + it, color = MaterialTheme.colorScheme.error)
            }
            if (vm.items.isEmpty()) {
                Text(
                    "No notifications",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            vm.items.forEach { n ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    colors = if (n.read) CardDefaults.cardColors()
                    else CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(notifIcon(n.type), style = MaterialTheme.typography.titleLarge)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 10.dp)
                        ) {
                            Text(n.text, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                n.createdAt.take(16).replace("T", " "),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (!n.read) {
                            TextButton(onClick = { vm.markRead(n.id) }) { Text("✓") }
                        }
                    }
                }
            }
        }
    }
}