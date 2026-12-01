package com.quizbattle.app

import android.app.Application
import android.content.Context
import com.quizbattle.app.data.Repository
import com.quizbattle.app.data.local.SessionStore
import com.quizbattle.app.data.remote.ApiClient

class AppContainer(context: Context) {
    val sessionStore = SessionStore(context)
    private val client = ApiClient(sessionStore)
    val repository = Repository(client.api, sessionStore)
}

class QuizBattleApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
