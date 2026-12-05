package ru.mesh.expressive.data.remote

import java.net.URI

data class CdzAttemptRef(
    val challenge: String,
    val attempt: Long
)

/**
 * Проверяет, что ссылка ведёт на сохранённый результат попытки ЦДЗ, а не на
 * запуск нового теста или произвольную страницу uchebnik.
 *
 * Формат: `https://uchebnik.mos.ru/exam/challenge/{challenge}/attempt/{attempt}`.
 */
object CdzResultUrl {

    private val PATH = Regex("^/exam/challenge/([0-9]+)/attempt/([0-9]+)/?$")

    fun parse(url: String?): CdzAttemptRef? {
        if (url.isNullOrBlank()) return null
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        if (!uri.host.equals("uchebnik.mos.ru", ignoreCase = true)) return null
        if (uri.userInfo != null) return null
        if (uri.port != -1 && uri.port != 443) return null
        val match = PATH.find(uri.path.orEmpty()) ?: return null
        val challenge = match.groupValues.getOrNull(1)?.takeIf { it.isNotBlank() } ?: return null
        val attempt = match.groupValues.getOrNull(2)?.toLongOrNull()?.takeIf { it > 0L } ?: return null
        return CdzAttemptRef(challenge = challenge, attempt = attempt)
    }

    fun isResultUrl(url: String?): Boolean = parse(url) != null
}
