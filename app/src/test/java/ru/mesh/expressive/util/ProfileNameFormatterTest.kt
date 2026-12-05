package ru.mesh.expressive.util

import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileNameFormatterTest {

    @Test
    fun `full name omits punctuation-only and blank parts`() {
        assertEquals("Иван Петров", ProfileNameFormatter.fullName(" Иван ", "Петров"))
        assertEquals("Иван", ProfileNameFormatter.fullName("Иван", "."))
        assertEquals("Петров", ProfileNameFormatter.fullName("", "Петров"))
        assertEquals("", ProfileNameFormatter.fullName("", "…"))
    }

    @Test
    fun `initials ignore punctuation and use only letters`() {
        assertEquals("ИП", ProfileNameFormatter.initials("иван", "петров"))
        assertEquals("И", ProfileNameFormatter.initials("Иван", "."))
        assertEquals("", ProfileNameFormatter.initials(".", "…"))
        assertEquals("", ProfileNameFormatter.initials("", ""))
        assertEquals("А", ProfileNameFormatter.initials("-Анна-", " "))
    }
}
