package ru.mesh.expressive.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.mesh.expressive.data.model.MarkHistoryItemDTO
import ru.mesh.expressive.data.model.SimpleMarkDTO

class MarkHistoryTest {

    private fun mark(
        value: String?,
        weight: Double? = 1.0,
        isPoint: Boolean = false,
        commentExists: Boolean = false
    ) = SimpleMarkDTO(
        value = value,
        weight = weight,
        isPoint = isPoint,
        commentExists = commentExists
    )

    @Test
    fun `chain keeps chronology and drops consecutive duplicates`() {
        val history = listOf(
            MarkHistoryItemDTO(date = "2026-11-01", before = mark("4"), after = mark("4")),
            MarkHistoryItemDTO(date = "2026-11-02", before = mark("4"), after = mark("5"))
        )

        assertEquals(listOf("4", "5"), markHistoryChain(history, "5"))
    }

    @Test
    fun `point snapshots are shown as a point label`() {
        val history = listOf(
            MarkHistoryItemDTO(date = "2026-11-01", before = mark("."), after = mark("5"))
        )

        assertEquals(listOf("• Точка", "5"), markHistoryChain(history, "5"))
    }

    @Test
    fun `changes include weight and comment updates`() {
        val entry = MarkHistoryItemDTO(
            date = "2026-11-01",
            before = mark("4", weight = 1.0, commentExists = false),
            after = mark("5", weight = 1.5, commentExists = true)
        )

        val changes = markHistoryChanges(entry)

        assertTrue(changes.any { it.label == "Оценка" && it.before == "4" && it.after == "5" })
        assertTrue(changes.any { it.label == "Вес" && it.before == "×1.0" && it.after == "×1.5" })
        assertTrue(changes.any { it.label == "Комментарий" && it.before == "Нет" && it.after == "Да" })
    }
}
