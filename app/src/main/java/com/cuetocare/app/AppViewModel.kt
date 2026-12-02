package com.cuetocare.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cuetocare.app.data.Blueprint
import com.cuetocare.app.data.ContentRepository
import com.cuetocare.app.data.Mode
import com.cuetocare.app.data.Progress
import com.cuetocare.app.data.ProgressStore
import com.cuetocare.app.data.Question
import com.cuetocare.app.data.QuestionBank
import com.cuetocare.app.data.SessionRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

sealed interface Screen {
    data object Home : Screen
    data class CategoryPicker(val mode: Mode) : Screen
    data object TimedSetup : Screen
    data object Quiz : Screen
    data object Results : Screen
    data object Stats : Screen
}

data class Session(
    val mode: Mode,
    val title: String,
    val questions: List<Question>,
    val index: Int = 0,
    val selected: Map<Int, Int> = emptyMap(),   // question index -> chosen option
    val revealed: Set<Int> = emptySet(),        // instant-feedback questions already checked
    val timeLimitSec: Int? = null,
    val startedAt: Long = System.currentTimeMillis(),
    val finishedAt: Long? = null,
) {
    val current: Question get() = questions[index]
    val correctCount: Int get() = selected.count { (i, opt) -> questions[i].answer == opt }
}

data class UiState(
    val loading: Boolean = true,
    val bank: QuestionBank = QuestionBank(),
    val progress: Progress = Progress(),
    val stack: List<Screen> = listOf(Screen.Home),
    val session: Session? = null,
    val message: String? = null,
) {
    val screen: Screen get() = stack.last()
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val content = ContentRepository(app, BuildConfig.CONTENT_URL)
    private val store = ProgressStore(app)
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val bank = content.load()
            _state.update { it.copy(loading = false, bank = bank, progress = store.load()) }
            content.refresh(bank.version)?.let { newer ->
                _state.update { it.copy(bank = newer, message = "Question bank updated: ${newer.items.size} questions") }
            }
        }
    }

    // ---------- navigation ----------
    fun open(screen: Screen) = _state.update { it.copy(stack = it.stack + screen) }
    fun back() = _state.update { if (it.stack.size > 1) it.copy(stack = it.stack.dropLast(1)) else it }
    fun home() = _state.update { it.copy(stack = listOf(Screen.Home), session = null) }
    fun clearMessage() = _state.update { it.copy(message = null) }

    // ---------- question pools ----------
    private val all get() = _state.value.bank.items
    fun countIn(category: String?) = if (category == null) all.size else all.count { it.category == category }
    fun mistakes(): List<Question> = all.filter { _state.value.progress.lastCorrect[it.id] == false }
    fun bookmarked(): List<Question> = all.filter { it.id in _state.value.progress.bookmarks }

    // ---------- starting sessions ----------
    fun startPractice(category: String?) {
        val pool = (if (category == null) all else all.filter { it.category == category }).shuffled()
        start(Session(Mode.PRACTICE, category ?: "All categories", pool))
    }

    fun startTimed(count: Int, secondsPerQuestion: Int = 72) {
        val pool = all.shuffled().take(count)
        start(Session(Mode.TIMED, "Timed quiz", pool, timeLimitSec = pool.size * secondsPerQuestion))
    }

    /** Mock exam: 85 questions drawn to match the NCLEX-RN blueprint weights, 2 minutes each. */
    fun startMock(size: Int = 85) {
        val picked = mutableListOf<Question>()
        Blueprint.weights.forEach { (cat, w) ->
            picked += all.filter { it.category == cat }.shuffled().take((size * w).roundToInt())
        }
        if (picked.size < size) picked += (all - picked.toSet()).shuffled().take(size - picked.size)
        val pool = picked.take(size).shuffled()
        start(Session(Mode.MOCK, "Mock exam", pool, timeLimitSec = pool.size * 120))
    }

    fun startReview() = start(Session(Mode.REVIEW, "Review mistakes", mistakes().shuffled()))
    fun startBookmarks() = start(Session(Mode.BOOKMARKS, "Bookmarks", bookmarked().shuffled()))

    private fun start(session: Session) {
        if (session.questions.isEmpty()) {
            _state.update { it.copy(message = "No questions here yet.") }
            return
        }
        _state.update { it.copy(session = session, stack = it.stack + Screen.Quiz) }
    }

    // ---------- answering ----------
    fun select(option: Int) = updateSession { s ->
        if (s.mode.instantFeedback && s.index in s.revealed) s else s.copy(selected = s.selected + (s.index to option))
    }

    /** Instant-feedback modes: check the chosen answer and record it. */
    fun check() {
        val s = _state.value.session ?: return
        val choice = s.selected[s.index] ?: return
        if (s.index in s.revealed) return
        record(s.current, choice == s.current.answer)
        updateSession { it.copy(revealed = it.revealed + it.index) }
    }

    fun next() = updateSession { if (it.index < it.questions.lastIndex) it.copy(index = it.index + 1) else it }
    fun previous() = updateSession { if (it.index > 0) it.copy(index = it.index - 1) else it }
    fun goTo(i: Int) = updateSession { it.copy(index = i.coerceIn(0, it.questions.lastIndex)) }

    fun finish() {
        val s = _state.value.session ?: return
        if (s.finishedAt != null) return
        if (!s.mode.instantFeedback) {
            s.questions.forEachIndexed { i, q -> s.selected[i]?.let { record(q, it == q.answer, save = false) } }
        }
        val answered = if (s.mode.instantFeedback) s.revealed.size else s.questions.size
        val correct = if (s.mode.instantFeedback) s.revealed.count { s.selected[it] == s.questions[it].answer } else s.correctCount
        val rec = SessionRecord(s.mode.name, System.currentTimeMillis(), correct, answered)
        val p = _state.value.progress.let { it.copy(history = (it.history + rec).takeLast(100)) }
        store.save(p)
        _state.update {
            it.copy(
                progress = p,
                session = s.copy(finishedAt = System.currentTimeMillis()),
                stack = it.stack.dropLast(1) + Screen.Results,
            )
        }
    }

    private fun record(q: Question, isCorrect: Boolean, save: Boolean = true) {
        _state.update { st ->
            val p = st.progress
            val np = p.copy(
                lastCorrect = p.lastCorrect + (q.id to isCorrect),
                attempts = p.attempts + (q.id to (p.attempts[q.id] ?: 0) + 1),
                correct = p.correct + (q.id to (p.correct[q.id] ?: 0) + if (isCorrect) 1 else 0),
            )
            st.copy(progress = np)
        }
        if (save) store.save(_state.value.progress)
    }

    fun toggleBookmark(id: String) {
        _state.update { st ->
            val b = st.progress.bookmarks
            st.copy(progress = st.progress.copy(bookmarks = if (id in b) b - id else b + id))
        }
        store.save(_state.value.progress)
    }

    fun resetProgress() {
        val p = Progress()
        store.save(p)
        _state.update { it.copy(progress = p, message = "Progress reset") }
    }

    private fun updateSession(f: (Session) -> Session) =
        _state.update { st -> st.session?.let { st.copy(session = f(it)) } ?: st }
}
