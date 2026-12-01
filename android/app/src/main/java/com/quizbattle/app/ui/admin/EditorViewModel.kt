package com.quizbattle.app.ui.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quizbattle.app.data.Repository
import com.quizbattle.app.data.remote.QuestionDto
import com.quizbattle.app.data.remote.QuestionInput
import com.quizbattle.app.data.remote.QuizInput
import com.quizbattle.app.data.userMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditorUi(
    val quizId: Int = 0, // 0 = новий квіз
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val difficulty: String = "easy",
    val questions: List<QuestionDto> = emptyList(),
    val loading: Boolean = false,
    val busy: Boolean = false,
    val message: String? = null,
)

class EditorViewModel(private val repo: Repository, id: Int) : ViewModel() {
    private val _ui = MutableStateFlow(EditorUi(quizId = id, loading = id > 0))
    val ui: StateFlow<EditorUi> = _ui.asStateFlow()

    init {
        if (id > 0) viewModelScope.launch {
            try { loadQuiz() } catch (e: Exception) { _ui.update { it.copy(loading = false, message = e.userMessage()) } }
        }
    }

    private suspend fun loadQuiz() {
        val q = repo.quiz(_ui.value.quizId) // адмін отримує correct_option
        _ui.update {
            it.copy(title = q.title, description = q.description, category = q.category,
                difficulty = q.difficulty, questions = q.questions, loading = false)
        }
    }

    fun update(change: (EditorUi) -> EditorUi) = _ui.update(change)
    fun clearMessage() = _ui.update { it.copy(message = null) }

    fun saveQuiz() = busy {
        val s = _ui.value
        if (s.title.isBlank() || s.category.isBlank()) {
            _ui.update { it.copy(message = "Заповніть назву та категорію") }
            return@busy
        }
        val body = QuizInput(s.title.trim(), s.description.trim(), s.category.trim(), s.difficulty)
        if (s.quizId == 0) {
            val created = repo.createQuiz(body)
            _ui.update { it.copy(quizId = created.id, message = "Квіз створено. Тепер додайте питання") }
        } else {
            repo.updateQuiz(s.quizId, body)
            _ui.update { it.copy(message = "Збережено") }
        }
    }

    fun saveQuestion(existingId: Int?, input: QuestionInput) = busy {
        if (existingId == null) repo.addQuestion(_ui.value.quizId, input) else repo.updateQuestion(existingId, input)
        loadQuiz()
    }

    fun deleteQuestion(id: Int) = busy {
        repo.deleteQuestion(id)
        loadQuiz()
    }

    private fun busy(block: suspend () -> Unit) {
        viewModelScope.launch {
            _ui.update { it.copy(busy = true) }
            try { block() } catch (e: Exception) { _ui.update { it.copy(message = e.userMessage()) } }
            _ui.update { it.copy(busy = false) }
        }
    }
}
