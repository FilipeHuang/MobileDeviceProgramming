package com.example.farming

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun NotificationsScreen(vm: NotificationsViewModel) {
    LaunchedEffect(Unit) { vm.load() }

    Column(modifier = Modifier.padding(top = 16.dp)) {
        Text("Notifications (unread: " + vm.unread + ")")

        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Button(onClick = { vm.load() }) { Text("Refresh") }
            Button(onClick = { vm.toggleUnreadOnly() }) {
                Text(if (vm.unreadOnly) "Show all" else "Unread only")
            }
            Button(onClick = { vm.markAllRead() }) { Text("Mark all read") }
        }

        vm.error?.let { Text("Error: " + it) }
        if (vm.items.isEmpty()) Text("No notifications")

        vm.items.forEach { n ->
            Column(modifier = Modifier.padding(top = 8.dp)) {
                Text((if (n.read) "" else "NEW ") + "[" + n.type + "] " + n.text)
                Text(n.createdAt)
                if (!n.read) {
                    Button(onClick = { vm.markRead(n.id) }) { Text("Mark read") }
                }
            }
        }
    }
}