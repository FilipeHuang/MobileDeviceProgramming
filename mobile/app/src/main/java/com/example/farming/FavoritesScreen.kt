package com.example.farming

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
fun FavoritesScreen(vm: FavoritesViewModel, userId: Int) {
    var newName by remember { mutableStateOf("") }

    LaunchedEffect(userId) {
        vm.reset()
        vm.load()
    }

    Column(modifier = Modifier.padding(top = 16.dp)) {
        Text("Favourite lists")

        OutlinedTextField(
            value = newName,
            onValueChange = { if (it.length <= 40) newName = it },
            label = { Text("New list name (1-40)") }
        )
        Row {
            Button(
                enabled = newName.isNotBlank(),
                onClick = {
                    vm.create(newName.trim())
                    newName = ""
                }
            ) { Text("Create list") }
            Button(onClick = { vm.load() }) { Text("Refresh") }
        }

        if (vm.lists.isEmpty()) Text("No lists yet")
        vm.lists.forEach { l ->
            Column(modifier = Modifier.padding(top = 8.dp)) {
                Text(l.name + " (" + l.postIds.size + " posts)")
                Row {
                    if (vm.openListId == l.id) {
                        Button(onClick = { vm.close() }) { Text("Close") }
                    } else {
                        Button(onClick = { vm.open(l.id) }) { Text("Open") }
                    }
                    Button(onClick = { vm.delete(l.id) }) { Text("Delete list") }
                }
                if (vm.openListId == l.id) {
                    Column(modifier = Modifier.padding(start = 12.dp)) {
                        if (vm.openPosts.isEmpty()) Text("This list is empty")
                        vm.openPosts.forEach { p ->
                            Text(p.authorUsername + " in " + p.category)
                            Text(p.text)
                            Button(onClick = { vm.removePost(l.id, p.id) }) {
                                Text("Remove from list")
                            }
                        }
                    }
                }
            }
        }

        if (vm.message.isNotEmpty()) Text(vm.message)
        vm.error?.let { Text("Error: " + it) }
    }
}