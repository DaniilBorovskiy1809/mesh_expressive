package ru.mesh.expressive.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.mesh.expressive.data.model.SoftSkillsPeriod
import java.time.LocalDate

class SoftSkillsPeriodsTest {

    private fun period(
        id: Long,
        name: String,
        teacherAnswers: Boolean,
        studentAnswers: Boolean,
        current: Boolean,
        begin: String,
        end: String
    ) = SoftSkillsPeriod(
        periodId = id,
        periodName = name,
        existTeacherAnswer = teacherAnswers,
        existStudentAnswer = studentAnswers,
        isCurrent = current,
        beginDate = begin,
        endDate = end
    )

    private val quarters = listOf(
        period(1L, "Первая четверть", true, false, false, "2026-10-27", "2026-11-01"),
        period(2L, "Вторая четверть", false, false, true, "2026-11-02", "2027-01-10"),
        period(3L, "Третья четверть", false, false, false, "2027-01-11", "2027-03-21"),
        period(4L, "Четвертая четверть", false, false, false, "2027-03-22", "2027-07-06")
    )

    @Test
    fun `default period is the latest one with teacher answers instead of empty current`() {
        val selected = SoftSkillsPeriods.defaultPeriodId(quarters, LocalDate.of(2026, 12, 3))

        assertEquals(1L, selected)
    }

    @Test
    fun `default period is the current one when it already has answers`() {
        val withCurrentAnswers = quarters.map {
            if (it.periodId == 2L) it.copy(existTeacherAnswer = true) else it
        }

        val selected = SoftSkillsPeriods.defaultPeriodId(withCurrentAnswers, LocalDate.of(2026, 12, 3))

        assertEquals(2L, selected)
    }

    @Test
    fun `default period falls back to current when nothing was graded`() {
        val empty = quarters.map { it.copy(existTeacherAnswer = false, existStudentAnswer = false) }

        val selected = SoftSkillsPeriods.defaultPeriodId(empty, LocalDate.of(2026, 12, 3))

        assertEquals(2L, selected)
    }

    @Test
    fun `future quarter with answers does not win over started periods`() {
        val withFutureAnswers = quarters.map {
            if (it.periodId == 3L) it.copy(existTeacherAnswer = true) else it
        }

        val selected = SoftSkillsPeriods.defaultPeriodId(withFutureAnswers, LocalDate.of(2026, 12, 3))

        assertEquals(1L, selected)
    }

    @Test
    fun `period cache is fresh until the next quarter begins`() {
        assertTrue(SoftSkillsPeriods.isCacheFresh(quarters, LocalDate.of(2026, 12, 3)))
        assertTrue(SoftSkillsPeriods.isCacheFresh(quarters, LocalDate.of(2027, 1, 10)))
        assertFalse(SoftSkillsPeriods.isCacheFresh(quarters, LocalDate.of(2027, 1, 11)))
    }

    @Test
    fun `period cache without current period is always stale`() {
        val noCurrent = quarters.map { it.copy(isCurrent = false) }

        assertFalse(SoftSkillsPeriods.isCacheFresh(noCurrent, LocalDate.of(2026, 12, 3)))
    }
}
