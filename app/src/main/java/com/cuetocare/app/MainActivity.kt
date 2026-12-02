package com.cuetocare.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuetocare.app.ui.CategoryPickerScreen
import com.cuetocare.app.ui.CueTheme
import com.cuetocare.app.ui.HomeScreen
import com.cuetocare.app.ui.QuizScreen
import com.cuetocare.app.ui.ResultsScreen
import com.cuetocare.app.ui.StatsScreen
import com.cuetocare.app.ui.TimedSetupScreen

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { CueTheme { App(vm) } }
    }
}

@Composable
fun App(vm: AppViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    if (state.loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    // The quiz screen handles its own back press (asks before leaving).
    BackHandler(enabled = state.stack.size > 1 && state.screen != Screen.Quiz) {
        if (state.screen == Screen.Results) vm.home() else vm.back()
    }
    when (val s = state.screen) {
        Screen.Home -> HomeScreen(state, vm)
        is Screen.CategoryPicker -> CategoryPickerScreen(vm)
        Screen.TimedSetup -> TimedSetupScreen(state, vm)
        Screen.Quiz -> state.session?.let { QuizScreen(it, state.progress, vm) }
        Screen.Results -> state.session?.let { ResultsScreen(it, vm) }
        Screen.Stats -> StatsScreen(state, vm)
    }
}
