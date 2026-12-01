package ru.mesh.expressive.feature.cdz

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CdzModelTest {

    private fun task(id: Long, order: Int, type: String): JSONObject =
        JSONObject()
            .put("id", id)
            .put("task_order", order)
            .put("question_elements", JSONArray())
            .put("answer", JSONObject().put("type", type))

    @Test
    fun `parseTasks orders by group and task order`() {
        val groups = JSONArray()
            .put(
                JSONObject()
                    .put("test_group_num", 2)
                    .put("challenge_tasks", JSONArray().put(task(3, 1, "answer/string")))
            )
            .put(
                JSONObject()
                    .put("test_group_num", 1)
                    .put(
                        "challenge_tasks",
                        JSONArray()
                            .put(task(2, 2, "answer/single"))
                            .put(task(1, 1, "answer/single"))
                    )
            )

        val tasks = parseTasks(JSONObject().put("challenge_test_groups", groups))

        assertEquals(listOf(1L, 2L, 3L), tasks.map { it.id })
        assertEquals(listOf(1, 1, 2), tasks.map { it.group })
        assertEquals("answer/single", tasks.first().type)
    }

    @Test
    fun `hasAnswer ignores empty answer wrappers`() {
        assertFalse(hasAnswer(JSONObject().put("@answer_type", "answer/string")))
        assertFalse(
            hasAnswer(
                JSONObject()
                    .put("@answer_type", "answer/string")
                    .put("string", JSONArray())
            )
        )
        assertTrue(
            hasAnswer(
                JSONObject()
                    .put("@answer_type", "answer/string")
                    .put("string", JSONArray().put("42"))
            )
        )
        assertTrue(
            hasAnswer(
                JSONObject()
                    .put("@answer_type", "answer/single")
                    .put("id", "option-1")
            )
        )
    }

    @Test
    fun `inline answer types use the inline renderer`() {
        assertTrue(isInlineChoice("answer/inline/choice/single"))
        assertTrue(isInlineChoice("answer/gap/match/text"))
        assertFalse(isInlineChoice("answer/single"))
    }
}