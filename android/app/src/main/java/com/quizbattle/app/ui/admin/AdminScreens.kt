package com.quizbattle.app.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.quizbattle.app.data.Repository
import com.quizbattle.app.data.remote.QuestionDto
import com.quizbattle.app.data.remote.QuestionInput
import com.quizbattle.app.ui.ChipRow
import com.quizbattle.app.ui.difficultyLabel
import com.quizbattle.app.ui.quizzes.QuizListScreen
import com.quizbattle.app.ui.quizzes.QuizListViewModel
import com.quizbattle.app.ui.vmFactory

/** Вкладка «Адмін»: той самий каталог із пагінацією, але з кнопками створення / редагування / видалення. */
@Composable
fun AdminQuizListHost(repo: Repository, onEdit: (Int) -> Unit) {
    val vm: QuizListViewModel = viewModel(key = "admin-quizzes", factory = vmFactory { QuizListViewModel(repo) })
    QuizListScreen(vm, adminMode = true, onPlay = {}, onEdit = onEdit)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(repo: Repository, quizId: Int, onBack: () -> Unit) {
    val vm: EditorViewModel = viewModel(key = "editor-$quizId", factory = vmFactory { EditorViewModel(repo, quizId) })
    val ui by vm.ui.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var dialogFor by remember { mutableStateOf<QuestionDto?>(null) }
    var showNewDialog by remember { mutableStateOf(false) }
    var questionToDelete by remember { mutableStateOf<QuestionDto?>(null) }

    LaunchedEffect(ui.message) {
        ui.message?.let { snackbar.showSnackbar(it); vm.clearMessage() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (ui.quizId == 0) "Новий квіз" else "Редагування квізу") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") } },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            if (ui.loading || ui.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(ui.title, { v -> vm.update { it.copy(title = v) } }, label = { Text("Назва") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(ui.description, { v -> vm.update { it.copy(description = v) } }, label = { Text("Опис") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(ui.category, { v -> vm.update { it.copy(category = v) } }, label = { Text("Категорія (напр. IT)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        ChipRow {
                            listOf("easy", "medium", "hard").forEach { d ->
                                FilterChip(ui.difficulty == d, { vm.update { it.copy(difficulty = d) } }, label = { Text(difficultyLabel(d)) })
                            }
                        }
                        Button(onClick = vm::saveQuiz, enabled = !ui.busy, modifier = Modifier.fillMaxWidth()) {
                            Text(if (ui.quizId == 0) "Створити квіз" else "Зберегти зміни")
                        }
                    }
                }
                if (ui.quizId != 0) {
                    item {
                        Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Питання (${ui.questions.size})", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(onClick = { showNewDialog = true }) { Text("Додати питання") }
                        }
                    }
                    items(ui.questions, key = { it.id }) { q ->
                        Card(Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(q.questionText, style = MaterialTheme.typography.titleSmall)
                                    Text("Правильна: ${"ABCD"[q.correctOption ?: 0]} • ${q.points} балів", style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { dialogFor = q }) { Icon(Icons.Filled.Edit, "Редагувати") }
                                IconButton(onClick = { questionToDelete = q }) { Icon(Icons.Filled.Delete, "Видалити") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewDialog || dialogFor != null) {
        QuestionDialog(
            initial = dialogFor,
            onDismiss = { showNewDialog = false; dialogFor = null },
            onSave = { input ->
                vm.saveQuestion(dialogFor?.id, input)
                showNewDialog = false; dialogFor = null
            },
        )
    }
    questionToDelete?.let { q ->
        AlertDialog(
            onDismissRequest = { questionToDelete = null },
            title = { Text("Видалити питання?") },
            text = { Text(q.questionText) },
            confirmButton = { TextButton(onClick = { vm.deleteQuestion(q.id); questionToDelete = null }) { Text("Видалити") } },
            dismissButton = { TextButton(onClick = { questionToDelete = null }) { Text("Скасувати") } },
        )
    }
}

@Composable
private fun QuestionDialog(initial: QuestionDto?, onDismiss: () -> Unit, onSave: (QuestionInput) -> Unit) {
    var text by remember { mutableStateOf(initial?.questionText ?: "") }
    val options = remember { mutableStateOf(initial?.options ?: List(4) { "" }) }
    var correct by remember { mutableStateOf(initial?.correctOption ?: 0) }
    var points by remember { mutableStateOf((initial?.points ?: 10).toString()) }

    val valid = text.isNotBlank() && options.value.all { it.isNotBlank() } && (points.toIntOrNull() ?: 0) > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Нове питання" else "Редагування питання") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(text, { text = it }, label = { Text("Текст питання") }, modifier = Modifier.fillMaxWidth())
                options.value.forEachIndexed { i, value ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = correct == i, onClick = { correct = i })
                        OutlinedTextField(
                            value, { v -> options.value = options.value.toMutableList().also { it[i] = v } },
                            label = { Text("Варіант ${"ABCD"[i]}") }, singleLine = true, modifier = Modifier.weight(1f),
                        )
                    }
                }
                Text("Радіо-кнопка зліва позначає правильну відповідь", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(points, { points = it.filter(Char::isDigit) }, label = { Text("Бали") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                val o = options.value.map { it.trim() }
                onSave(QuestionInput(text.trim(), o[0], o[1], o[2], o[3], correct, points.toInt()))
            }) { Text("Зберегти") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Скасувати") } },
    )
}
