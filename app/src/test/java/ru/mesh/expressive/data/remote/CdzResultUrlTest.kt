package ru.mesh.expressive.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CdzResultUrlTest {

    @Test
    fun `reads challenge and attempt from a saved result URL`() {
        val ref = CdzResultUrl.parse(
            "https://uchebnik.mos.ru/exam/challenge/12345/attempt/67890"
        )

        assertEquals(CdzAttemptRef("12345", 67890L), ref)
        assertTrue(
            CdzResultUrl.isResultUrl(
                "https://uchebnik.mos.ru/exam/challenge/12345/attempt/67890/"
            )
        )
    }

    @Test
    fun `rejects launch links and foreign hosts`() {
        assertNull(CdzResultUrl.parse("https://uchebnik.mos.ru/exam/challenge/12345"))
        assertNull(CdzResultUrl.parse("https://uchebnik.mos.ru/exam/challenge/12345/attempt/"))
        assertNull(CdzResultUrl.parse("http://uchebnik.mos.ru/exam/challenge/12345/attempt/67890"))
        assertNull(CdzResultUrl.parse("https://evil.example/exam/challenge/12345/attempt/67890"))
        assertNull(CdzResultUrl.parse("https://uchebnik.mos.ru.evil.example/exam/challenge/1/attempt/2"))
        assertNull(CdzResultUrl.parse("https://uchebnik.mos.ru:8443/exam/challenge/1/attempt/2"))
        assertNull(CdzResultUrl.parse("https://uchebnik.mos.ru/exam/challenge/abc/attempt/2"))
        assertNull(CdzResultUrl.parse("https://uchebnik.mos.ru/exam/challenge/1/attempt/0"))
        assertFalse(CdzResultUrl.isResultUrl(null))
    }
}
