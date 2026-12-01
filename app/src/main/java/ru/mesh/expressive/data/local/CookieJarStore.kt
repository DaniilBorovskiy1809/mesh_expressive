package ru.mesh.expressive.data.local

import android.content.Context
import android.webkit.CookieManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Единый снимок cookie-сессии для протокольных запросов, которым нужен
 * cookie jar, а не только Bearer-токен.
 *
 * Основной источник — [SessionManager.authCookies] (QR/cookie-вход). Дополняем
 * его cookie из [CookieManager]: WebView-вход и OAuth-клиент пишут сессию туда.
 * Значения cookie никогда не логируются.
 */
object CookieJarStore {

    private val gson = Gson()

    private val cookieUrls = listOf(
        "https://school.mos.ru",
        "https://login.mos.ru",
        "https://uchebnik.mos.ru",
        "https://id.mos.ru"
    )

    internal fun parseAuthCookies(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val type = object : TypeToken<Map<String, String>>() {}.type
            gson.fromJson<Map<String, String>>(raw, type)
                ?.filterValues { it.isNotBlank() }
                .orEmpty()
        }.getOrDefault(emptyMap())
    }

    internal fun parseCookieHeader(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split(';')
            .mapNotNull { part ->
                val pair = part.trim()
                val separator = pair.indexOf('=')
                if (separator <= 0) return@mapNotNull null
                val name = pair.substring(0, separator).trim()
                val value = pair.substring(separator + 1).trim()
                if (name.isBlank() || value.isBlank()) null else name to value
            }
            .toMap()
    }

    suspend fun collect(context: Context, sessionManager: SessionManager): Map<String, String> =
        withContext(Dispatchers.Main) {
            val cookies = LinkedHashMap<String, String>()
            cookies.putAll(parseAuthCookies(sessionManager.authCookies))
            runCatching {
                val manager = CookieManager.getInstance()
                cookieUrls.forEach { url ->
                    cookies.putAll(parseCookieHeader(manager.getCookie(url)))
                }
            }
            cookies
        }
}
