package com.cuetocare.app.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import com.cuetocare.app.AppViewModel
import com.cuetocare.app.UiState
import com.cuetocare.app.data.Blueprint

@Composable
fun CategoryPickerScreen(vm: AppViewModel) {
    Page(title = "Practice by category", onBack = vm::back) {
        ModeCard("All categories", "${vm.countIn(null)} questions") { vm.startPractice(null) }
        Blueprint.categories.forEach { cat ->
            ModeCard(cat, "${vm.countIn(cat)} questions") { vm.startPractice(cat) }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimedSetupScreen(state: UiState, vm: AppViewModel) {
    val total = state.bank.items.size
    val options = listOf(10, 25, 50, 75, 100).filter { it <= total }.ifEmpty { listOf(total) }
    var count by remember { mutableIntStateOf(options.first()) }
    Page(title = "Timed quiz", onBack = vm::back) {
        Text("How many questions?", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { n -> FilterChip(selected = count == n, onClick = { count = n }, label = { Text("$n") }) }
        }
        Spacer(Modifier.height(8.dp))
        Text("Time limit: ${formatTime(count * 72)} (72 seconds per question)", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(16.dp))
        Button(onClick = { vm.startTimed(count) }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Text("Start")
        }
    }
}
