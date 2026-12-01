package com.quizbattle.app.ui.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quizbattle.app.data.Repository
import com.quizbattle.app.data.remote.AnswerDto
import com.quizbattle.app.data.remote.QuizDetailDto
import com.quizbattle.app.data.remote.SubmitResponse
import com.quizbattle.app.data.userMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val QUESTION_SECONDS = 20

data class GameUi(
    val loading: Boolean = true,
    val error: String? = null,
    val quiz: QuizDetailDto? = null,
    val index: Int = 0,
    val timeLeft: Int = QUESTION_SECONDS,
    val selected: Int? = null,        // -1 = час вийшов
    val correctOption: Int? = null,   // -1 = не вдалося перевірити
    val score: Int = 0,               // накопичені бали поточної гри
    val correctCount: Int = 0,
    val finished: Boolean = false,
    val submitError: String? = null,
    val result: SubmitResponse? = null,
)

class GameViewModel(private val repo: Repository, private val quizId: Int) : ViewModel() {
    private val _ui = MutableStateFlow(GameUi())
    val ui: StateFlow<GameUi> = _ui.asStateFlow()

    private val answers = mutableListOf<AnswerDto>()
    private var timer: Job? = null

    init { load() }

    fun load() {
        viewModelScope.launch {
            _ui.value = GameUi()
            try {
                val quiz = repo.quiz(quizId)
                if (quiz.questions.isEmpty()) {
                    _ui.update { it.copy(loading = false, error = "У цьому квізі ще немає питань") }
                } else {
                    _ui.update { it.copy(loading = false, quiz = quiz) }
                    startTimer()
                }
            } catch (e: Exception) {
                _ui.update { it.copy(loading = false, error = e.userMessage()) }
            }
        }
    }

    private fun startTimer() {
        timer?.cancel()
        _ui.update { it.copy(timeLeft = QUESTION_SECONDS) }
        timer = viewModelScope.launch {
            while (_ui.value.timeLeft > 0) {
                delay(1000)
                _ui.update { it.copy(timeLeft = it.timeLeft - 1) }
            }
            answer(-1)
        }
    }

    fun answer(option: Int) {
        val state = _ui.value
        val quiz = state.quiz ?: return
        if (state.selected != null) return
        timer?.cancel()
        val question = quiz.questions[state.index]
        _ui.update { it.copy(selected = option) }
        answers += AnswerDto(question.id, option)
        viewModelScope.launch {
            try {
                val r = repo.check(question.id, option)
                _ui.update {
                    it.copy(
                        correctOption = r.correctOption,
                        score = it.score + r.pointsEarned,
                        correctCount = it.correctCount + if (r.correct) 1 else 0,
                    )
                }
            } catch (e: Exception) {
                _ui.update { it.copy(correctOption = -1) }
            }
        }
    }

    fun next() {
        val state = _ui.value
        val quiz = state.quiz ?: return
        if (state.index + 1 < quiz.questions.size) {
            _ui.update { it.copy(index = it.index + 1, selected = null, correctOption = null) }
            startTimer()
        } else {
            submit()
        }
    }

    fun submit() {
        val quiz = _ui.value.quiz ?: return
        _ui.update { it.copy(finished = true, submitError = null) }
        viewModelScope.launch {
            try {
                // Сервер перераховує бали сам і повертає оновлений рахунок і місце
                val result = repo.submit(quizId, quiz.title, answers.toList())
                _ui.update { it.copy(result = result) }
            } catch (e: Exception) {
                _ui.update { it.copy(submitError = e.userMessage()) }
            }
        }
    }
}
