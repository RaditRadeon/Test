package com.example

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Question(
    val id: Int,
    val text: String,
    val options: List<String>,
    val correctOptionIndex: Int
)

enum class AppState { INTRO, EXAM, RESULT }

data class ExamUiState(
    val appState: AppState = AppState.INTRO,
    val questions: List<Question> = emptyList(),
    val currentQuestionIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val timeRemainingSeconds: Int = 300, // 5 minutes
    val score: Int = 0
)

class MainViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ExamUiState())
    val uiState: StateFlow<ExamUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    init {
        _uiState.update { it.copy(questions = sampleQuestions) }
    }

    fun startExam() {
        _uiState.update {
            it.copy(
                appState = AppState.EXAM,
                currentQuestionIndex = 0,
                selectedOptionIndex = null,
                timeRemainingSeconds = 300,
                score = 0
            )
        }
        startTimer()
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                _uiState.update { state ->
                    if (state.timeRemainingSeconds > 0 && state.appState == AppState.EXAM) {
                        state.copy(timeRemainingSeconds = state.timeRemainingSeconds - 1)
                    } else {
                        if (state.timeRemainingSeconds <= 0 && state.appState == AppState.EXAM) {
                            finishExam()
                        }
                        state
                    }
                }
            }
        }
    }

    fun selectOption(index: Int) {
        _uiState.update { it.copy(selectedOptionIndex = index) }
    }

    fun nextQuestion() {
        val state = _uiState.value
        if (state.selectedOptionIndex == null) return

        val isCorrect = state.selectedOptionIndex == state.questions[state.currentQuestionIndex].correctOptionIndex
        val newScore = if (isCorrect) state.score + 1 else state.score

        if (state.currentQuestionIndex < state.questions.size - 1) {
            _uiState.update {
                it.copy(
                    currentQuestionIndex = it.currentQuestionIndex + 1,
                    selectedOptionIndex = null,
                    score = newScore
                )
            }
        } else {
            _uiState.update { it.copy(score = newScore) }
            finishExam()
        }
    }

    private fun finishExam() {
        timerJob?.cancel()
        _uiState.update {
            it.copy(appState = AppState.RESULT)
        }
    }
}

val sampleQuestions = listOf(
    Question(1, "What is the primary language used for modern Android app development?", listOf("Java", "Kotlin", "Swift", "C++"), 1),
    Question(2, "Which Jetpack component is used for declarative, UI-first programming?", listOf("Navigation", "Room", "Jetpack Compose", "WorkManager"), 2),
    Question(3, "What Coroutine scope is automatically bounded to an Android ViewModel's lifecycle?", listOf("GlobalScope", "lifecycleScope", "viewModelScope", "coroutineScope"), 2),
    Question(4, "Which component ensures data persistence even across application restarts?", listOf("DataStore / Room", "StateFlow", "Intent", "ViewModel"), 0),
    Question(5, "In Jetpack Compose, what modifier is used to ensure a child element fills its parent entirely?", listOf("fillParentSize()", "matchParent()", "fillMaxSize()", "wrapContent()"), 2),
    Question(6, "Which tool replaces the traditional XML layouts in modern Android frontend development?", listOf("Compose", "ViewBinding", "DataBinding", "LinearLayout"), 0)
)
