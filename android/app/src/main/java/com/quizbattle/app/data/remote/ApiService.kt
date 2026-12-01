package com.quizbattle.app.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    @POST("auth/register") suspend fun register(@Body body: RegisterRequest): AuthResponse
    @POST("auth/login") suspend fun login(@Body body: LoginRequest): AuthResponse
    @POST("auth/refresh") suspend fun refresh(@Body body: RefreshRequest): AuthResponse

    @GET("users/me") suspend fun me(): UserDto
    @GET("users/me/history") suspend fun history(): List<HistoryDto>

    // Фільтрація, пошук, сортування та пагінація виконуються на сервері (SQL)
    @GET("quizzes")
    suspend fun quizzes(
        @Query("page") page: Int,
        @Query("limit") limit: Int,
        @Query("search") search: String?,
        @Query("category") category: String?,
        @Query("difficulty") difficulty: String?,
        @Query("sort_by") sortBy: String,
    ): PageDto<QuizDto>

    @GET("quizzes/categories") suspend fun categories(): List<String>
    @GET("quizzes/{id}") suspend fun quiz(@Path("id") id: Int): QuizDetailDto

    @POST("quizzes") suspend fun createQuiz(@Body body: QuizInput): QuizDto
    @PUT("quizzes/{id}") suspend fun updateQuiz(@Path("id") id: Int, @Body body: QuizInput): QuizDto
    @DELETE("quizzes/{id}") suspend fun deleteQuiz(@Path("id") id: Int)

    @POST("quizzes/{id}/questions")
    suspend fun addQuestion(@Path("id") quizId: Int, @Body body: QuestionInput): QuestionDto
    @PUT("questions/{id}") suspend fun updateQuestion(@Path("id") id: Int, @Body body: QuestionInput): QuestionDto
    @DELETE("questions/{id}") suspend fun deleteQuestion(@Path("id") id: Int)

    @POST("questions/{id}/check") suspend fun check(@Path("id") id: Int, @Body body: CheckRequest): CheckResponse
    @POST("quizzes/{id}/submit") suspend fun submit(@Path("id") id: Int, @Body body: SubmitRequest): SubmitResponse

    @GET("leaderboard")
    suspend fun leaderboard(@Query("page") page: Int, @Query("limit") limit: Int): PageDto<LeaderboardEntryDto>
}
