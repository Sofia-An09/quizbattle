package com.quizbattle.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun QuizBattleTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val scheme = if (dark) darkColorScheme(primary = Color(0xFFB9A7FF)) else lightColorScheme(primary = Color(0xFF5B3FD9))
    MaterialTheme(colorScheme = scheme, content = content)
}
