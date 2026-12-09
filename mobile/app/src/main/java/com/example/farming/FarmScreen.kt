package com.example.farming

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private fun cropIcon(crop: String?): String = when (crop) {
    "wheat" -> "🌾"
    "potato" -> "🥔"
    "tomato" -> "🍅"
    "corn" -> "🌽"
    "coins" -> "🪙"
    else -> "🌱"
}

private fun eventIcon(type: String): String = when (type) {
    "plant" -> "🌱"
    "harvest" -> "🧺"
    "steal" -> "🥷"
    "trade" -> "🤝"
    "earn" -> "🪙"
    else -> "•"
}

@Composable
private fun PlotCard(
    plot: Plot?,
    crops: Map<String, CropInfo>,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier
) {
    val color = when {
        plot == null -> Color(0xFFEBDDCB)
        plot.ready -> Color(0xFFD7F2CF)
        else -> Color(0xFFEAF6E6)
    }
    Card(
        modifier = modifier.heightIn(min = 130.dp),
        colors = CardDefaults.cardColors(
            containerColor = color,
            contentColor = Color(0xFF1B1B1B)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (plot == null) {
                Text("🟫", fontSize = 34.sp)
                Text("Empty plot", style = MaterialTheme.typography.bodySmall)
            } else if (plot.ready) {
                Text(cropIcon(plot.crop), fontSize = 38.sp)
                Text("Ready!", style = MaterialTheme.typography.labelLarge)
                if (plot.stolen > 0) {
                    Text("🥷 -" + plot.stolen + " stolen", style = MaterialTheme.typography.bodySmall)
                }
                Button(onClick = onAction) { Text(actionLabel) }
            } else {
                val total = crops[plot.crop]?.seconds ?: 0
                val frac = if (total > 0)
                    ((total - plot.secondsLeft).toFloat() / total).coerceIn(0f, 1f)
                else 0f
                Text("🌱", fontSize = 34.sp)
                Text(
                    cropIcon(plot.crop) + " " + plot.crop,
                    style = MaterialTheme.typography.labelLarge
                )
                LinearProgressIndicator(
                    progress = frac,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                )
                Text(plot.secondsLeft.toString() + "s left", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun PlotGrid(
    slots: List<Plot?>,
    crops: Map<String, CropInfo>,
    actionLabel: String,
    onAction: (Plot) -> Unit
) {
    slots.chunked(2).forEach { pair ->
        Row(modifier = Modifier.fillMaxWidth()) {
            pair.forEach { p ->
                PlotCard(
                    plot = p,
                    crops = crops,
                    actionLabel = actionLabel,
                    onAction = { if (p != null) onAction(p) },
                    modifier = Modifier
                        .weight(1f)
                        .padding(4.dp)
                )
            }
            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun FarmScreen(vm: FarmViewModel, userId: Int) {
    LaunchedEffect(userId) {
        vm.start(userId)
        while (true) {
            delay(5000)
            vm.loadAll()
            vm.visitedUserId?.let { vm.visit(it) }
        }
    }

    Column(modifier = Modifier.padding(top = 12.dp)) {

        vm.visitedUserId?.let { vid ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFFFE0B2),
                    contentColor = Color(0xFF3E2723)
                )
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "🏡 " + (if (vm.visitedName.isEmpty()) "user #" + vid else vm.visitedName) + "'s farm",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Row {
                            TextButton(onClick = { vm.visit(vid) }) { Text("↻") }
                            TextButton(onClick = { vm.closeVisit() }) { Text("✕ Back to my farm") }
                        }
                    }
                    if (vm.visitedPlots.isEmpty()) {
                        Text("No plots growing there", style = MaterialTheme.typography.bodySmall)
                    } else {
                        PlotGrid(vm.visitedPlots, vm.crops, "Steal") { vm.steal(it.id) }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = if (vm.visitedUserId != null) 14.dp else 0.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("🌾 My Farm", style = MaterialTheme.typography.headlineSmall)
            TextButton(onClick = { vm.loadAll() }) { Text("↻ Refresh") }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFFFF3C4),
                contentColor = Color(0xFF3B2F00)
            )
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("🪙 " + vm.coins + " coins", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Earned from the score of your posts",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Text(
            "Inventory",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 14.dp)
        )
        if (vm.inventory.isEmpty()) {
            Text("Nothing harvested yet", style = MaterialTheme.typography.bodySmall)
        } else {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                vm.inventory.entries.forEach {
                    Card(modifier = Modifier.padding(end = 8.dp, top = 4.dp)) {
                        Text(
                            cropIcon(it.key) + " " + it.key + "  ×" + it.value,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        Text(
            "Plant a crop",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 14.dp)
        )
        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            vm.crops.entries.forEach { c ->
                Button(
                    enabled = vm.coins >= c.value.cost,
                    onClick = { vm.plant(c.key) },
                    modifier = Modifier.padding(end = 8.dp, top = 4.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(cropIcon(c.key), fontSize = 26.sp)
                        Text(c.key)
                        Text("🪙 " + c.value.cost, style = MaterialTheme.typography.bodySmall)
                        Text(
                            c.value.seconds.toString() + "s → " + c.value.yield,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        Text(
            "My plots (" + vm.plots.size + "/6)",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 14.dp)
        )
        val slots: List<Plot?> = vm.plots + List((6 - vm.plots.size).coerceAtLeast(0)) { null }
        PlotGrid(slots, vm.crops, "Harvest") { vm.harvest(it.id) }

        if (vm.lastAction.isNotEmpty()) {
            Text(
                vm.lastAction,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        vm.error?.let {
            Text("⚠ " + it, color = MaterialTheme.colorScheme.error)
        }

        Text(
            "Recent events",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 14.dp)
        )
        vm.events.forEach { e ->
            Card(modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)) {
                val line = if (e.type == "earn") {
                    e.username + " earned +" + e.quantity + " coins from " + e.targetUsername
                } else {
                    e.username + " " + e.type +
                            (if (e.crop != null) " " + e.quantity + " " + cropIcon(e.crop) + " " + e.crop else "") +
                            (if (e.targetUsername != null) " → " + e.targetUsername else "")
                }
                Text(
                    eventIcon(e.type) + "  " + line,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}