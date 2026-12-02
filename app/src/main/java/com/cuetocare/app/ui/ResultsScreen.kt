package com.cuetocare.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cuetocare.app.AppViewModel
import com.cuetocare.app.Session

private val L = listOf("A", "B", "C", "D", "E", "F")

@Composable
fun ResultsScreen(session: Session, vm: AppViewModel) {
    val indices = if (session.mode.instantFeedback) session.revealed.sorted() else session.questions.indices.toList()
    val correct = indices.count { session.selected[it] == session.questions[it].answer }
    val total = indices.size
    val byCategory = indices.groupBy { session.questions[it].category }
    var onlyWrong by remember { mutableStateOf(false) }

    Page(title = "Results", onBack = vm::home) {
        Card(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text(session.title, style = MaterialTheme.typography.titleMedium)
                Text("$correct / $total correct (${pct(correct, total)})", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                session.finishedAt?.let {
                    Text("Time used: ${formatTime(((it - session.startedAt) / 1000).toInt())}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (byCategory.size > 1) {
            Text("By category", style = MaterialTheme.typography.titleSmall)
            byCategory.forEach { (cat, idx) ->
                val c = idx.count { session.selected[it] == session.questions[it].answer }
                Text("$cat: $c/${idx.size} (${pct(c, idx.size)})", style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(8.dp))
        }
        Button(onClick = { onlyWrong = !onlyWrong }, modifier = Modifier.fillMaxWidth()) {
            Text(if (onlyWrong) "Show all questions" else "Show only incorrect")
        }
        Spacer(Modifier.height(8.dp))
        indices.filter { !onlyWrong || session.selected[it] != session.questions[it].answer }.forEach { i ->
            val q = session.questions[i]
            val pick = session.selected[i]
            val right = pick == q.answer
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text("${i + 1}. ${q.question}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    (if (right) "✓ " else "✗ ") + "Your answer: " + (pick?.let { "${L[it]}. ${q.options[it]}" } ?: "not answered"),
                    color = if (right) Good else Bad, style = MaterialTheme.typography.bodySmall,
                )
                if (!right) Text("Correct: ${L[q.answer]}. ${q.options[q.answer]}", color = Good, style = MaterialTheme.typography.bodySmall)
                Text(q.rationale, style = MaterialTheme.typography.bodySmall)
            }
            HorizontalDivider()
        }
        Spacer(Modifier.height(16.dp))
        Button(onClick = vm::home, modifier = Modifier.fillMaxWidth()) { Text("Back to home") }
        Spacer(Modifier.height(24.dp))
    }
}
