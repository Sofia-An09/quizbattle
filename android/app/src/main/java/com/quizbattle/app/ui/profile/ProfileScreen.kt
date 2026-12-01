package com.quizbattle.app.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quizbattle.app.data.Repository
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(repo: Repository) {
    val me by repo.currentUser.collectAsState()
    val games by repo.sessionGames.collectAsState()
    val scope = rememberCoroutineScope()

    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(me?.username ?: "…", style = MaterialTheme.typography.headlineSmall)
                    Text(me?.email ?: "", style = MaterialTheme.typography.bodySmall)
                    Text("Роль: ${if (me?.role == "admin") "адміністратор" else "гравець"}")
                    Text("Загальний рахунок: ${me?.totalScore ?: 0}", style = MaterialTheme.typography.titleMedium)
                    Text("Місце в рейтингу: #${me?.rank ?: "–"}", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        item { Text("Ігри за поточну сесію", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
        if (games.isEmpty()) item { Text("Поки що немає ігор — оберіть квіз у каталозі.") }
        items(games) { g ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(g.quizTitle, style = MaterialTheme.typography.titleSmall)
                        Text("Правильно: ${g.correct} з ${g.total}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("+${g.scoreEarned}", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        item {
            OutlinedButton(onClick = { scope.launch { repo.logout() } }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Icon(Icons.AutoMirrored.Filled.Logout, null, Modifier.padding(end = 8.dp))
                Text("Вийти")
            }
        }
    }
}
