package ru.mesh.expressive.util

/**
 * Безопасное форматирование имени профиля.
 *
 * В регионах/школах, где профиль ещё не заполнен или сервер вернул заглушку
 * вроде «.», нельзя показывать точку в фамилии или выдуманные инициалы «МЭ».
 * Пустые и пунктуационные части отбрасываются, а UI при пустом результате
 * показывает нейтральную иконку.
 */
object ProfileNameFormatter {

    private val edgePunctuation = charArrayOf(
        '.', ',', ';', ':', '·', '•', '…', '-', '–', '—', '(', ')', '[', ']', '"', '\'', '«', '»'
    )

    fun cleanPart(raw: String?): String {
        val trimmed = raw.orEmpty()
            .replace('\u00A0', ' ')
            .trim()
            .trim(*edgePunctuation)
            .trim()
        return if (trimmed.any { it.isLetter() }) trimmed else ""
    }

    fun fullName(firstName: String?, lastName: String?, middleName: String? = null): String =
        listOf(firstName, lastName, middleName)
            .map(::cleanPart)
            .filter { it.isNotBlank() }
            .joinToString(" ")

    fun initials(firstName: String?, lastName: String?): String {
        val first = cleanPart(firstName).firstOrNull { it.isLetter() }
        val last = cleanPart(lastName).firstOrNull { it.isLetter() }
        return buildString {
            if (first != null) append(first.uppercaseChar())
            if (last != null) append(last.uppercaseChar())
        }
    }
}
