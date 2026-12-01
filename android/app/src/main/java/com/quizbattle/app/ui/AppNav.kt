package com.quizbattle.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.quizbattle.app.AppContainer
import com.quizbattle.app.data.Repository
import com.quizbattle.app.data.local.Session
import com.quizbattle.app.data.local.SessionState
import com.quizbattle.app.ui.admin.EditorScreen
import com.quizbattle.app.ui.auth.AuthScreen
import com.quizbattle.app.ui.game.GameScreen

/** Корінь: сесія з DataStore вирішує, що показувати — логін чи головний екран (без повторного входу). */
@Composable
fun AppRoot(container: AppContainer) {
    val state by container.sessionStore.state.collectAsState(initial = SessionState.Loading)
    when (val s = state) {
        SessionState.Loading -> CenterLoading()
        SessionState.LoggedOut -> AuthScreen(container.repository)
        is SessionState.LoggedIn -> MainNav(container.repository, s.session)
    }
}

@Composable
private fun MainNav(repo: Repository, session: Session) {
    val nav = rememberNavController()
    val intArg = listOf(navArgument("id") { type = NavType.IntType })
    NavHost(nav, startDestination = "home") {
        composable("home") {
            HomeScreen(repo, session, onPlay = { nav.navigate("game/$it") }, onEdit = { nav.navigate("editor/$it") })
        }
        composable("game/{id}", arguments = intArg) { entry ->
            GameScreen(repo, entry.arguments!!.getInt("id"), onExit = { nav.popBackStack() })
        }
        composable("editor/{id}", arguments = intArg) { entry ->
            EditorScreen(repo, entry.arguments!!.getInt("id"), onBack = { nav.popBackStack() })
        }
    }
}
