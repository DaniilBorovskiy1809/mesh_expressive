package ru.mesh.expressive.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.mesh.expressive.data.model.MarkHistoryItemDTO
import ru.mesh.expressive.data.model.SimpleMarkDTO
import ru.mesh.expressive.ui.theme.ExpressiveSheetCardShape
import ru.mesh.expressive.ui.theme.PillShape
import ru.mesh.expressive.util.DateUtils

internal data class MarkHistoryChange(
    val label: String,
    val before: String,
    val after: String
)

private fun markSnapshotLabel(snapshot: SimpleMarkDTO?): String {
    if (snapshot == null) return "—"
    val raw = snapshot.value?.trim().orEmpty()
    return when {
        raw == "." -> "• Точка"
        raw.isNotBlank() -> raw
        snapshot.isPoint == true -> "• Точка"
        else -> "—"
    }
}

/**
 * Хронологическая цепочка оценок из MESHFOSS: старые значения идут серыми,
 * последнее — актуальное. Подряд идущие дубли убираем.
 */
internal fun markHistoryChain(
    history: List<MarkHistoryItemDTO>?,
    currentValue: String?
): List<String> {
    val values = mutableListOf<String>()
    fun add(value: String?) {
        val label = value?.trim().orEmpty()
        if (label.isNotBlank() && label != "—" && values.lastOrNull() != label) {
            values += label
        }
    }
    history.orEmpty()
        .sortedBy { it.changeDate ?: it.date ?: "" }
        .forEach { entry ->
            add(markSnapshotLabel(entry.before))
            add(markSnapshotLabel(entry.after))
        }
    add(
        when (currentValue?.trim()) {
            ".", "•" -> "• Точка"
            else -> currentValue
        }
    )
    return values
}

internal fun markHistoryChanges(entry: MarkHistoryItemDTO): List<MarkHistoryChange> {
    val before = entry.before ?: return emptyList()
    val after = entry.after ?: return emptyList()
    val changes = mutableListOf<MarkHistoryChange>()

    val beforeValue = markSnapshotLabel(before)
    val afterValue = markSnapshotLabel(after)
    if (beforeValue != "—" || afterValue != "—") {
        changes += MarkHistoryChange("Оценка", beforeValue, afterValue)
    }
    if (before.weight != after.weight) {
        changes += MarkHistoryChange(
            "Вес",
            before.weight?.let { "×$it" } ?: "—",
            after.weight?.let { "×$it" } ?: "—"
        )
    }
    if (!before.controlFormName.equals(after.controlFormName, ignoreCase = true)) {
        changes += MarkHistoryChange(
            "Форма",
            before.controlFormName?.takeIf { it.isNotBlank() } ?: "—",
            after.controlFormName?.takeIf { it.isNotBlank() } ?: "—"
        )
    }
    if (before.commentExists != after.commentExists) {
        changes += MarkHistoryChange(
            "Комментарий",
            yesNo(before.commentExists),
            yesNo(after.commentExists)
        )
    }
    if (before.isPoint != after.isPoint) {
        changes += MarkHistoryChange(
            "Точка",
            yesNo(before.isPoint),
            yesNo(after.isPoint)
        )
    }
    if (before.isExam != after.isExam) {
        changes += MarkHistoryChange(
            "Экзамен",
            yesNo(before.isExam),
            yesNo(after.isExam)
        )
    }
    return changes
}

private fun yesNo(value: Boolean?): String = when (value) {
    true -> "Да"
    false -> "Нет"
    null -> "—"
}

@Composable
fun ExpressiveMarkHistoryCard(
    history: List<MarkHistoryItemDTO>?,
    currentValue: String?
) {
    val entries = remember(history) {
        history.orEmpty().sortedBy { it.changeDate ?: it.date ?: "" }
    }
    if (entries.isEmpty()) return

    val chain = remember(entries, currentValue) {
        markHistoryChain(entries, currentValue)
    }

    Surface(
        shape = ExpressiveSheetCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = "История оценок",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (chain.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    chain.forEachIndexed { index, value ->
                        if (index > 0) {
                            Text(
                                text = "→",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val isCurrent = index == chain.lastIndex
                        Surface(
                            shape = PillShape,
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            }
                        ) {
                            Text(
                                text = value,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isCurrent) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            entries.forEachIndexed { index, entry ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 9.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                }
                val time = DateUtils.formatRelativeDateTime(entry.changeDate ?: entry.date)
                if (time.isNotBlank()) {
                    Text(
                        text = time,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                val changes = markHistoryChanges(entry)
                if (changes.isEmpty()) {
                    Text(
                        text = "Оценка обновлена",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    changes.forEach { change ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = change.label,
                                modifier = Modifier.width(100.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = change.before,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = " → ",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = change.after,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}
