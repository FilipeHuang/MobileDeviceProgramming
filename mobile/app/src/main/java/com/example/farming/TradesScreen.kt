package com.example.farming

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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

private val TRADE_CROPS = listOf("wheat", "potato", "tomato", "corn")

private fun tradeIcon(crop: String): String = when (crop) {
    "wheat" -> "🌾"
    "potato" -> "🥔"
    "tomato" -> "🍅"
    "corn" -> "🌽"
    else -> "🌱"
}

@Composable
private fun TradeCropPicker(label: String, selected: String, onSelect: (String) -> Unit) {
    Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
    Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
        TRADE_CROPS.forEach { c ->
            if (c == selected) {
                Button(
                    onClick = { onSelect(c) },
                    modifier = Modifier.padding(end = 6.dp)
                ) { Text(tradeIcon(c) + " " + c) }
            } else {
                OutlinedButton(
                    onClick = { onSelect(c) },
                    modifier = Modifier.padding(end = 6.dp)
                ) { Text(tradeIcon(c) + " " + c) }
            }
        }
    }
}

@Composable
private fun QtyStepper(qty: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = { onChange((qty - 1).coerceAtLeast(1)) }) { Text("−") }
        Text(
            qty.toString(),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 14.dp)
        )
        OutlinedButton(onClick = { onChange((qty + 1).coerceAtMost(1000)) }) { Text("＋") }
        OutlinedButton(
            onClick = { onChange((qty + 10).coerceAtMost(1000)) },
            modifier = Modifier.padding(start = 6.dp)
        ) { Text("+10") }
    }
}

@Composable
fun TradesScreen(vm: TradesViewModel, userId: Int) {
    var createOpen by remember { mutableStateOf(false) }
    var offerCrop by remember { mutableStateOf("wheat") }
    var offerQty by remember { mutableStateOf(1) }
    var wantCrop by remember { mutableStateOf("potato") }
    var wantQty by remember { mutableStateOf(1) }

    LaunchedEffect(userId) {
        vm.reset()
        vm.load()
    }

    Column(modifier = Modifier.padding(top = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("🤝 Market", style = MaterialTheme.typography.headlineSmall)
            Row {
                TextButton(onClick = { createOpen = !createOpen }) {
                    Text(if (createOpen) "✕ Close" else "＋ Create")
                }
                TextButton(onClick = { vm.load() }) { Text("↻") }
            }
        }

        if (createOpen) {
            Card(modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    TradeCropPicker("I offer", offerCrop) { offerCrop = it }
                    QtyStepper(offerQty) { offerQty = it }
                    TradeCropPicker("I want", wantCrop) { wantCrop = it }
                    QtyStepper(wantQty) { wantQty = it }

                    Text(
                        tradeIcon(offerCrop) + " ×" + offerQty + "   ⇄   " +
                                tradeIcon(wantCrop) + " ×" + wantQty,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                    if (offerCrop == wantCrop) {
                        Text(
                            "Offer and wanted crops must differ",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Button(
                        enabled = offerCrop != wantCrop,
                        modifier = Modifier.padding(top = 8.dp),
                        onClick = {
                            vm.create(offerCrop, offerQty, wantCrop, wantQty)
                            createOpen = false
                        }
                    ) { Text("Publish trade") }
                }
            }
        }

        if (vm.lastAction.isNotEmpty()) {
            Text(vm.lastAction, style = MaterialTheme.typography.labelLarge)
        }
        vm.error?.let { Text("⚠ " + it, color = MaterialTheme.colorScheme.error) }

        if (vm.trades.isEmpty()) {
            Text(
                "No open trades",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        vm.trades.forEach { t ->
            val mine = t.sellerId == userId
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                colors = if (mine) CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ) else CardDefaults.cardColors()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            tradeIcon(t.offerCrop) + " ×" + t.offerQty + "  ⇄  " +
                                    tradeIcon(t.wantCrop) + " ×" + t.wantQty,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            (if (mine) "Your offer" else "by " + t.sellerUsername) +
                                    "  ·  #" + t.id,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (mine) {
                        OutlinedButton(onClick = { vm.cancel(t.id) }) { Text("Cancel") }
                    } else {
                        Button(onClick = { vm.accept(t.id) }) { Text("Accept") }
                    }
                }
            }
        }
    }
}