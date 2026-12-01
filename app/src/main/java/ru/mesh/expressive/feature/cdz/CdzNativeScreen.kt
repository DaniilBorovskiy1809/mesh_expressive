@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ru.mesh.expressive.feature.cdz

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.mesh.expressive.data.repository.CdzSolveClient
import ru.mesh.expressive.ui.components.ExpressiveIconButton
import ru.mesh.expressive.ui.components.M3CircularWavyLoader
import ru.mesh.expressive.ui.components.M3WavyProgressIndicator
import ru.mesh.expressive.ui.theme.ExpressiveCardShape
import ru.mesh.expressive.ui.theme.ExpressiveHeroShape
import ru.mesh.expressive.ui.theme.PillShape

/**
 * Нативное окно ЦДЗ (порт MESHFOSS `CdzNativeScreen`) на Compose expressive.
 *
 * Экран не содержит сетевой логики: он рисует [CdzSolveViewModel] и вызывает
 * её команды. Так UI остаётся модульным, а прохождение попытки можно менять
 * независимо от вёрстки.
 */
@Composable
fun CdzNativeScreen(
    viewModel: CdzSolveViewModel,
    onClose: () -> Unit,
    onOpenResult: (String) -> Unit,
    onOpenInBrowser: (() -> Unit)? = null,
) {
    val snackbar = remember { SnackbarHostState() }
    var confirmFinish by remember { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }
    var confirmStart by remember { mutableStateOf(false) }

    fun resultUrl(attemptId: Long) =
        "${CdzSolveClient.BASE}/exam/challenge/${viewModel.challengeCode}/attempt/$attemptId"

    LaunchedEffect(viewModel.message) {
        val text = viewModel.message ?: return@LaunchedEffect
        snackbar.showSnackbar(text)
        viewModel.consumeMessage()
    }

    fun requestClose() {
        if (viewModel.phase == CdzPhase.Game && viewModel.hasUnsaved) {
            confirmLeave = true
        } else {
            onClose()
        }
    }

    BackHandler { requestClose() }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "ЦДЗ",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = when (viewModel.phase) {
                                CdzPhase.Loading -> "Подготовка"
                                CdzPhase.Choice -> "Попытка"
                                CdzPhase.Game ->
                                    "Задание ${viewModel.current + 1} из ${viewModel.total}"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                },
                navigationIcon = {
                    ExpressiveIconButton(
                        tooltipText = "Закрыть",
                        onClick = ::requestClose,
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
                    }
                },
                actions = {
                    if (viewModel.phase != CdzPhase.Loading) {
                        ExpressiveIconButton(
                            tooltipText = "История попыток",
                            onClick = viewModel::showHistory,
                        ) {
                            Icon(
                                Icons.Rounded.History,
                                contentDescription = "История попыток",
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (viewModel.phase == CdzPhase.Game) {
                GameActions(
                    busy = viewModel.busy,
                    canPrev = viewModel.current > 0,
                    canNext = viewModel.current < viewModel.total - 1,
                    onPrev = { viewModel.selectTask(viewModel.current - 1) },
                    onNext = { viewModel.selectTask(viewModel.current + 1) },
                    onSave = viewModel::saveCurrent,
                )
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            AnimatedContent(
                targetState = viewModel.phase,
                transitionSpec = { cdzPhaseTransition() },
                label = "cdzPhase",
                modifier = Modifier.fillMaxSize(),
            ) { phase ->
                when (phase) {
                    CdzPhase.Loading -> LoadingPanel(
                        error = viewModel.error,
                        onRetry = viewModel::openChallenge,
                        onOpenInBrowser = onOpenInBrowser,
                    )
                    CdzPhase.Choice -> ChoicePanel(
                        viewModel = viewModel,
                        onContinue = viewModel::beginAttempt,
                        onStart = { confirmStart = true },
                        onHistory = viewModel::showHistory,
                    )
                    CdzPhase.Game -> GamePanel(
                        viewModel = viewModel,
                        onFinish = { confirmFinish = true },
                    )
                }
            }
        }
    }

    if (confirmStart) {
        AlertDialog(
            onDismissRequest = { confirmStart = false },
            shape = ExpressiveHeroShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Начать попытку") },
            text = {
                Text(
                    if (viewModel.attemptCount > 0) {
                        "У вас уже было попыток: ${viewModel.attemptCount}. " +
                            "Новая начнётся сразу после подтверждения."
                    } else {
                        "Попытка начнётся сразу после подтверждения. " +
                            "Черновики не отправляются автоматически."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmStart = false
                    viewModel.beginAttempt()
                }) { Text("Начать") }
            },
            dismissButton = {
                TextButton(onClick = { confirmStart = false }) { Text("Отмена") }
            },
        )
    }

    if (confirmFinish) {
        val done = viewModel.solvedCount
        val total = viewModel.total
        val text = buildString {
            append("Сохранено и решено: $done из $total.")
            if (done < total) {
                append("\n\n")
                append("Не всё решено ($done из $total). После завершения изменить ответы нельзя.")
            }
            if (viewModel.hasUnsaved) {
                append("\n\n")
                append("Есть несохранённые ответы.")
            }
        }
        AlertDialog(
            onDismissRequest = { confirmFinish = false },
            shape = ExpressiveHeroShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Завершить попытку?") },
            text = { Text(text) },
            confirmButton = {
                TextButton(onClick = {
                    confirmFinish = false
                    viewModel.finishAttempt()
                }) { Text("Завершить") }
            },
            dismissButton = {
                TextButton(onClick = { confirmFinish = false }) { Text("Отмена") }
            },
        )
    }

    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            shape = ExpressiveHeroShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Выйти из задания?") },
            text = {
                Text("Есть несохранённые ответы. Они останутся только в черновике на устройстве.")
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmLeave = false
                    onClose()
                }) { Text("Выйти") }
            },
            dismissButton = {
                TextButton(onClick = { confirmLeave = false }) { Text("Отмена") }
            },
        )
    }

    viewModel.result?.let { result ->
        AlertDialog(
            onDismissRequest = {
                viewModel.dismissResult()
                onClose()
            },
            shape = ExpressiveHeroShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Попытка завершена") },
            text = {
                Text(
                    if (result.score >= 0 && result.max >= 0) {
                        "Результат: ${result.score} из ${result.max}."
                    } else {
                        "Ответы отправлены на проверку."
                    }
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (viewModel.attemptId > 0L) {
                        TextButton(onClick = {
                            val attempt = viewModel.attemptId
                            viewModel.dismissResult()
                            onOpenResult(resultUrl(attempt))
                            onClose()
                        }) { Text("Результат") }
                    }
                    TextButton(onClick = {
                        viewModel.dismissResult()
                        onClose()
                    }) { Text("Закрыть") }
                }
            },
        )
    }

    if (viewModel.historyVisible) {
        AlertDialog(
            onDismissRequest = viewModel::dismissHistory,
            shape = ExpressiveHeroShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("История попыток") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (viewModel.historyLoading) {
                        M3CircularWavyLoader(size = 24.dp)
                    }
                    val error = viewModel.historyError
                    when {
                        error != null && viewModel.historyAttempts.isEmpty() -> {
                            Text(error, color = MaterialTheme.colorScheme.error)
                        }
                        viewModel.historyAttempts.isEmpty() && !viewModel.historyLoading -> {
                            Text("Завершённых попыток пока нет.")
                        }
                        else -> {
                            viewModel.historyAttempts.forEach { entry ->
                                HistoryRow(
                                    entry = entry,
                                    onClick = {
                                        viewModel.dismissHistory()
                                        onOpenResult(resultUrl(entry.attemptId))
                                        onClose()
                                    },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::dismissHistory) {
                    Text("Закрыть")
                }
            },
        )
    }
}

@Composable
private fun CdzCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = ExpressiveCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
    ) {
        content()
    }
}

@Composable
private fun HistoryRow(
    entry: CdzHistoryEntry,
    onClick: () -> Unit,
) {
    val number = entry.number.takeIf { it > 0 }?.toString() ?: "?"
    val date = entry.startedAt.take(16).replace('T', ' ')
    val got = if (entry.score >= 0) historyScore(entry.score) else "—"
    val max = if (entry.maxScore >= 0) historyScore(entry.maxScore) else "—"
    Surface(
        onClick = onClick,
        shape = ExpressiveCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = number,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$got / $max",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = date,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun historyScore(value: Double): String =
    if (value.isFinite() && value % 1.0 == 0.0) value.toInt().toString() else value.toString()

@Composable
private fun LoadingPanel(
    error: String?,
    onRetry: () -> Unit,
    onOpenInBrowser: (() -> Unit)?,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ExpressiveHeroShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 2.dp,
        ) {
            Column(
                modifier = Modifier.padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (error == null) {
                    M3CircularWavyLoader(size = 56.dp)
                    Text(
                        text = "Готовим задание",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Проверяем попытки на сервере…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    Text(
                        text = "Не удалось открыть",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                    Button(
                        onClick = onRetry,
                        shape = PillShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Text("Повторить", fontWeight = FontWeight.SemiBold)
                    }
                    if (onOpenInBrowser != null) {
                        FilledTonalButton(
                            onClick = onOpenInBrowser,
                            shape = PillShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                        ) {
                            Text("Встроенный браузер", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChoicePanel(
    viewModel: CdzSolveViewModel,
    onContinue: () -> Unit,
    onStart: () -> Unit,
    onHistory: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ExpressiveHeroShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 2.dp,
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Assignment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Попытка ЦДЗ",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Цифровое домашнее задание",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatPill(label = "Попыток", value = viewModel.attemptCount.toString())
                    StatPill(
                        label = "Статус",
                        value = if (viewModel.lastAttemptId != null) "есть" else "нет",
                    )
                }
                Text(
                    text = "Продолжите начатую попытку или начните новую. " +
                        "Черновик хранится на устройстве и не отправляется сам.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (viewModel.lastAttemptId != null) {
                    Button(
                        onClick = onContinue,
                        enabled = !viewModel.busy,
                        shape = PillShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Text(
                            "Продолжить последнюю попытку",
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                FilledTonalButton(
                    onClick = onStart,
                    enabled = !viewModel.busy,
                    shape = PillShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text(
                        if (viewModel.attemptCount > 0) {
                            "Начать новую попытку"
                        } else {
                            "Начать попытку"
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                OutlinedButton(
                    onClick = onHistory,
                    enabled = !viewModel.busy,
                    shape = PillShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Icon(
                        Icons.Rounded.History,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("История попыток")
                }
                if (viewModel.busy) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        M3CircularWavyLoader(size = 22.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Проверяем попытки на сервере…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        viewModel.error?.let { error ->
            CdzCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = viewModel::openChallenge) {
                        Text("Повторить")
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Surface(
        shape = PillShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Text(
                value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun GamePanel(
    viewModel: CdzSolveViewModel,
    onFinish: () -> Unit,
) {
    val listState = rememberLazyListState()
    val scrollState = rememberScrollState()
    LaunchedEffect(viewModel.current, viewModel.total) {
        if (viewModel.total > 0) {
            listState.animateScrollToItem(viewModel.current.coerceIn(0, viewModel.total - 1))
        }
    }
    LaunchedEffect(viewModel.current) {
        // При смене задания возвращаемся к началу вопроса, иначе свайп
        // оставляет пользователя в середине предыдущего текста.
        scrollState.scrollTo(0)
    }
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LazyRow(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(viewModel.tasks) { index, taskItem ->
                        TaskNumberChip(
                            number = index + 1,
                            current = index == viewModel.current,
                            done = viewModel.isDone(taskItem.id),
                            answered = viewModel.isAnswered(taskItem.id),
                            onClick = { viewModel.selectTask(index) },
                        )
                    }
                }
                FinishButton(onClick = onFinish)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                M3WavyProgressIndicator(
                    progress = if (viewModel.total > 0) {
                        viewModel.solvedCount.toFloat() / viewModel.total
                    } else {
                        0f
                    },
                    modifier = Modifier.weight(1f),
                    strokeWidth = 3.dp,
                )
                Text(
                    text = "${viewModel.solvedCount}/${viewModel.total}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (viewModel.hasUnsaved) {
                Text(
                    text = "Есть несохранённые ответы",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .swipeCdzTasks(
                    onPrev = {
                        if (viewModel.current > 0) {
                            viewModel.selectTask(viewModel.current - 1)
                        }
                    },
                    onNext = {
                        if (viewModel.current < viewModel.total - 1) {
                            viewModel.selectTask(viewModel.current + 1)
                        }
                    },
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AnimatedContent(
                targetState = viewModel.current,
                transitionSpec = {
                    cdzTaskTransition(if (targetState >= initialState) 1 else -1)
                },
                label = "cdzTask",
                modifier = Modifier.fillMaxWidth(),
            ) { index ->
                val task = viewModel.tasks.getOrNull(index)
                if (task == null) {
                    Text("Ошибка", color = MaterialTheme.colorScheme.error)
                } else {
                    val answer = viewModel.answerOf(task.id)
                    val inline = isInlineChoice(task.type)
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        CdzCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (inline) {
                                    CdzInlineChoiceContent(
                                        task = task,
                                        answer = answer,
                                        onChanged = { next ->
                                            viewModel.updateAnswer(task.id, next)
                                        },
                                    )
                                } else {
                                    CdzQuestionContent(task.question)
                                }
                            }
                        }
                        if (!inline) {
                            CdzCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        text = "Ваш ответ",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    CdzAnswerContent(
                                        task = task,
                                        answer = answer,
                                        onChanged = { next ->
                                            viewModel.updateAnswer(task.id, next)
                                        },
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskNumberChip(
    number: Int,
    current: Boolean,
    done: Boolean,
    answered: Boolean,
    onClick: () -> Unit,
) {
    val container by animateColorAsState(
        targetValue = when {
            current -> MaterialTheme.colorScheme.primary
            done -> MaterialTheme.colorScheme.primaryContainer
            answered -> MaterialTheme.colorScheme.tertiaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = tween(220),
        label = "taskChipContainer",
    )
    val content by animateColorAsState(
        targetValue = when {
            current -> MaterialTheme.colorScheme.onPrimary
            done -> MaterialTheme.colorScheme.onPrimaryContainer
            answered -> MaterialTheme.colorScheme.onTertiaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(220),
        label = "taskChipContent",
    )
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = container,
        contentColor = content,
        border = if (current) BorderStroke(2.dp, MaterialTheme.colorScheme.onPrimary) else null,
        modifier = Modifier.size(42.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = number.toString(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun GameActions(
    busy: Boolean,
    canPrev: Boolean,
    canNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSave: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 3.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedVisibility(visible = canPrev) {
                NavArrow(
                    icon = Icons.Rounded.ArrowBack,
                    description = "Предыдущее задание",
                    onClick = onPrev,
                )
            }
            Button(
                onClick = onSave,
                enabled = !busy,
                shape = PillShape,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
            ) {
                Text(
                    text = "Сохранить ответ",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            AnimatedVisibility(visible = canNext) {
                NavArrow(
                    icon = Icons.Rounded.ArrowForward,
                    description = "Следующее задание",
                    onClick = onNext,
                )
            }
        }
    }
}

@Composable
private fun NavArrow(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .size(52.dp)
            .semantics { contentDescription = description },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null)
        }
    }
}

@Composable
private fun FinishButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.error,
        contentColor = MaterialTheme.colorScheme.onError,
        modifier = Modifier
            .size(48.dp)
            .semantics { contentDescription = "Завершить" },
    ) {
        Box(contentAlignment = Alignment.Center) {
            ExitIcon()
        }
    }
}

/** Минималистичная иконка выхода: дверь и стрелка наружу. */
@Composable
private fun ExitIcon() {
    val color = MaterialTheme.colorScheme.onError
    Canvas(modifier = Modifier.size(22.dp)) {
        val stroke = 2.dp.toPx()
        val w = size.width
        val h = size.height
        drawLine(
            color = color,
            start = Offset(w * 0.18f, h * 0.14f),
            end = Offset(w * 0.18f, h * 0.86f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.18f, h * 0.14f),
            end = Offset(w * 0.52f, h * 0.14f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.18f, h * 0.86f),
            end = Offset(w * 0.52f, h * 0.86f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.44f, h * 0.50f),
            end = Offset(w * 0.86f, h * 0.50f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.68f, h * 0.31f),
            end = Offset(w * 0.86f, h * 0.50f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.68f, h * 0.69f),
            end = Offset(w * 0.86f, h * 0.50f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}