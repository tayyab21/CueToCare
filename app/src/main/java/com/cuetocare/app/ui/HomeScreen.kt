package com.cuetocare.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.widget.Toast
import com.cuetocare.app.AppViewModel
import com.cuetocare.app.BuildConfig
import com.cuetocare.app.Screen
import com.cuetocare.app.UiState
import com.cuetocare.app.data.Mode

@Composable
fun HomeScreen(state: UiState, vm: AppViewModel) {
    val ctx = LocalContext.current
    LaunchedEffect(state.message) {
        state.message?.let { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show(); vm.clearMessage() }
    }
    val p = state.progress
    val answered = p.attempts.size
    val totalAttempts = p.attempts.values.sum()
    val totalCorrect = p.correct.values.sum()
    Page(title = "CueToCare", onBack = null) {
        Text("Practice for the NCLEX-RN exam", style = MaterialTheme.typography.titleMedium)
        BetaBanner()
        Card(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Stat("Questions", "${state.bank.items.size}")
                Stat("Answered", "$answered")
                Stat("Accuracy", pct(totalCorrect, totalAttempts))
            }
        }
        Spacer(Modifier.height(12.dp))
        ModeCard("Practice by category", "Untimed. See the answer and rationale after each question.") { vm.open(Screen.CategoryPicker(Mode.PRACTICE)) }
        ModeCard("Timed quiz", "Random questions against the clock. Results at the end.") { vm.open(Screen.TimedSetup) }
        ModeCard("Mock exam", "85 questions weighted like the NCLEX-RN test plan, 2 minutes each.") { vm.startMock() }
        ModeCard("Review mistakes", "${vm.mistakes().size} questions you last answered wrong.") { vm.startReview() }
        ModeCard("Bookmarks", "${p.bookmarks.size} saved questions.") { vm.startBookmarks() }
        ModeCard("My progress", "Accuracy by category and recent sessions.") { vm.open(Screen.Stats) }
        Spacer(Modifier.height(16.dp))
        Text(
            "Content version ${state.bank.version} · App ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column {
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun ModeCard(title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
    }
}
