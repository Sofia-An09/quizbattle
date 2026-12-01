package com.quizbattle.app.data.remote

import com.google.gson.FieldNamingPolicy
import com.google.gson.GsonBuilder
import com.quizbattle.app.BuildConfig
import com.quizbattle.app.data.local.SessionStore
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/** Автоматично підставляє Authorization: Bearer <token> у всі запити (крім /auth/*). */
class AuthInterceptor(private val store: SessionStore) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.url.encodedPath.contains("/auth/")) return chain.proceed(request)
        val token = runBlocking { store.current()?.accessToken }
        val signed = if (token != null) request.newBuilder().header("Authorization", "Bearer $token").build() else request
        return chain.proceed(signed)
    }
}

/** При 401 пробує оновити access-токен через refresh-токен; якщо не вийшло — виходить із сесії. */
class TokenAuthenticator(
    private val store: SessionStore,
    private val plainApi: () -> ApiService,
) : Authenticator {
    override fun authenticate(route: Route?, response: Response): Request? {
        if (response.request.url.encodedPath.contains("/auth/")) return null
        if (responseCount(response) >= 2) return null
        return synchronized(this) { refreshLocked(response) }
    }

    private fun refreshLocked(response: Response): Request? {
        val session = runBlocking { store.current() } ?: return null
        val sentToken = response.request.header("Authorization")?.removePrefix("Bearer ")
        if (session.accessToken != sentToken) {
            // токен уже оновив інший запит
            return response.request.newBuilder().header("Authorization", "Bearer ${session.accessToken}").build()
        }
        return try {
            val auth = runBlocking { plainApi().refresh(RefreshRequest(session.refreshToken)) }
            runBlocking { store.save(auth) }
            response.request.newBuilder().header("Authorization", "Bearer ${auth.accessToken}").build()
        } catch (e: HttpException) {
            if (e.code() == 401) runBlocking { store.clear() }
            null
        } catch (e: Exception) {
            null
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) { count++; prior = prior.priorResponse }
        return count
    }
}

class ApiClient(store: SessionStore) {
    private val gson = GsonBuilder()
        .setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES)
        .create()

    // Безкоштовний Render «засинає» і прокидається до ~60 с, тому таймаути великі
    private fun baseClient() = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)

    private fun retrofit(client: OkHttpClient) = Retrofit.Builder()
        .baseUrl(BuildConfig.BASE_URL)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()

    private val plainApi: ApiService by lazy { retrofit(baseClient().build()).create(ApiService::class.java) }

    val api: ApiService = retrofit(
        baseClient()
            .addInterceptor(AuthInterceptor(store))
            .authenticator(TokenAuthenticator(store) { plainApi })
            .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
            .build()
    ).create(ApiService::class.java)
}
