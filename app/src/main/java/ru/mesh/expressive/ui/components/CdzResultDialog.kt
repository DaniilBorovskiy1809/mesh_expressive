package ru.mesh.expressive.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ru.mesh.expressive.data.repository.CdzResultTaskView
import ru.mesh.expressive.ui.viewmodel.CdzResultUiState
import ru.mesh.expressive.ui.viewmodel.MeshMainViewModel

/**
 * Полноэкранный read-only просмотр сохранённого результата ЦДЗ.
 * Никаких кнопок запуска/отправки/завершения попытки здесь нет.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CdzResultDialog(viewModel: MeshMainViewModel) {
    val state by viewModel.cdzResultState.collectAsState()
    if (!state.visible) return

    Dialog(
        onDismissRequest = { viewModel.closeCdzResult() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler { viewModel.closeCdzResult() }
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = state.title.ifBlank { "Результат ЦДЗ" },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        navigationIcon = {
                            ExpressiveIconButton(
                                tooltipText = "Закрыть",
                                onClick = { viewModel.closeCdzResult() }
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                            }
                        },
                        actions = {
                            if (!state.loading && state.error != null && state.url != null) {
                                ExpressiveIconButton(
                                    tooltipText = "Повторить",
                                    onClick = { viewModel.retryCdzResult() }
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Повторить")
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                }
            ) { padding ->
                CdzResultBody(
                    state = state,
                    onRetry = { viewModel.retryCdzResult() },
                    onClose = { viewModel.closeCdzResult() },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                )
            }
        }
    }
}

@Composable
private fun CdzResultBody(
    state: CdzResultUiState,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        when {
            state.loading -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator()
                    Text("Загружаем результат…", style = MaterialTheme.typography.bodyMedium)
                }
            }

            state.error != null -> {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = state.error.orEmpty(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (state.url != null) {
                            TextButton(onClick = onRetry) { Text("Повторить") }
                        }
                        TextButton(onClick = onClose) { Text("Закрыть") }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    state.info?.let { info ->
                        item { CdzSummaryCard(info) }
                    }
                    if (state.tasks.isEmpty()) {
                        item {
                            Text(
                                text = "В результате нет заданий.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    items(state.tasks, key = { it.number }) { task ->
                        CdzTaskCard(task)
                    }
                }
            }
        }
    }
}

@Composable
private fun CdzSummaryCard(info: ru.mesh.expressive.data.repository.CdzAttemptInfoView) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Итог попытки",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            info.scoreText?.let {
                Text(
                    text = "Баллы: $it",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            info.durationText?.let {
                Text("Время: $it", style = MaterialTheme.typography.bodyMedium)
            }
            info.completedAt?.let {
                Text("Завершено: $it", style = MaterialTheme.typography.bodyMedium)
            }
            info.attemptNum?.let {
                Text("Попытка: $it", style = MaterialTheme.typography.bodyMedium)
            }
            val counts = buildList {
                info.amountCorrect?.let { add("верно: $it") }
                info.amountPartiallyCorrect?.let { add("частично: $it") }
                info.amountWrong?.let { add("неверно: $it") }
                info.amountMissed?.let { add("без ответа: $it") }
                info.amountWaiting?.let { if (it > 0) add("на проверке: $it") }
            }
            if (counts.isNotEmpty()) {
                Text(
                    text = counts.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CdzTaskCard(task: CdzResultTaskView) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = task.number.toString(),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                task.scoreText?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                task.status?.let { rawStatus ->
                    statusLabel(rawStatus)?.let { label ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (task.questionText.isNotBlank()) {
                Text(
                    text = task.questionText,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            if (task.userAnswerText.isNotBlank()) {
                AnswerBlock("Ваш ответ", task.userAnswerText)
            }
            if (task.correctAnswerText.isNotBlank()) {
                AnswerBlock("Правильный ответ", task.correctAnswerText)
            }
            if (task.feedbackText.isNotBlank()) {
                AnswerBlock("Комментарий", task.feedbackText)
            }
        }
    }
}

@Composable
private fun AnswerBlock(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

private fun statusLabel(status: String): String? = when (status.lowercase()) {
    "correct", "right", "true" -> "Верно"
    "incorrect", "wrong", "false" -> "Неверно"
    "partially_correct", "partial" -> "Частично верно"
    "not_checked", "pending", "in_progress", "waiting" -> "На проверке"
    else -> null
}
