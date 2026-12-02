package com.cuetocare.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cuetocare.app.AppViewModel
import com.cuetocare.app.Session
import com.cuetocare.app.data.Progress
import kotlinx.coroutines.delay

private val LETTERS = listOf("A", "B", "C", "D", "E", "F")

@Composable
fun QuizScreen(session: Session, progress: Progress, vm: AppViewModel) {
    var confirmExit by remember { mutableStateOf(false) }
    var confirmFinish by remember { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    BackHandler { confirmExit = true }

    // Countdown for timed modes; submits automatically at zero.
    val limit = session.timeLimitSec
    if (limit != null) {
        LaunchedEffect(session.startedAt) {
            while (true) {
                now = System.currentTimeMillis()
                if ((now - session.startedAt) / 1000 >= limit) { vm.finish(); break }
                delay(1000)
            }
        }
    }
    val remaining = limit?.let { it - ((now - session.startedAt) / 1000).toInt() }

    val q = session.current
    val chosen = session.selected[session.index]
    val revealed = session.mode.instantFeedback && session.index in session.revealed
    val bookmarked = q.id in progress.bookmarks
    val isLast = session.index == session.questions.lastIndex

    Page(
        title = session.title,
        onBack = { confirmExit = true },
        actions = {
            TextButton(onClick = { vm.toggleBookmark(q.id) }) { Text(if (bookmarked) "★ Saved" else "☆ Save") }
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(onClick = vm::previous, enabled = session.index > 0, modifier = Modifier.weight(1f)) { Text("Previous") }
                    when {
                        session.mode.instantFeedback && !revealed ->
                            Button(onClick = vm::check, enabled = chosen != null, modifier = Modifier.weight(1f)) { Text("Check") }
                        isLast ->
                            Button(onClick = { confirmFinish = true }, modifier = Modifier.weight(1f)) { Text("Finish") }
                        else ->
                            Button(onClick = vm::next, modifier = Modifier.weight(1f)) { Text("Next") }
                    }
                }
            }
        },
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Question ${session.index + 1} of ${session.questions.size}", style = MaterialTheme.typography.labelLarge)
            if (remaining != null) {
                Text(
                    formatTime(remaining),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (remaining < 60) Bad else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        LinearProgressIndicator(
            progress = { (session.index + 1f) / session.questions.size },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        )
        Text("${q.category} · ${q.topic} · ${q.difficulty}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Text(q.question, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(12.dp))

        q.options.forEachIndexed { i, text ->
            val isChosen = chosen == i
            val border: Color
            val bg: Color
            when {
                revealed && i == q.answer -> { border = Good; bg = Good.copy(alpha = 0.12f) }
                revealed && isChosen -> { border = Bad; bg = Bad.copy(alpha = 0.12f) }
                isChosen -> { border = MaterialTheme.colorScheme.primary; bg = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) }
                else -> { border = MaterialTheme.colorScheme.outlineVariant; bg = Color.Transparent }
            }
            Card(
                onClick = { vm.select(i) },
                enabled = !revealed,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                border = BorderStroke(if (isChosen || (revealed && i == q.answer)) 2.dp else 1.dp, border),
                colors = CardDefaults.cardColors(containerColor = bg, disabledContainerColor = bg),
            ) {
                Row(Modifier.padding(14.dp)) {
                    Text("${LETTERS[i]}.", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(10.dp))
                    Text(text)
                }
            }
        }

        if (revealed) {
            val right = chosen == q.answer
            Spacer(Modifier.height(8.dp))
            Column(Modifier.fillMaxWidth()) {
                Text(
                    if (right) "Correct" else "Incorrect. The answer is ${LETTERS[q.answer]}.",
                    color = if (right) Good else Bad,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                Text(q.rationale, style = MaterialTheme.typography.bodyMedium)
            }
            if (!isLast) {
                Spacer(Modifier.height(8.dp))
                Button(onClick = vm::next, modifier = Modifier.fillMaxWidth()) { Text("Next question") }
            } else {
                Spacer(Modifier.height(8.dp))
                Button(onClick = vm::finish, modifier = Modifier.fillMaxWidth()) { Text("See results") }
            }
        }
        if (!session.mode.instantFeedback) {
            Spacer(Modifier.height(8.dp))
            Text("${session.selected.size} of ${session.questions.size} answered", style = MaterialTheme.typography.labelMedium)
        }
        Spacer(Modifier.height(24.dp))
    }

    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text("Leave this session?") },
            text = { Text("You can see results for the questions answered so far, or leave without saving a result.") },
            confirmButton = { TextButton(onClick = { confirmExit = false; vm.finish() }) { Text("End and see results") } },
            dismissButton = {
                Row {
                    TextButton(onClick = { confirmExit = false; vm.home() }) { Text("Leave") }
                    TextButton(onClick = { confirmExit = false }) { Text("Stay") }
                }
            },
        )
    }
    if (confirmFinish) {
        val unanswered = session.questions.size - session.selected.size
        AlertDialog(
            onDismissRequest = { confirmFinish = false },
            title = { Text("Finish?") },
            text = { Text(if (unanswered > 0) "$unanswered questions are unanswered and will be marked wrong." else "Submit your answers.") },
            confirmButton = { TextButton(onClick = { confirmFinish = false; vm.finish() }) { Text("Finish") } },
            dismissButton = { TextButton(onClick = { confirmFinish = false }) { Text("Keep going") } },
        )
    }
}
