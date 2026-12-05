package ru.mesh.expressive.feature.cdz

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import ru.mesh.expressive.ui.theme.MeshExpressiveTheme

@Composable
private fun PreviewFrame(
    title: String,
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    MeshExpressiveTheme(darkTheme = darkTheme, accentId = "MONOCHROME") {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                content()
            }
        }
    }
}

private fun previewTask(
    id: Long,
    type: String,
    answerJson: JSONObject,
    questionJson: JSONArray = JSONArray(),
): CdzTask = CdzTask(
    id = id,
    group = 1,
    order = 1,
    type = type,
    question = questionJson,
    answer = answerJson,
    serverAnswer = null,
)

@Preview(name = "1. Single Choice (answer/single)", showBackground = true, widthDp = 380)
@Composable
fun CdzSingleChoicePreview() {
    val task = previewTask(
        id = 1L,
        type = "answer/single",
        answerJson = JSONObject().put(
            "options",
            JSONArray()
                .put(JSONObject().put("id", "o1").put("text", "Москва"))
                .put(JSONObject().put("id", "o2").put("text", "Санкт-Петербург"))
                .put(JSONObject().put("id", "o3").put("text", "Новосибирск"))
        ),
    )
    PreviewFrame("answer/single — одиночный выбор") {
        CdzAnswerContent(
            task = task,
            answer = JSONObject().put("id", "o1"),
            onChanged = {},
        )
    }
}

@Preview(name = "2. Multiple Choice (answer/multiple)", showBackground = true, widthDp = 380)
@Composable
fun CdzMultipleChoicePreview() {
    val task = previewTask(
        id = 2L,
        type = "answer/multiple",
        answerJson = JSONObject().put(
            "options",
            JSONArray()
                .put(JSONObject().put("id", "o1").put("text", "2 + 2 = 4"))
                .put(JSONObject().put("id", "o2").put("text", "3 * 3 = 9"))
                .put(JSONObject().put("id", "o3").put("text", "7 - 2 = 4"))
        ),
    )
    PreviewFrame("answer/multiple — множественный выбор") {
        CdzAnswerContent(
            task = task,
            answer = JSONObject().put("ids", JSONArray().put("o1").put("o2")),
            onChanged = {},
        )
    }
}

@Preview(name = "3. Match (answer/match)", showBackground = true, widthDp = 380)
@Composable
fun CdzMatchAnswerPreview() {
    val task = previewTask(
        id = 3L,
        type = "answer/match",
        answerJson = JSONObject().put(
            "options",
            JSONArray()
                .put(JSONObject().put("id", "s1").put("type", "option_type/match/source").put("text", "H2O"))
                .put(JSONObject().put("id", "s2").put("type", "option_type/match/source").put("text", "NaCl"))
                .put(JSONObject().put("id", "s3").put("type", "option_type/match/source").put("text", "CO2"))
                .put(JSONObject().put("id", "t1").put("type", "option_type/match/target").put("text", "Углекислый газ"))
                .put(JSONObject().put("id", "t2").put("type", "option_type/match/target").put("text", "Вода"))
                .put(JSONObject().put("id", "t3").put("type", "option_type/match/target").put("text", "Поваренная соль"))
        ),
    )
    PreviewFrame("answer/match — сопоставление") {
        CdzAnswerContent(
            task = task,
            answer = JSONObject().put(
                "match",
                JSONObject()
                    .put("s1", JSONArray().put("t2"))
                    .put("s2", JSONArray().put("t3")),
            ),
            onChanged = {},
        )
    }
}

@Preview(name = "4. Text & Number (number / interval / string / free)", showBackground = true, widthDp = 380)
@Composable
fun CdzTextAnswersPreview() {
    PreviewFrame("answer/number, interval, string, free") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CdzAnswerContent(
                task = previewTask(41L, "answer/number", JSONObject()),
                answer = JSONObject().put("number", JSONArray().put(42)),
                onChanged = {},
            )
            CdzAnswerContent(
                task = previewTask(42L, "answer/number/interval", JSONObject()),
                answer = JSONObject().put("number", "[1; 5)"),
                onChanged = {},
            )
            CdzAnswerContent(
                task = previewTask(43L, "answer/string", JSONObject()),
                answer = JSONObject().put("string", JSONArray().put("Фотосинтез")),
                onChanged = {},
            )
            CdzAnswerContent(
                task = previewTask(44L, "answer/free", JSONObject()),
                answer = JSONObject().put("string", "Развернутый ответ на вопрос задания"),
                onChanged = {},
            )
        }
    }
}

@Preview(name = "5. Order (answer/order)", showBackground = true, widthDp = 380)
@Composable
fun CdzOrderAnswerPreview() {
    val task = previewTask(
        id = 5L,
        type = "answer/order",
        answerJson = JSONObject().put(
            "options",
            JSONArray()
                .put(JSONObject().put("id", "o1").put("text", "1. Прочитать условие"))
                .put(JSONObject().put("id", "o2").put("text", "2. Составить уравнение"))
                .put(JSONObject().put("id", "o3").put("text", "3. Записать ответ"))
        ),
    )
    PreviewFrame("answer/order — порядок элементов") {
        CdzAnswerContent(
            task = task,
            answer = JSONObject().put("ids_order", JSONArray().put("o1").put("o2").put("o3")),
            onChanged = {},
        )
    }
}

@Preview(name = "6. Groups (answer/groups)", showBackground = true, widthDp = 380)
@Composable
fun CdzGroupsAnswerPreview() {
    val task = previewTask(
        id = 6L,
        type = "answer/groups",
        answerJson = JSONObject().put(
            "options",
            JSONArray()
                .put(JSONObject().put("id", "g1").put("type", "option_type/group").put("text", "Млекопитающие"))
                .put(JSONObject().put("id", "g2").put("type", "option_type/group").put("text", "Птицы"))
                .put(JSONObject().put("id", "o1").put("text", "Дельфин"))
                .put(JSONObject().put("id", "o2").put("text", "Пингвин"))
        ),
    )
    PreviewFrame("answer/groups — распределение по группам") {
        CdzAnswerContent(
            task = task,
            answer = JSONObject().put(
                "groups",
                JSONArray()
                    .put(JSONObject().put("group_id", "g1").put("options_ids", JSONArray().put("o1")))
                    .put(JSONObject().put("group_id", "g2").put("options_ids", JSONArray().put("o2")))
            ),
            onChanged = {},
        )
    }
}

@Preview(name = "7. Table (answer/table)", showBackground = true, widthDp = 420)
@Composable
fun CdzTableAnswerPreview() {
    val tableJson = JSONObject()
        .put("rows", 3)
        .put("columns", 3)
        .put("columnHeaders", true)
        .put("rowHeaders", true)
        .put(
            "cells",
            JSONObject()
                .put("0", JSONObject().put("0", "Величина").put("1", "Символ").put("2", "Единица"))
                .put("1", JSONObject().put("0", "Сила тока").put("1", "").put("2", ""))
                .put("2", JSONObject().put("0", "Напряжение").put("1", "").put("2", ""))
        )
    val task = previewTask(
        id = 7L,
        type = "answer/table",
        answerJson = JSONObject().put(
            "options",
            JSONArray().put(
                JSONObject()
                    .put("id", "tbl")
                    .put("content", JSONArray().put(JSONObject().put("table", tableJson)))
            )
        ),
    )
    PreviewFrame("answer/table — таблица с ручным вводом") {
        CdzAnswerContent(
            task = task,
            answer = JSONObject().put(
                "cells",
                JSONObject()
                    .put("1", JSONObject().put("1", "I").put("2", "А"))
                    .put("2", JSONObject().put("1", "U"))
            ),
            onChanged = {},
        )
    }
}

@Preview(name = "8. Grid (answer/grid)", showBackground = true, widthDp = 420)
@Composable
fun CdzGridAnswerPreview() {
    fun headerCell(row: Int, col: Int, text: String) = JSONObject()
        .put("row", row)
        .put("column", col)
        .put("is_header", true)
        .put("content", JSONArray().put(JSONObject().put("type", "content/text").put("text", text)))

    val cells = JSONArray()
        .put(headerCell(0, 0, "Параметр"))
        .put(headerCell(0, 1, "Выбор"))
        .put(headerCell(0, 2, "Значение"))
        .put(headerCell(1, 0, "Ускорение"))
        .put(
            JSONObject()
                .put("row", 1)
                .put("column", 1)
                .put("type", "cell/input")
                .put("input_type", "input/single")
                .put(
                    "options",
                    JSONArray()
                        .put(JSONObject().put("id", "go1").put("text", "g"))
                        .put(JSONObject().put("id", "go2").put("text", "a"))
                )
        )
        .put(
            JSONObject()
                .put("row", 1)
                .put("column", 2)
                .put("type", "cell/input")
                .put("input_type", "input/manual")
        )

    val task = previewTask(
        id = 8L,
        type = "answer/grid",
        answerJson = JSONObject().put("cells", cells),
    )
    PreviewFrame("answer/grid — таблица V2 (выбор + ввод)") {
        CdzAnswerContent(
            task = task,
            answer = JSONObject().put(
                "cells",
                JSONArray()
                    .put(JSONObject().put("row", 1).put("column", 1).put("option_id", "go1"))
                    .put(JSONObject().put("row", 1).put("column", 2).put("answer", "9.8"))
            ),
            onChanged = {},
        )
    }
}

@Preview(name = "9. Inline Choice (answer/inline/choice/single)", showBackground = true, widthDp = 380)
@Composable
fun CdzInlineChoicePreview() {
    val text = "Столица России —  , а второй город —  ."
    val q1 = text.indexOf("  ") + 1
    val q2 = text.lastIndexOf("  ") + 1
    val task = previewTask(
        id = 9L,
        type = "answer/inline/choice/single",
        questionJson = JSONArray().put(
            JSONObject()
                .put("type", "content/text")
                .put("text_id", "t1")
                .put("text", text)
        ),
        answerJson = JSONObject()
            .put("type", "answer/inline/choice/single")
            .put(
                "text_position",
                JSONArray()
                    .put(
                        JSONObject()
                            .put("position_id", "p1")
                            .put("text_id", "t1")
                            .put("position", q1)
                            .put(
                                "options",
                                JSONArray()
                                    .put(JSONObject().put("id", "c1").put("text", "Москва"))
                                    .put(JSONObject().put("id", "c2").put("text", "Тула"))
                            )
                    )
                    .put(
                        JSONObject()
                            .put("position_id", "p2")
                            .put("text_id", "t1")
                            .put("position", q2)
                            .put(
                                "options",
                                JSONArray()
                                    .put(JSONObject().put("id", "c3").put("text", "Санкт-Петербург"))
                                    .put(JSONObject().put("id", "c4").put("text", "Казань"))
                            )
                    )
            ),
    )
    PreviewFrame("answer/inline/choice/single — выпадающие пропуски") {
        CdzInlineChoiceContent(
            task = task,
            answer = JSONObject().put(
                "text_position_answer",
                JSONArray().put(
                    JSONObject()
                        .put("text_id", "t1")
                        .put("position_id", "p1")
                        .put("id", "c1")
                )
            ),
            onChanged = {},
        )
    }
}

@Preview(name = "10. Gap Match Text (answer/gap/match/text)", showBackground = true, widthDp = 380)
@Composable
fun CdzGapMatchTextPreview() {
    val text = "Растения поглощают   и выделяют  ."
    val q1 = text.indexOf("  ") + 1
    val q2 = text.lastIndexOf("  ") + 1
    val task = previewTask(
        id = 10L,
        type = "answer/gap/match/text",
        questionJson = JSONArray().put(
            JSONObject()
                .put("type", "content/text")
                .put("text_id", "t1")
                .put("text", text)
        ),
        answerJson = JSONObject()
            .put("type", "answer/gap/match/text")
            .put(
                "options",
                JSONArray()
                    .put(JSONObject().put("id", "m1").put("text", "углекислый газ"))
                    .put(JSONObject().put("id", "m2").put("text", "кислород"))
            )
            .put(
                "text_position",
                JSONArray()
                    .put(JSONObject().put("position_id", "p1").put("text_id", "t1").put("position", q1))
                    .put(JSONObject().put("position_id", "p2").put("text_id", "t1").put("position", q2))
            ),
    )
    PreviewFrame("answer/gap/match/text — подстановка из общего списка") {
        CdzInlineChoiceContent(
            task = task,
            answer = JSONObject().put(
                "text_position_answer",
                JSONArray().put(
                    JSONObject()
                        .put("text_id", "t1")
                        .put("position_id", "p1")
                        .put("id", "m1")
                )
            ),
            onChanged = {},
        )
    }
}

@Preview(name = "11. Unsupported Fallback (else)", showBackground = true, widthDp = 380)
@Composable
fun CdzUnsupportedAnswerPreview() {
    val task = previewTask(
        id = 11L,
        type = "answer/drawing",
        answerJson = JSONObject(),
    )
    PreviewFrame("UnsupportedAnswer — резервный ввод") {
        CdzAnswerContent(
            task = task,
            answer = JSONObject(),
            onChanged = {},
        )
    }
}

@Preview(name = "12. Light Theme — Choice, Match & Order", showBackground = true, widthDp = 380)
@Composable
fun CdzChoiceAndOrderLightPreview() {
    val singleTask = previewTask(
        id = 121L,
        type = "answer/single",
        answerJson = JSONObject().put(
            "options",
            JSONArray()
                .put(JSONObject().put("id", "o1").put("text", "Москва"))
                .put(JSONObject().put("id", "o2").put("text", "Санкт-Петербург"))
                .put(JSONObject().put("id", "o3").put("text", "Казань"))
        ),
    )
    val orderTask = previewTask(
        id = 122L,
        type = "answer/order",
        answerJson = JSONObject().put(
            "options",
            JSONArray()
                .put(JSONObject().put("id", "a").put("text", "Первый этап"))
                .put(JSONObject().put("id", "b").put("text", "Второй этап"))
        ),
    )
    PreviewFrame("Light Mode — Segmented Choice & Order", darkTheme = false) {
        CdzAnswerContent(
            task = singleTask,
            answer = JSONObject().put("id", "o2"),
            onChanged = {},
        )
        CdzAnswerContent(
            task = orderTask,
            answer = JSONObject().put("ids_order", JSONArray().put("a").put("b")),
            onChanged = {},
        )
    }
}

@Preview(name = "13. Light Theme — Grid & Inline", showBackground = true, widthDp = 420)
@Composable
fun CdzGridAndInlineLightPreview() {
    val cells = JSONArray()
        .put(
            JSONObject()
                .put("row", 0).put("column", 0).put("is_header", true)
                .put("content", JSONArray().put(JSONObject().put("type", "content/text").put("text", "Элемент")))
        )
        .put(
            JSONObject()
                .put("row", 0).put("column", 1).put("is_header", true)
                .put("content", JSONArray().put(JSONObject().put("type", "content/text").put("text", "Вариант")))
        )
        .put(
            JSONObject()
                .put("row", 1).put("column", 0).put("is_header", true)
                .put("content", JSONArray().put(JSONObject().put("type", "content/text").put("text", "Вода")))
        )
        .put(
            JSONObject()
                .put("row", 1).put("column", 1).put("type", "cell/input").put("input_type", "input/single")
                .put("options", JSONArray().put(JSONObject().put("id", "w1").put("text", "H2O")))
        )
    val inlineText = "Формула воды —  ."
    val qPos = inlineText.indexOf("  ") + 1
    PreviewFrame("Light Mode — Bento Grid & Inline", darkTheme = false) {
        CdzAnswerContent(
            task = previewTask(131L, "answer/grid", JSONObject().put("cells", cells)),
            answer = JSONObject().put(
                "cells",
                JSONArray().put(JSONObject().put("row", 1).put("column", 1).put("option_id", "w1")),
            ),
            onChanged = {},
        )
        CdzInlineChoiceContent(
            task = previewTask(
                id = 132L,
                type = "answer/inline/choice/single",
                questionJson = JSONArray().put(
                    JSONObject().put("type", "content/text").put("text_id", "t1").put("text", inlineText)
                ),
                answerJson = JSONObject()
                    .put("type", "answer/inline/choice/single")
                    .put(
                        "text_position",
                        JSONArray().put(
                            JSONObject()
                                .put("position_id", "p1").put("text_id", "t1").put("position", qPos)
                                .put("options", JSONArray().put(JSONObject().put("id", "h").put("text", "H2O")))
                        )
                    ),
            ),
            answer = JSONObject().put(
                "text_position_answer",
                JSONArray().put(JSONObject().put("text_id", "t1").put("position_id", "p1").put("id", "h")),
            ),
            onChanged = {},
        )
    }
}
