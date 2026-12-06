package ru.mesh.expressive.feature.cdz

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.json.JSONObject

/**
 * Верхний блок условия для `answer/gap/text/input`:
 * отображает текст задания с пронумерованными пилюлями-пропусками (и текущим введённым текстом).
 */
@Composable
fun CdzGapTextQuestionContent(
    task: CdzTask,
    answer: JSONObject,
    modifier: Modifier = Modifier,
) {
    val gaps = remember(task.answer) { parseGapTextInputs(task.answer) }
    if (gaps.isEmpty()) {
        CdzQuestionContent(task.question, modifier)
        return
    }

    val entered = remember(answer) { gapTextInputSelections(answer) }
    val gapsByText = remember(gaps) { gaps.groupBy { it.textId } }
    val numberByPositionId = remember(gaps) {
        gaps.mapIndexed { idx, g -> g.positionId to (idx + 1) }.toMap()
    }
    val targetIndex = remember(task.question, gaps) {
        val textId = gaps.firstOrNull()?.textId.orEmpty()
        var found = -1
        for (i in 0 until task.question.length()) {
            val b = task.question.optJSONObject(i) ?: continue
            if (textId.isNotBlank() && b.optString("text_id") == textId) {
                found = i
                break
            }
            if (found < 0 && b.optString("text").isNotBlank()) {
                found = i
            }
        }
        found
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        for (index in 0 until task.question.length()) {
            val block = task.question.optJSONObject(index) ?: continue
            val blockGaps = gapsByText[block.optString("text_id")].orEmpty()
            when {
                blockGaps.isNotEmpty() -> {
                    CdzGapTextBlock(
                        block = block,
                        gaps = blockGaps,
                        numberByPositionId = numberByPositionId,
                        entered = entered,
                    )
                }
                index == targetIndex -> {
                    CdzGapTextBlock(
                        block = block,
                        gaps = gaps,
                        numberByPositionId = numberByPositionId,
                        entered = entered,
                    )
                }
                else -> CdzQuestionBlock(block)
            }
        }
    }
}

@Composable
private fun CdzGapTextBlock(
    block: JSONObject,
    gaps: List<CdzGapInput>,
    numberByPositionId: Map<String, Int>,
    entered: Map<String, String>,
) {
    val text = block.optString("text")
    val sortedGaps = remember(gaps) { gaps.sortedBy { it.position } }
    val blockStarts = remember(text, sortedGaps) {
        inlineTextBlockStarts(text.length, sortedGaps.map { it.position })
    }
    val spans = remember(block, blockStarts) {
        parseTextSpans(text, block.optJSONArray("text_styles"), blockStarts)
    }
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelMedium

    val placeholders = sortedGaps.mapIndexed { idx, gap ->
        val num = numberByPositionId[gap.positionId] ?: (idx + 1)
        val typed = entered[gap.positionId].orEmpty()
        val label = if (typed.isNotBlank()) "$num: $typed" else "[$num]"
        CdzInlinePlaceholder(
            position = gap.position,
            id = "gap_input_${gap.positionId}_$idx",
            alternateText = label,
        )
    }

    val inlineContent = sortedGaps.mapIndexed { idx, gap ->
        val num = numberByPositionId[gap.positionId] ?: (idx + 1)
        val typed = entered[gap.positionId].orEmpty()
        val label = if (typed.isNotBlank()) "$num: $typed" else "[$num]"
        val widthPx = measurer.measure(
            text = AnnotatedString(label),
            style = labelStyle.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            softWrap = false,
        ).size.width
        val minWidthPx = with(density) { 44.dp.toPx() }
        val maxWidthPx = with(density) { 240.dp.toPx() }
        val chromePx = with(density) { 22.dp.toPx() }
        val widthSp = with(density) {
            (widthPx + chromePx).coerceIn(minWidthPx, maxWidthPx).toSp()
        }

        placeholders[idx].id to InlineTextContent(
            placeholder = Placeholder(
                width = widthSp,
                height = 1.65.em,
                placeholderVerticalAlign = PlaceholderVerticalAlign.Center,
            )
        ) {
            val filled = typed.isNotBlank()
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (filled) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 2.dp, vertical = 1.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                    Text(
                        text = label,
                        style = labelStyle,
                        fontWeight = FontWeight.SemiBold,
                        color = if (filled) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }.toMap()

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        CdzRichText(
            text = text,
            spans = spans,
            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp),
            color = MaterialTheme.colorScheme.onSurface,
            inlineContent = inlineContent,
            placeholders = placeholders,
            modifier = Modifier.padding(16.dp),
        )
    }
}

/**
 * Нижний блок ввода ответов для `answer/gap/text/input`.
 */
@Composable
fun CdzGapTextInputFields(
    task: CdzTask,
    answer: JSONObject,
    onChanged: (JSONObject) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gaps = remember(task.answer) { parseGapTextInputs(task.answer) }
    if (gaps.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Пропуски для ввода не найдены.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(14.dp),
            )
        }
        return
    }

    var values by remember(task.id) { mutableStateOf(gapTextInputSelections(answer)) }
    LaunchedEffect(answer) {
        val next = gapTextInputSelections(answer)
        if (next != values) values = next
    }

    fun emit(next: Map<String, String>) {
        val entries = gaps.mapNotNull { gap ->
            val v = next[gap.positionId]?.trim().orEmpty()
            if (v.isBlank()) null else Triple(gap.textId, gap.positionId, v)
        }
        onChanged(gapTextInputAnswer(entries))
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        gaps.forEachIndexed { idx, gap ->
            val currentVal = values[gap.positionId].orEmpty()
            OutlinedTextField(
                value = currentVal,
                onValueChange = { typed ->
                    val next = LinkedHashMap(values)
                    if (typed.isBlank()) next.remove(gap.positionId) else next[gap.positionId] = typed
                    values = next
                    emit(next)
                },
                label = { Text("Пропуск ${idx + 1}") },
                placeholder = { Text("Введите буквы или слово") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
