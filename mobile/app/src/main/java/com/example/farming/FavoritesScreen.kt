package com.example.farming

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
fun FavoritesScreen(vm: FavoritesViewModel, userId: Int) {
    var newName by remember { mutableStateOf("") }
    var createOpen by remember { mutableStateOf(false) }

    LaunchedEffect(userId) {
        vm.reset()
        vm.load()
    }

    Column(modifier = Modifier.padding(top = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("⭐ Favourite lists", style = MaterialTheme.typography.headlineSmall)
            Row {
                TextButton(onClick = { createOpen = !createOpen }) {
                    Text(if (createOpen) "✕ Close" else "＋ New list")
                }
                TextButton(onClick = { vm.load() }) { Text("↻") }
            }
        }

        if (createOpen) {
            Card(modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { if (it.length <= 40) newName = it },
                        label = { Text("List name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        enabled = newName.isNotBlank(),
                        onClick = {
                            vm.create(newName.trim())
                            newName = ""
                            createOpen = false
                        },
                        modifier = Modifier.padding(start = 8.dp)
                    ) { Text("Create") }
                }
            }
        }

        if (vm.lists.isEmpty()) {
            Text(
                "No lists yet - create one, then save posts from the Feed",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        vm.lists.forEach { l ->
            Card(modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📁", style = MaterialTheme.typography.headlineSmall)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 10.dp)
                        ) {
                            Text(l.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                l.postIds.size.toString() + " posts",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (vm.openListId == l.id) {
                            OutlinedButton(
                                onClick = { vm.close() },
                                modifier = Modifier.padding(end = 6.dp)
                            ) { Text("Close") }
                        } else {
                            Button(
                                onClick = { vm.open(l.id) },
                                modifier = Modifier.padding(end = 6.dp)
                            ) { Text("Open") }
                        }
                        TextButton(onClick = { vm.delete(l.id) }) { Text("🗑") }
                    }
                    if (vm.openListId == l.id) {
                        if (vm.openPosts.isEmpty()) {
                            Text(
                                "This list is empty",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        vm.openPosts.forEach { p ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        p.authorUsername + " in " + p.category,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(p.text)
                                    TextButton(onClick = { vm.removePost(l.id, p.id) }) {
                                        Text("Remove from list")
                                    }
                                }
                            }
                        }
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