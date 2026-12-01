package com.quizbattle.app.ui.quizzes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.quizbattle.app.data.Repository
import com.quizbattle.app.data.paging.QuizFilters
import com.quizbattle.app.data.remote.QuizDto
import com.quizbattle.app.data.userMessage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class QuizListViewModel(private val repo: Repository) : ViewModel() {
    val search = MutableStateFlow("")
    val category = MutableStateFlow<String?>(null)
    val difficulty = MutableStateFlow<String?>(null)
    val sortBy = MutableStateFlow("newest")
    val categories = MutableStateFlow<List<String>>(emptyList())
    val message = MutableStateFlow<String?>(null)

    private val filters = combine(
        search.debounce { if (it.isEmpty()) 0L else 400L }, // не шлемо запит на кожну літеру
        category, difficulty, sortBy,
    ) { s, c, d, o -> QuizFilters(s.trim(), c, d, o) }.distinctUntilChanged()

    // Нові фільтри → новий Pager → список скидається до 1-ї сторінки і вантажиться з сервера
    val quizzes: Flow<PagingData<QuizDto>> = filters
        .flatMapLatest { repo.quizPager(it) }
        .cachedIn(viewModelScope)

    init {
        viewModelScope.launch { runCatching { categories.value = repo.categories() } }
    }

    fun delete(id: Int, onDone: () -> Unit) {
        viewModelScope.launch {
            try {
                repo.deleteQuiz(id)
                onDone()
            } catch (e: Exception) {
                message.value = e.userMessage()
            }
        }
    }
}
