package com.quizbattle.app.ui.leaderboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.LoadState
import androidx.paging.cachedIn
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.quizbattle.app.data.Repository
import com.quizbattle.app.data.userMessage
import com.quizbattle.app.ui.ErrorWithRetry

class LeaderboardViewModel(repo: Repository) : ViewModel() {
    val entries = repo.leaderboardPager().cachedIn(viewModelScope)
}

@Composable
fun LeaderboardScreen(vm: LeaderboardViewModel, myUserId: Int, myScore: Int) {
    val items = vm.entries.collectAsLazyPagingItems()
    // Після гри рахунок змінюється → перезавантажуємо таблицю з 1-ї сторінки
    LaunchedEffect(myScore) { items.refresh() }

    val refresh = items.loadState.refresh
    when {
        refresh is LoadState.Loading && items.itemCount == 0 -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        refresh is LoadState.Error && items.itemCount == 0 ->
            ErrorWithRetry(refresh.error.userMessage(), onRetry = { items.retry() }, modifier = Modifier.fillMaxSize())
        else -> LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(count = items.itemCount, key = items.itemKey { it.userId }) { index ->
                items[index]?.let { e ->
                    val me = e.userId == myUserId
                    Card(
                        Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = if (me) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("#${e.rank}", Modifier.padding(end = 14.dp), fontWeight = FontWeight.Bold)
                            Text(e.username + if (me) " (ви)" else "", Modifier.weight(1f))
                            Text("${e.totalScore}", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            if (items.loadState.append is LoadState.Loading) item {
                Box(Modifier.fillMaxWidth().padding(16.dp), Alignment.Center) { CircularProgressIndicator() }
            }
        }
    }
}
