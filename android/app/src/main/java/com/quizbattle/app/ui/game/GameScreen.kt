package com.quizbattle.app.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.quizbattle.app.data.Repository
import com.quizbattle.app.ui.CenterLoading
import com.quizbattle.app.ui.ErrorWithRetry
import com.quizbattle.app.ui.vmFactory

private val Green = Color(0xFF2E9E5B)
private val Red = Color(0xFFD64545)

@Composable
fun GameScreen(repo: Repository, quizId: Int, onExit: () -> Unit) {
    val vm: GameViewModel = viewModel(key = "game-$quizId", factory = vmFactory { GameViewModel(repo, quizId) })
    val ui by vm.ui.collectAsState()

    when {
        ui.loading -> CenterLoading()
        ui.quiz == null -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            ErrorWithRetry(ui.error ?: "Помилка", onRetry = vm::load)
            OutlinedButton(onClick = onExit) { Text("Назад") }
        }
        ui.result != null -> ResultView(ui.result!!, onExit)
        ui.finished -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            if (ui.submitError != null) {
                ErrorWithRetry(ui.submitError!!, onRetry = vm::submit)
            } else {
                CenterLoading()
            }
        }
        else -> QuestionView(ui, vm)
    }
}

@Composable
private fun QuestionView(ui: GameUi, vm: GameViewModel) {
    val quiz = ui.quiz!!
    val question = quiz.questions[ui.index]
    val answered = ui.selected != null

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Питання ${ui.index + 1} / ${quiz.questions.size}", style = MaterialTheme.typography.titleSmall)
            Text("Бали: ${ui.score}", style = MaterialTheme.typography.titleSmall)
        }
        LinearProgressIndicator(progress = { ui.timeLeft / QUESTION_SECONDS.toFloat() }, modifier = Modifier.fillMaxWidth())
        Text("⏱ ${ui.timeLeft} с  •  ${question.points} балів за питання", style = MaterialTheme.typography.bodySmall)

        Card(Modifier.fillMaxWidth()) {
            Text(question.questionText, Modifier.padding(16.dp), style = MaterialTheme.typography.titleLarge)
        }

        question.options.forEachIndexed { i, text ->
            val container = when {
                !answered -> MaterialTheme.colorScheme.surfaceVariant
                ui.correctOption == i -> Green
                ui.selected == i -> Red
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
            val content = if (answered && (ui.correctOption == i || ui.selected == i) && ui.correctOption != null) Color.White
            else MaterialTheme.colorScheme.onSurfaceVariant
            Button(
                onClick = { vm.answer(i) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
            ) {
                Text("${"ABCD"[i]}.  $text", Modifier.fillMaxWidth().padding(vertical = 6.dp), textAlign = TextAlign.Start)
            }
        }

        if (answered && ui.correctOption != null) {
            val isLast = ui.index + 1 == quiz.questions.size
            Button(onClick = vm::next, modifier = Modifier.fillMaxWidth()) { Text(if (isLast) "Завершити" else "Далі") }
        }
    }
}

@Composable
private fun ResultView(result: com.quizbattle.app.data.remote.SubmitResponse, onExit: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Квіз завершено!", style = MaterialTheme.typography.headlineMedium)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Бали за гру: +${result.scoreEarned}", style = MaterialTheme.typography.titleLarge)
                Text("Правильних відповідей: ${result.correctCount} з ${result.totalQuestions}")
                Text("Загальний рахунок: ${result.totalScore}")
                Text("Місце в рейтингу: #${result.rank}")
            }
        }
        Button(onClick = onExit, modifier = Modifier.fillMaxWidth()) { Text("До каталогу") }
    }
}
