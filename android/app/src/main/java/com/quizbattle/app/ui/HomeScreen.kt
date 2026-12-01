package com.quizbattle.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.quizbattle.app.data.Repository
import com.quizbattle.app.data.local.Session
import com.quizbattle.app.ui.admin.AdminQuizListHost
import com.quizbattle.app.ui.leaderboard.LeaderboardScreen
import com.quizbattle.app.ui.leaderboard.LeaderboardViewModel
import com.quizbattle.app.ui.profile.ProfileScreen
import com.quizbattle.app.ui.quizzes.QuizListScreen
import com.quizbattle.app.ui.quizzes.QuizListViewModel

enum class Tab(val title: String, val icon: ImageVector) {
    QUIZZES("Квізи", Icons.Filled.Quiz),
    LEADERBOARD("Рейтинг", Icons.Filled.EmojiEvents),
    PROFILE("Профіль", Icons.Filled.Person),
    ADMIN("Адмін", Icons.Filled.AdminPanelSettings),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(repo: Repository, session: Session, onPlay: (Int) -> Unit, onEdit: (Int) -> Unit) {
    var tab by rememberSaveable { mutableStateOf(Tab.QUIZZES) }
    val me by repo.currentUser.collectAsState()
    val isAdmin = (me?.role ?: session.role) == "admin"
    val tabs = Tab.values().filter { it != Tab.ADMIN || isAdmin }

    LaunchedEffect(Unit) { runCatching { repo.refreshMe() } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("QuizBattle") },
                actions = {
                    // Актуальні бали в шапці — оновлюються одразу після гри
                    Text(
                        "⭐ ${me?.totalScore ?: 0}   #${me?.rank ?: "–"}",
                        modifier = Modifier.padding(end = 16.dp),
                    )
                },
            )
        },
        bottomBar = {
            NavigationBar {
                tabs.forEach {
                    NavigationBarItem(
                        selected = tab == it,
                        onClick = { tab = it },
                        icon = { Icon(it.icon, contentDescription = it.title) },
                        label = { Text(it.title) },
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (tab) {
                Tab.QUIZZES -> {
                    val vm: QuizListViewModel = viewModel(key = "quizzes", factory = vmFactory { QuizListViewModel(repo) })
                    QuizListScreen(vm, adminMode = false, onPlay = onPlay, onEdit = {})
                }
                Tab.LEADERBOARD -> {
                    val vm: LeaderboardViewModel = viewModel(factory = vmFactory { LeaderboardViewModel(repo) })
                    LeaderboardScreen(vm, myUserId = me?.id ?: session.userId, myScore = me?.totalScore ?: 0)
                }
                Tab.PROFILE -> ProfileScreen(repo)
                Tab.ADMIN -> AdminQuizListHost(repo, onEdit = onEdit)
            }
        }
    }
}
