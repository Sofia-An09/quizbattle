package com.quizbattle.app.data.remote

// Назви полів у camelCase автоматично мапляться на snake_case (див. ApiClient: FieldNamingPolicy).

data class RegisterRequest(val username: String, val email: String, val password: String)
data class LoginRequest(val login: String, val password: String)
data class RefreshRequest(val refreshToken: String)

data class UserDto(
    val id: Int,
    val username: String,
    val email: String,
    val role: String,
    val totalScore: Int,
    val rank: Int? = null,
)

data class AuthResponse(val accessToken: String, val refreshToken: String, val user: UserDto)

data class PageDto<T>(val items: List<T>, val page: Int, val limit: Int, val total: Int, val hasNext: Boolean)

data class QuizDto(
    val id: Int,
    val title: String,
    val description: String,
    val category: String,
    val difficulty: String,
    val questionsCount: Int,
    val playsCount: Int,
    val createdAt: String,
)

data class QuestionDto(
    val id: Int,
    val quizId: Int,
    val questionText: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctOption: Int?,
    val points: Int,
) {
    val options: List<String> get() = listOf(optionA, optionB, optionC, optionD)
}

data class QuizDetailDto(
    val id: Int,
    val title: String,
    val description: String,
    val category: String,
    val difficulty: String,
    val questionsCount: Int,
    val playsCount: Int,
    val createdAt: String,
    val questions: List<QuestionDto>,
)

data class QuizInput(val title: String, val description: String, val category: String, val difficulty: String)

data class QuestionInput(
    val questionText: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctOption: Int,
    val points: Int,
)

data class AnswerDto(val questionId: Int, val selectedOption: Int)
data class SubmitRequest(val answers: List<AnswerDto>)
data class SubmitResponse(
    val scoreEarned: Int,
    val correctCount: Int,
    val totalQuestions: Int,
    val totalScore: Int,
    val rank: Int,
)

data class CheckRequest(val selectedOption: Int)
data class CheckResponse(val correct: Boolean, val correctOption: Int, val pointsEarned: Int)

data class LeaderboardEntryDto(val rank: Int, val userId: Int, val username: String, val totalScore: Int)

data class HistoryDto(val id: Int, val quizId: Int, val quizTitle: String, val scoreEarned: Int, val completedAt: String)
