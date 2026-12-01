package ru.mesh.expressive.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CdzSolveClientTest {

    @Test
    fun `derives challenge page from launcher activity url`() {
        val launcher = "https://uchebnik.mos.ru/exam/launch" +
            "?activity_url=https%3A%2F%2Fuchebnik.mos.ru%2Fexam%2Fchallenge%2F12345" +
            "&registration=abc&context=ctx"

        assertEquals(
            "https://uchebnik.mos.ru/exam/challenge/12345?registration=abc&context=ctx",
            CdzSolveClient.derivePageUrl(launcher)
        )
    }

    @Test
    fun `returns null when launcher has no activity url`() {
        assertNull(
            CdzSolveClient.derivePageUrl(
                "https://uchebnik.mos.ru/exam/launch?registration=abc"
            )
        )
        assertNull(CdzSolveClient.derivePageUrl("not a url"))
    }

    @Test
    fun `challenge parser accepts only numeric challenge ids`() {
        assertEquals(
            "12345",
            CdzSolveClient.challengeOf("https://uchebnik.mos.ru/exam/challenge/12345/attempt/1")
        )
        assertNull(CdzSolveClient.challengeOf("https://uchebnik.mos.ru/exam/catalogue"))
    }
}