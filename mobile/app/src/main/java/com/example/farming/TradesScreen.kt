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
fun TradesScreen(vm: TradesViewModel, userId: Int) {
    var offerCrop by remember { mutableStateOf("wheat") }
    var offerQty by remember { mutableStateOf("1") }
    var wantCrop by remember { mutableStateOf("potato") }
    var wantQty by remember { mutableStateOf("1") }

    LaunchedEffect(userId) {
        vm.reset()
        vm.load()
    }

    Column(modifier = Modifier.padding(top = 16.dp)) {
        Text("Trades")
        Button(onClick = { vm.load() }) { Text("Refresh trades") }

        Text("Create trade")
        OutlinedTextField(
            value = offerCrop,
            onValueChange = { offerCrop = it },
            label = { Text("I offer (crop)") }
        )
        OutlinedTextField(
            value = offerQty,
            onValueChange = { offerQty = it },
            label = { Text("Offer quantity (1-1000)") }
        )
        OutlinedTextField(
            value = wantCrop,
            onValueChange = { wantCrop = it },
            label = { Text("I want (crop)") }
        )
        OutlinedTextField(
            value = wantQty,
            onValueChange = { wantQty = it },
            label = { Text("Want quantity (1-1000)") }
        )
        Button(onClick = {
            val o = offerQty.toIntOrNull()
            val w = wantQty.toIntOrNull()
            if (o != null && w != null) {
                vm.create(offerCrop.trim().lowercase(), o, wantCrop.trim().lowercase(), w)
            }
        }) { Text("Create trade") }

        Text("Open trades")
        if (vm.trades.isEmpty()) Text("No open trades")
        vm.trades.forEach { t ->
            Column(modifier = Modifier.padding(top = 8.dp)) {
                val mine = t.sellerId == userId
                Text(
                    "#" + t.id + " " + (if (mine) "You" else t.sellerUsername) +
                            " offer " + t.offerQty + " " + t.offerCrop +
                            " for " + t.wantQty + " " + t.wantCrop
                )
                if (mine) {
                    Button(onClick = { vm.cancel(t.id) }) { Text("Cancel") }
                } else {
                    Button(onClick = { vm.accept(t.id) }) { Text("Accept") }
                }
            }
        }

        if (vm.lastAction.isNotEmpty()) Text(vm.lastAction)
        vm.error?.let { Text("Error: " + it) }
    }
}