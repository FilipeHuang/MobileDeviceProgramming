package com.example.farming

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SearchScreen(vm: SearchViewModel) {
    var query by remember { mutableStateOf("") }

    Column(modifier = Modifier.padding(top = 16.dp)) {
        Text("Search users")
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Username") }
        )
        Button(onClick = { vm.search(query) }) { Text("Search") }
        if (vm.loading) Text("Loading...")
        vm.error?.let { Text("Error: " + it) }
        vm.results.forEach {
            Text(it.username + " - " + it.description)
        }
    }
}