package com.cuetocare.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cuetocare.app.AppViewModel
import com.cuetocare.app.UiState
import com.cuetocare.app.data.Blueprint
import com.cuetocare.app.data.Mode
import java.text.DateFormat
import java.util.Date

@Composable
fun StatsScreen(state: UiState, vm: AppViewModel) {
    val p = state.progress
    var confirmReset by remember { mutableStateOf(false) }
    Page(title = "My progress", onBack = vm::back) {
        Text("Accuracy by category", style = MaterialTheme.typography.titleMedium)
        Text("Based on every attempt. Weakest categories are where to focus.", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        val rows = Blueprint.categories.map { cat ->
            val ids = state.bank.items.filter { it.category == cat }.map { it.id }
            val att = ids.sumOf { p.attempts[it] ?: 0 }
            val cor = ids.sumOf { p.correct[it] ?: 0 }
            val seen = ids.count { it in p.attempts }
            Triple(cat, Triple(att, cor, seen), ids.size)
        }.sortedBy { (_, s, _) -> if (s.first == 0) 2.0 else s.second.toDouble() / s.first }
        rows.forEach { (cat, s, size) ->
            val (att, cor, seen) = s
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Text(cat, style = MaterialTheme.typography.bodyMedium)
                LinearProgressIndicator(
                    progress = { if (att == 0) 0f else cor.toFloat() / att },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                )
                Text("${pct(cor, att)} correct · $seen of $size questions seen", style = MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Recent sessions", style = MaterialTheme.typography.titleMedium)
        if (p.history.isEmpty()) Text("No sessions yet.", style = MaterialTheme.typography.bodySmall)
        val fmt = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
        p.history.reversed().take(20).forEach { r ->
            val label = runCatching { Mode.valueOf(r.mode).label }.getOrDefault(r.mode)
            Text("${fmt.format(Date(r.timestamp))} · $label · ${r.correct}/${r.total} (${pct(r.correct, r.total)})", style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(24.dp))
        OutlinedButton(onClick = { confirmReset = true }, modifier = Modifier.fillMaxWidth()) { Text("Reset all progress") }
        Spacer(Modifier.height(24.dp))
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset progress?") },
            text = { Text("This deletes your answers, bookmarks and history on this phone. It cannot be undone.") },
            confirmButton = { TextButton(onClick = { confirmReset = false; vm.resetProgress() }) { Text("Reset") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }
}
