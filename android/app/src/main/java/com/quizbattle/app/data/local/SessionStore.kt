package com.quizbattle.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.quizbattle.app.data.remote.AuthResponse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "session")

data class Session(
    val accessToken: String,
    val refreshToken: String,
    val userId: Int,
    val username: String,
    val role: String,
)

sealed interface SessionState {
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data class LoggedIn(val session: Session) : SessionState
}

/** Токени сесії зберігаються в Jetpack DataStore і переживають перезапуск додатку. */
class SessionStore(private val context: Context) {
    private object Keys {
        val ACCESS = stringPreferencesKey("access_token")
        val REFRESH = stringPreferencesKey("refresh_token")
        val USER_ID = intPreferencesKey("user_id")
        val USERNAME = stringPreferencesKey("username")
        val ROLE = stringPreferencesKey("role")
    }

    val state: Flow<SessionState> = context.dataStore.data.map { it.toState() }

    suspend fun current(): Session? = (state.first() as? SessionState.LoggedIn)?.session

    suspend fun save(auth: AuthResponse) {
        context.dataStore.edit {
            it[Keys.ACCESS] = auth.accessToken
            it[Keys.REFRESH] = auth.refreshToken
            it[Keys.USER_ID] = auth.user.id
            it[Keys.USERNAME] = auth.user.username
            it[Keys.ROLE] = auth.user.role
        }
    }

    suspend fun clear() {
        context.dataStore.edit { it.clear() }
    }

    private fun Preferences.toState(): SessionState {
        val access = this[Keys.ACCESS]
        val refresh = this[Keys.REFRESH]
        if (access == null || refresh == null) return SessionState.LoggedOut
        return SessionState.LoggedIn(
            Session(access, refresh, this[Keys.USER_ID] ?: 0, this[Keys.USERNAME] ?: "", this[Keys.ROLE] ?: "user")
        )
    }
}
