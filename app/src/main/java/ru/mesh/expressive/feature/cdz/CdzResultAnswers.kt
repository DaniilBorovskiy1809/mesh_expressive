package ru.mesh.expressive.feature.cdz

import org.json.JSONArray
import org.json.JSONObject

/**
 * Чистый разбор ответов для экрана результата ЦДЗ.
 *
 * Сервер хранит ответ ученика и (если раскрывает) правильный ответ в разных
 * форматах для каждого типа задания. Эти функции возвращают только реальные
 * данные: пустые заглушки `{"ids":[]}` и `{"id":null}` отбрасываются, чтобы
 * экран не показывал выдуманный ответ.
 */

/** Все значения `answer/number`, `answer/string` и `answer/free`. */
fun textAnswers(answer: JSONObject?): List<String> {
    val result = linkedSetOf<String>()
    answer?.optJSONArray("string")?.let { array ->
        for (index in 0 until array.length()) {
            array.optString(index).trim().takeIf { it.isNotBlank() }?.let(result::add)
        }
    }
    answer?.optJSONArray("number")?.let { array ->
        for (index in 0 until array.length()) {
            array.optString(index).trim().takeIf { it.isNotBlank() }?.let(result::add)
        }
    }
    if (result.isEmpty()) {
        answer?.optString("number").orEmpty().trim()
            .takeIf { it.isNotBlank() }?.let(result::add)
        answer?.optString("string").orEmpty().trim()
            .takeIf { it.isNotBlank() }?.let(result::add)
    }
    return result.toList()
}

data class CdzGapPosition(
    val id: String,
    val textId: String,
    val position: Int,
)

data class CdzGapAnswer(
    val index: Int,
    val values: List<String>,
    val positionId: String = "",
    val textId: String = "",
    val position: Int = -1,
)

fun gapPositions(positions: JSONArray?): List<CdzGapPosition> {
    if (positions == null) return emptyList()
    return (0 until positions.length()).mapNotNull { index ->
        val position = positions.optJSONObject(index) ?: return@mapNotNull null
        val id = position.optString("position_id").trim()
        if (id.isBlank()) {
            null
        } else {
            CdzGapPosition(
                id = id,
                textId = position.optString("text_id").trim(),
                position = position.optInt("position", -1),
            )
        }
    }
}

fun gapPositions(answer: JSONObject?): List<CdzGapPosition> =
    gapPositions(answer?.optJSONArray("text_position"))

/**
 * Ответы `answer/gap/text/input` в порядке пропусков из `answer.text_position`.
 *
 * `text_input_answer[]` приходит в произвольном порядке, поэтому показывать его
 * как есть нельзя: иначе ответы ученика и правильные ответы перепутаны.
 */
fun gapAnswers(answer: JSONObject?, positions: JSONArray?): List<CdzGapAnswer> {
    val items = answer?.optJSONArray("text_input_answer") ?: return emptyList()
    val ordered = gapPositions(positions)
    val order = ordered.withIndex().associate { (index, position) -> position.id to index }

    val grouped = linkedMapOf<String, LinkedHashSet<String>>()
    val extra = linkedMapOf<String, LinkedHashSet<String>>()
    for (index in 0 until items.length()) {
        val item = items.optJSONObject(index) ?: continue
        val positionId = item.optString("position_id").trim()
        val strings = item.optJSONArray("input_strings") ?: continue
        val key = positionId.ifBlank { "item-$index" }
        val target = if (order.isEmpty() || order.containsKey(positionId)) grouped else extra
        for (stringIndex in 0 until strings.length()) {
            val value = strings.optString(stringIndex).trim()
            if (value.isNotBlank()) target.getOrPut(key) { linkedSetOf() }.add(value)
        }
    }

    if (order.isEmpty()) {
        return grouped.values.mapIndexed { index, values ->
            CdzGapAnswer(index = index, values = values.toList())
        }
    }

    val result = mutableListOf<CdzGapAnswer>()
    order.forEach { (positionId, index) ->
        val position = ordered[index]
        result += CdzGapAnswer(
            index = index,
            values = grouped[positionId]?.toList().orEmpty(),
            positionId = positionId,
            textId = position.textId,
            position = position.position,
        )
    }
    var nextIndex = order.size
    extra.values.forEach { values ->
        result += CdzGapAnswer(index = nextIndex++, values = values.toList())
    }
    return result
}

data class CdzImagePosition(
    val id: String,
    val number: Int,
)

fun imageGapPositions(answer: JSONObject): List<CdzImagePosition> {
    val positions = answer.optJSONArray("image_gaps_positions") ?: return emptyList()
    return (0 until positions.length()).mapNotNull { index ->
        val position = positions.optJSONObject(index) ?: return@mapNotNull null
        val id = position.optString("position_id").trim()
        if (id.isBlank()) null else CdzImagePosition(id = id, number = index + 1)
    }
}

fun imageGapSelection(
    answer: JSONObject?,
    positions: List<CdzImagePosition>,
): List<Int> {
    val ids = answer?.optJSONArray("position_ids") ?: return emptyList()
    val byId = positions.associate { it.id to it.number }
    return (0 until ids.length())
        .mapNotNull { index -> byId[ids.optString(index).trim()] }
        .distinct()
        .sorted()
}

/**
 * Правильный ответ из фидбека или из `answer`.
 *
 * `hideCorrectAnswer` уважается. Возвращается только объект с реальными
 * данными: заглушки `{"id":null}` и `{"ids":[]}` не считаются ответом.
 */
fun visibleCorrectAnswer(answer: JSONObject, feedback: JSONObject?): JSONObject? {
    if (feedback?.optBoolean("hideCorrectAnswer", false) == true ||
        feedback?.optBoolean("hide_correct_answer", false) == true
    ) {
        return null
    }
    val candidates = listOf(
        feedback?.optJSONObject("correct_answer"),
        feedback?.optJSONObject("correctAnswer"),
        feedback?.optJSONObject("right_answer"),
        feedback?.optJSONObject("answer"),
        answer.optJSONObject("reference_right_answer"),
        answer.optJSONObject("right_answer"),
        answer.optJSONObject("correct_answer"),
        answer.optJSONObject("correctAnswer"),
    )
    return candidates.firstOrNull { hasVisibleAnswer(it) }
}

/** Строковые значения для неизвестного типа ответа. */
fun resultTextValues(answer: JSONObject?): List<String> {
    if (answer == null) return emptyList()
    val result = linkedSetOf<String>()

    fun walk(value: Any?, emit: Boolean) {
        when (value) {
            is String -> if (emit) {
                value.trim().takeIf { it.isNotBlank() }?.let(result::add)
            }
            is Number -> if (emit) result.add(value.toString())
            is JSONArray -> for (index in 0 until value.length()) {
                walk(value.opt(index), emit)
            }
            is JSONObject -> value.keys().forEach { key ->
                if (key == "id" || key.endsWith("_id") || key.endsWith("_ids") ||
                    key == "ids" || key == "ids_order" || key == "@answer_type"
                ) {
                    return@forEach
                }
                walk(value.opt(key), emit || key in resultTextKeys)
            }
        }
    }

    walk(answer, emit = false)
    return result.sorted()
}

private val resultTextKeys = setOf("text", "string", "number", "value", "answer", "description", "caption")
