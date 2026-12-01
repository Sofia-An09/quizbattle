package com.quizbattle.app.data

import androidx.paging.Pager
import androidx.paging.PagingConfig
import com.google.gson.JsonParser
import com.quizbattle.app.data.local.SessionStore
import com.quizbattle.app.data.paging.LeaderboardPagingSource
import com.quizbattle.app.data.paging.PAGE_SIZE
import com.quizbattle.app.data.paging.QuizFilters
import com.quizbattle.app.data.paging.QuizPagingSource
import com.quizbattle.app.data.remote.*
import kotlinx.coroutines.flow.MutableStateFlow
import retrofit2.HttpException
import java.io.IOException

/** Гра, пройдена в поточній сесії додатку (показується в профілі). */
data class PlayedGame(val quizTitle: String, val scoreEarned: Int, val correct: Int, val total: Int)

class Repository(private val api: ApiService, val store: SessionStore) {
    // Актуальні дані користувача — оновлюються одразу після кожної гри (шапка + профіль)
    val currentUser = MutableStateFlow<UserDto?>(null)
    val sessionGames = MutableStateFlow<List<PlayedGame>>(emptyList())

    private fun pagerConfig() = PagingConfig(pageSize = PAGE_SIZE, initialLoadSize = PAGE_SIZE, prefetchDistance = 5, enablePlaceholders = false)

    fun quizPager(filters: QuizFilters) = Pager(pagerConfig()) { QuizPagingSource(api, filters) }.flow
    fun leaderboardPager() = Pager(pagerConfig()) { LeaderboardPagingSource(api) }.flow

    // --- auth ---
    suspend fun login(login: String, password: String) = onAuth(api.login(LoginRequest(login.trim(), password)))
    suspend fun register(username: String, email: String, password: String) =
        onAuth(api.register(RegisterRequest(username.trim(), email.trim(), password)))

    private suspend fun onAuth(auth: AuthResponse) {
        sessionGames.value = emptyList()
        currentUser.value = auth.user
        store.save(auth)
    }

    suspend fun refreshMe() { currentUser.value = api.me() }

    suspend fun logout() {
        store.clear()
        currentUser.value = null
        sessionGames.value = emptyList()
    }

    // --- quizzes ---
    suspend fun categories() = api.categories()
    suspend fun quiz(id: Int) = api.quiz(id)
    suspend fun check(questionId: Int, option: Int) = api.check(questionId, CheckRequest(option))

    suspend fun submit(quizId: Int, quizTitle: String, answers: List<AnswerDto>): SubmitResponse {
        val result = api.submit(quizId, SubmitRequest(answers))
        currentUser.value = currentUser.value?.copy(totalScore = result.totalScore, rank = result.rank)
        sessionGames.value = listOf(PlayedGame(quizTitle, result.scoreEarned, result.correctCount, result.totalQuestions)) + sessionGames.value
        return result
    }

    // --- admin CRUD ---
    suspend fun createQuiz(body: QuizInput) = api.createQuiz(body)
    suspend fun updateQuiz(id: Int, body: QuizInput) = api.updateQuiz(id, body)
    suspend fun deleteQuiz(id: Int) = api.deleteQuiz(id)
    suspend fun addQuestion(quizId: Int, body: QuestionInput) = api.addQuestion(quizId, body)
    suspend fun updateQuestion(id: Int, body: QuestionInput) = api.updateQuestion(id, body)
    suspend fun deleteQuestion(id: Int) = api.deleteQuestion(id)
}

/** Перетворює помилку мережі/сервера на зрозуміле повідомлення українською. */
fun Throwable.userMessage(): String = when (this) {
    is HttpException -> {
        val detail = runCatching {
            val body = response()?.errorBody()?.string().orEmpty()
            val d = JsonParser.parseString(body).asJsonObject["detail"]
            if (d.isJsonArray) d.asJsonArray[0].asJsonObject["msg"].asString else d.asString
        }.getOrNull()
        detail ?: "Помилка сервера (${code()})"
    }
    is IOException -> "Немає зв'язку із сервером. Безкоштовний Render може прокидатися — спробуйте ще раз за хвилину."
    else -> message ?: "Невідома помилка"
}
