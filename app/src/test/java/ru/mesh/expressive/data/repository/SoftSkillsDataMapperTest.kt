package ru.mesh.expressive.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.mesh.expressive.data.model.SoftSkillsGroupResultDTO
import ru.mesh.expressive.data.model.SoftSkillsQuestionGroupTemplateDTO
import ru.mesh.expressive.data.model.SoftSkillsQuestionTemplateDTO
import ru.mesh.expressive.data.model.SoftSkillsQuestionsAnswersResponseDTO
import ru.mesh.expressive.data.model.SoftSkillsResultItemDTO
import ru.mesh.expressive.data.model.SoftSkillsStudentSurveyResponseDTO
import ru.mesh.expressive.data.model.SoftSkillsTeacherInfo
import ru.mesh.expressive.data.model.SoftSkillsUiState

class SoftSkillsDataMapperTest {

    private val template = SoftSkillsQuestionsAnswersResponseDTO(
        questionGroups = listOf(
            SoftSkillsQuestionGroupTemplateDTO(
                questionGroupId = 1L,
                questionGroupNumber = 1,
                questionGroupName = "Группа",
                questions = listOf(
                    SoftSkillsQuestionTemplateDTO(1L, "Вопрос 1", 1),
                    SoftSkillsQuestionTemplateDTO(2L, "Вопрос 2", 2)
                )
            )
        ),
        totalQuestionsCount = 2,
        answers = emptyList()
    )

    private fun teacherWithFirstAnswerOnly() = SoftSkillsTeacherInfo(
        staffId = 10L,
        organizationId = 20L,
        teacherFio = "Учитель",
        subjects = emptyList(),
        results = listOf(
            SoftSkillsGroupResultDTO(
                questionGroupId = 1L,
                questionGroupNumber = 1,
                questionGroupName = "Группа",
                questions = listOf(
                    SoftSkillsResultItemDTO(
                        id = 1L,
                        questionId = 1L,
                        question = "Вопрос 1",
                        questionNumber = 1,
                        answerId = 4L,
                        answer = "Я всегда так делаю",
                        answerWeight = 100
                    ),
                    SoftSkillsResultItemDTO(
                        id = 0L,
                        questionId = 2L,
                        question = "Вопрос 2",
                        questionNumber = 2,
                        answerId = 0L,
                        answer = null,
                        answerWeight = 0
                    )
                )
            )
        )
    )

    @Test
    fun `missing answer is not a zero answer`() {
        assertTrue(
            SoftSkillsDataMapper.isAnswered(
                SoftSkillsResultItemDTO(answerId = 1L, answer = "Мне сложно так делать", answerWeight = 0)
            )
        )
        assertFalse(
            SoftSkillsDataMapper.isAnswered(
                SoftSkillsResultItemDTO(answerId = 0L, answer = null, answerWeight = 0)
            )
        )
        assertFalse(SoftSkillsDataMapper.isAnswered(null))
    }

    @Test
    fun `only answered questions are included in averages`() {
        val student = SoftSkillsStudentSurveyResponseDTO(
            studentResults = listOf(
                SoftSkillsGroupResultDTO(
                    questionGroupId = 1L,
                    questionGroupNumber = 1,
                    questionGroupName = "Группа",
                    questions = listOf(
                        SoftSkillsResultItemDTO(
                            id = 2L,
                            questionId = 1L,
                            question = "Вопрос 1",
                            questionNumber = 1,
                            answerId = 1L,
                            answer = "Мне сложно так делать",
                            answerWeight = 0
                        ),
                        SoftSkillsResultItemDTO(
                            id = 0L,
                            questionId = 2L,
                            question = "Вопрос 2",
                            questionNumber = 2,
                            answerId = 0L,
                            answer = null,
                            answerWeight = 0
                        )
                    )
                )
            )
        )

        val groups = SoftSkillsDataMapper.buildGroups(
            template = template,
            studentSurvey = student,
            teachers = listOf(teacherWithFirstAnswerOnly())
        )
        val group = groups.single()
        val answered = group.questions.first { it.questionId == 1L }
        val missing = group.questions.first { it.questionId == 2L }

        assertEquals(100, answered.teacherWeightFor(10L) ?: -1)
        // Вес 0 — валидный ответ, он должен остаться нулём.
        assertEquals(0, answered.studentWeight ?: -1)
        assertNull(missing.teacherWeightFor(10L))
        assertNull(missing.studentWeight)
        assertTrue(missing.teacherEntries.isEmpty())

        assertEquals(100.0, group.averageTeacherWeight(10L) ?: -1.0, 0.001)
        assertEquals(0.0, group.averageStudentWeight() ?: -1.0, 0.001)

        val state = SoftSkillsUiState(groups = groups)
        assertEquals(100.0, state.overallTeacherAverage ?: -1.0, 0.001)
        assertEquals(0.0, state.overallStudentAverage ?: -1.0, 0.001)
    }
}
