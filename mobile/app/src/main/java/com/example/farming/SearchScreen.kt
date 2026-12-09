package com.example.farming

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
fun SearchScreen(
    vm: SearchViewModel,
    myId: Int,
    onMessage: (Int) -> Unit,
    onVisit: (Int) -> Unit,
    onProfile: (Int) -> Unit,
    readOnly: Boolean = false
) {
    var query by remember { mutableStateOf("") }

    LaunchedEffect(myId, readOnly) {
        if (!readOnly) vm.loadFollowing(myId)
        if (vm.results.isEmpty()) vm.search("")
    }

    Column(modifier = Modifier.padding(top = 12.dp, bottom = 12.dp)) {
        Text("🔍 Find people", style = MaterialTheme.typography.titleLarge)
        Row(
            modifier = Modifier.padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Username") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { vm.search(query) },
                modifier = Modifier.padding(start = 8.dp)
            ) { Text("Search") }
        }
        if (vm.loading) Text("Loading...")
        vm.error?.let { Text("⚠ " + it, color = MaterialTheme.colorScheme.error) }

        vm.results.forEach { u ->
            Card(modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                u.username.take(1).uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                        Column(modifier = Modifier.padding(start = 12.dp)) {
                            Text(u.username, style = MaterialTheme.typography.titleSmall)
                            val d = u.description ?: ""
                            if (d.isNotBlank()) {
                                Text(d, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .horizontalScroll(rememberScrollState())
                    ) {
                        OutlinedButton(
                            onClick = { onProfile(u.id) },
                            modifier = Modifier.padding(end = 6.dp)
                        ) { Text("👤 Profile") }
                        if (!readOnly && u.id != myId) {
                            if (vm.following.contains(u.id)) {
                                OutlinedButton(
                                    onClick = { vm.unfollow(u.id, myId) },
                                    modifier = Modifier.padding(end = 6.dp)
                                ) { Text("✓ Following") }
                            } else {
                                Button(
                                    onClick = { vm.follow(u.id, myId) },
                                    modifier = Modifier.padding(end = 6.dp)
                                ) { Text("＋ Follow") }
                            }
                            OutlinedButton(
                                onClick = { onMessage(u.id) },
                                modifier = Modifier.padding(end = 6.dp)
                            ) { Text("💬 Message") }
                            OutlinedButton(onClick = { onVisit(u.id) }) { Text("🌾 Visit farm") }
                        }
                    }
                }
            }
        }
    }
}