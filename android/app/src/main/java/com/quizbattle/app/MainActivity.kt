package com.quizbattle.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.quizbattle.app.ui.AppRoot
import com.quizbattle.app.ui.theme.QuizBattleTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as QuizBattleApp).container
        setContent {
            QuizBattleTheme {
                Surface(Modifier.fillMaxSize()) { AppRoot(container) }
            }
        }
    }
}
