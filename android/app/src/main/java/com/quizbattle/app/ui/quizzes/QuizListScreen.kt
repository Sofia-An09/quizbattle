package com.quizbattle.app.ui.quizzes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.quizbattle.app.data.remote.QuizDto
import com.quizbattle.app.data.userMessage
import com.quizbattle.app.ui.ChipRow
import com.quizbattle.app.ui.difficultyLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizListScreen(vm: QuizListViewModel, adminMode: Boolean, onPlay: (Int) -> Unit, onEdit: (Int) -> Unit) {
    val items = vm.quizzes.collectAsLazyPagingItems()
    val search by vm.search.collectAsState()
    val category by vm.category.collectAsState()
    val difficulty by vm.difficulty.collectAsState()
    val sortBy by vm.sortBy.collectAsState()
    val categories by vm.categories.collectAsState()
    val message by vm.message.collectAsState()
    var toDelete by remember { mutableStateOf<QuizDto?>(null) }

    // Після повернення з редактора підтягуємо свіжі дані
    if (adminMode) LaunchedEffect(Unit) { items.refresh() }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            OutlinedTextField(
                value = search, onValueChange = { vm.search.value = it },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                placeholder = { Text("Пошук за назвою") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(12.dp),
            )
            ChipRow {
                listOf<Pair<String?, String>>(null to "Усі рівні", "easy" to "Легко", "medium" to "Середньо", "hard" to "Складно")
                    .forEach { (v, label) ->
                        FilterChip(difficulty == v, { vm.difficulty.value = v }, label = { Text(label) })
                    }
            }
            ChipRow {
                FilterChip(category == null, { vm.category.value = null }, label = { Text("Усі категорії") })
                categories.forEach { c -> FilterChip(category == c, { vm.category.value = c }, label = { Text(c) }) }
            }
            ChipRow {
                FilterChip(sortBy == "newest", { vm.sortBy.value = "newest" }, label = { Text("Нові") })
                FilterChip(sortBy == "popularity", { vm.sortBy.value = "popularity" }, label = { Text("Популярні") })
            }

            val refresh = items.loadState.refresh
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    refresh is LoadState.Loading && items.itemCount == 0 ->
                        CircularProgressIndicator(Modifier.align(Alignment.Center))
                    refresh is LoadState.Error && items.itemCount == 0 ->
                        Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(refresh.error.userMessage(), color = MaterialTheme.colorScheme.error)
                            Button(onClick = { items.retry() }, Modifier.padding(top = 12.dp)) { Text("Повторити") }
                        }
                    refresh is LoadState.NotLoading && items.itemCount == 0 ->
                        Text("Нічого не знайдено. Змініть пошук або фільтри.", Modifier.align(Alignment.Center).padding(24.dp))
                    else -> LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp, 8.dp, 12.dp, 88.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(count = items.itemCount, key = items.itemKey { it.id }) { index ->
                            items[index]?.let { quiz ->
                                QuizCard(quiz, adminMode, onClick = { if (adminMode) onEdit(quiz.id) else onPlay(quiz.id) },
                                    onEdit = { onEdit(quiz.id) }, onDelete = { toDelete = quiz })
                            }
                        }
                        // Lazy Loading: індикатор унизу, поки вантажиться наступна сторінка
                        when (val append = items.loadState.append) {
                            is LoadState.Loading -> item {
                                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                            }
                            is LoadState.Error -> item {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                    Text(append.error.userMessage(), Modifier.weight(1f), color = MaterialTheme.colorScheme.error)
                                    TextButton(onClick = { items.retry() }) { Text("Ще раз") }
                                }
                            }
                            else -> {}
                        }
                    }
                }
            }
        }
        if (adminMode) {
            FloatingActionButton(onClick = { onEdit(0) }, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
                Icon(Icons.Filled.Add, contentDescription = "Створити квіз")
            }
        }
    }

    toDelete?.let { quiz ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Видалити квіз?") },
            text = { Text("«${quiz.title}» та всі його питання буде видалено остаточно.") },
            confirmButton = {
                TextButton(onClick = { vm.delete(quiz.id) { items.refresh() }; toDelete = null }) { Text("Видалити") }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Скасувати") } },
        )
    }
    message?.let {
        AlertDialog(
            onDismissRequest = { vm.message.value = null },
            text = { Text(it) },
            confirmButton = { TextButton(onClick = { vm.message.value = null }) { Text("OK") } },
        )
    }
}

@Composable
private fun QuizCard(quiz: QuizDto, adminMode: Boolean, onClick: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(quiz.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${quiz.category} • ${difficultyLabel(quiz.difficulty)} • ${quiz.questionsCount} пит. • 🔥 ${quiz.playsCount}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (adminMode) {
                IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, "Редагувати") }
                IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, "Видалити") }
            }
        }
    }
}
