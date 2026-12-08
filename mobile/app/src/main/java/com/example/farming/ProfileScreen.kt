package com.example.farming

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ProfileScreen(user: User, vm: ProfileViewModel) {
    val current = vm.saved ?: user
    var description by rememberSaveable { mutableStateOf(current.description ?: "") }
    var avatarUrl by rememberSaveable { mutableStateOf(current.avatarUrl ?: "") }

    Column(
        modifier = Modifier.padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Profile: " + current.username, style = MaterialTheme.typography.titleMedium)

        OutlinedTextField(
            value = description,
            onValueChange = { if (it.length <= 300) description = it },
            label = { Text("Description (max 300)") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = avatarUrl,
            onValueChange = { avatarUrl = it },
            label = { Text("Avatar URL") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        vm.message?.let { Text(it) }

        Button(
            onClick = { vm.save(description, avatarUrl) },
            enabled = !vm.loading
        ) { Text("Save profile") }
    }
}