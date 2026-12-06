package ru.mesh.expressive.feature.cdz

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CdzResultAnswersTest {

    @Test
    fun `text answers return every visible string and number variant`() {
        val answer = JSONObject()
            .put("string", JSONArray().put("10").put("10.0"))
            .put("number", JSONArray().put("10"))

        assertEquals(listOf("10", "10.0"), textAnswers(answer))
    }

    @Test
    fun `gap answers follow text positions instead of server order`() {
        val positions = JSONArray()
            .put(JSONObject().put("position_id", "p1").put("text_id", "t1").put("position", 1))
            .put(JSONObject().put("position_id", "p2").put("text_id", "t1").put("position", 2))
        val payload = JSONObject().put(
            "text_input_answer",
            JSONArray()
                .put(JSONObject().put("position_id", "p2").put("input_strings", JSONArray().put("second")))
                .put(JSONObject().put("position_id", "p1").put("input_strings", JSONArray().put("first")))
        )

        val gaps = gapAnswers(payload, positions)

        assertEquals(listOf("first", "second"), gaps.map { it.values.single() })
        assertEquals(listOf(1, 2), gaps.map { it.position })
    }

    @Test
    fun `image gap selection maps position ids to visible numbers`() {
        val answer = JSONObject().put(
            "image_gaps_positions",
            JSONArray()
                .put(JSONObject().put("position_id", "a"))
                .put(JSONObject().put("position_id", "b"))
                .put(JSONObject().put("position_id", "c"))
        )
        val positions = imageGapPositions(answer)
        val payload = JSONObject().put("position_ids", JSONArray().put("c").put("a"))

        assertEquals(listOf(1, 3), imageGapSelection(payload, positions))
    }

    @Test
    fun `correct answer is hidden when the server hides it`() {
        val answer = JSONObject()
        val feedback = JSONObject()
            .put("hideCorrectAnswer", true)
            .put("correct_answer", JSONObject().put("ids", JSONArray().put("a")))

        assertNull(visibleCorrectAnswer(answer, feedback))
    }

    @Test
    fun `correct answer ignores empty stubs and returns real payload`() {
        val answer = JSONObject().put(
            "right_answer",
            JSONObject().put("ids", JSONArray().put("a").put("b"))
        )
        val feedback = JSONObject().put(
            "correct_answer",
            JSONObject().put("ids", JSONArray())
        )

        val correct = visibleCorrectAnswer(answer, feedback)

        assertEquals("""{"ids":["a","b"]}""", correct?.toString())
    }

    @Test
    fun `correct answer can be stored in answer right_answer`() {
        val answer = JSONObject().put(
            "right_answer",
            JSONObject().put("ids_order", JSONArray().put("b").put("a"))
        )

        val correct = visibleCorrectAnswer(answer, null)

        assertTrue(correct != null)
        assertEquals(2, correct?.optJSONArray("ids_order")?.length())
    }

    @Test
    fun `visible answer accepts options ids and image positions`() {
        assertTrue(hasVisibleAnswer(JSONObject().put("options_ids", JSONArray().put("a"))))
        assertTrue(hasVisibleAnswer(JSONObject().put("position_ids", JSONArray().put("a"))))
        assertFalse(hasVisibleAnswer(JSONObject().put("ids", JSONArray())))
        assertFalse(hasVisibleAnswer(JSONObject().put("id", JSONObject.NULL)))
    }

    @Test
    fun `unknown answer fallback only exposes text values`() {
        val payload = JSONObject()
            .put("@answer_type", "answer/custom")
            .put("id", "secret-id")
            .put("value", "answer")
            .put("nested", JSONObject().put("text", "nested answer"))

        assertEquals(listOf("answer", "nested answer"), resultTextValues(payload))
    }
}
