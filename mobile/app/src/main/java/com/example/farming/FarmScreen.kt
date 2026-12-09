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
fun FarmScreen(vm: FarmViewModel, userId: Int) {
    LaunchedEffect(userId) {
        vm.reset()
        vm.loadAll()
    }

    Column(modifier = Modifier.padding(top = 16.dp)) {
        Text("Farm")
        Text("Coins: " + vm.coins + "  (earned from your post scores)")
        Button(onClick = { vm.loadAll() }) { Text("Refresh farm") }

        Text("Inventory")
        if (vm.inventory.isEmpty()) Text("Empty")
        vm.inventory.entries.forEach { Text(it.key + ": " + it.value) }

        Text("Plant a crop")
        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            vm.crops.entries.forEach { c ->
                Button(
                    enabled = vm.coins >= c.value.cost,
                    onClick = { vm.plant(c.key) }
                ) {
                    Text(
                        c.key + " (" + c.value.seconds + "s, " +
                                c.value.cost + " coins, yield " + c.value.yield + ")"
                    )
                }
            }
        }

        Text("My plots")
        if (vm.plots.isEmpty()) Text("No plots growing")
        vm.plots.forEach { p ->
            Column(modifier = Modifier.padding(top = 4.dp)) {
                if (p.ready) {
                    Text("#" + p.id + " " + p.crop + ": ready" +
                            (if (p.stolen > 0) " (stolen: " + p.stolen + ")" else ""))
                    Button(onClick = { vm.harvest(p.id) }) { Text("Harvest") }
                } else {
                    Text("#" + p.id + " " + p.crop + ": " + p.secondsLeft + "s left")
                }
            }
        }

        vm.visitedUserId?.let { vid ->
            Text("Visiting user #" + vid)
            Row {
                Button(onClick = { vm.visit(vid) }) { Text("Refresh") }
                Button(onClick = { vm.closeVisit() }) { Text("Close") }
            }
            if (vm.visitedPlots.isEmpty()) Text("No plots growing there")
            vm.visitedPlots.forEach { p ->
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    if (p.ready) {
                        Text("#" + p.id + " " + p.crop + ": ready" +
                                (if (p.stolen > 0) " (stolen: " + p.stolen + ")" else ""))
                        Button(onClick = { vm.steal(p.id) }) { Text("Steal") }
                    } else {
                        Text("#" + p.id + " " + p.crop + ": " + p.secondsLeft + "s left")
                    }
                }
            }
        }

        if (vm.lastAction.isNotEmpty()) Text(vm.lastAction)

        Text("Recent events")
        vm.events.forEach { e ->
            if (e.type == "earn") {
                Text(e.username + " earned +" + e.quantity + " coins from " + e.targetUsername)
            } else {
                Text(
                    e.username + " " + e.type +
                            (if (e.crop != null) " " + e.quantity + " " + e.crop else "") +
                            (if (e.targetUsername != null) " -> " + e.targetUsername else "")
                )
            }
        }

        vm.error?.let { Text("Error: " + it) }
    }
}