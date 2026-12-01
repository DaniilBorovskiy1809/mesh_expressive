package ru.mesh.expressive.data.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import ru.mesh.expressive.data.local.CdzCookieJar
import ru.mesh.expressive.data.local.CdzSessionBootstrap
import ru.mesh.expressive.data.local.CookieJarStore
import ru.mesh.expressive.data.local.SessionManager
import ru.mesh.expressive.data.remote.CdzReadApi
import ru.mesh.expressive.data.remote.CdzRefreshPayload
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Base64
import java.util.concurrent.TimeUnit

class CdzSolveException(message: String) : Exception(message)

/**
 * Клиент нативного решения ЦДЗ (`uchebnik.mos.ru`) — порт MESHFOSS
 * `CdzNativeClient` на OkHttp/Retrofit expressive.
 *
 * Здесь есть start-attempt / answer / complete_attempt: это осознанное
 * решение владельца проекта, нативный решатель должен уметь отправлять
 * ответы. Сеть не логируется, токены и cookie не попадают в журнал.
 */
class CdzSolveClient private constructor(
    private val appContext: Context,
    private val sessionManager: SessionManager,
    val pageUrl: String,
) {

    companion object {
        const val BASE = "https://uchebnik.mos.ru"
        private const val SECURE = "$BASE/webtests/exam/rest/secure"
        private const val UA =
            "Mozilla/5.0 (X11; Linux x86_64; rv:160.0) Gecko/20100101 Firefox/160.0"

        private val CHALLENGE = Regex("/exam/challenge/([0-9]+)")

        /** Достаёт UUID/страницу ЦДЗ из launcher-ссылки `activity_url`. */
        fun derivePageUrl(startUrl: String): String? {
            val query = startUrl.substringAfter('?', "")
            val params = LinkedHashMap<String, String>()
            query.split('&').forEach { pair ->
                if (pair.isBlank()) return@forEach
                val key = runCatching {
                    URLDecoder.decode(pair.substringBefore('='), "UTF-8")
                }.getOrNull()
                val value = runCatching {
                    URLDecoder.decode(pair.substringAfter('=', ""), "UTF-8")
                }.getOrNull()
                if (!key.isNullOrBlank() && value != null) params[key] = value
            }
            val activity = params.remove("activity_url")?.takeIf {
                it.startsWith("http://") || it.startsWith("https://")
            } ?: return null
            val rest = params.entries.joinToString("&") { (key, value) ->
                "${URLEncoder.encode(key, "UTF-8")}=${URLEncoder.encode(value, "UTF-8")}"
            }
            return activity + if (rest.isBlank()) "" else "?$rest"
        }

        fun challengeOf(url: String): String? =
            CHALLENGE.find(url)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }

        suspend fun create(
            context: Context,
            sessionManager: SessionManager,
            startUrl: String,
        ): CdzSolveClient {
            val pageUrl = derivePageUrl(startUrl)
                ?: startUrl.takeIf { challengeOf(it) != null }
                ?: throw CdzSolveException("В ссылке запуска нет задания ЦДЗ.")
            if (challengeOf(pageUrl) == null) {
                throw CdzSolveException("В ссылке запуска нет задания ЦДЗ.")
            }
            return CdzSolveClient(context.applicationContext, sessionManager, pageUrl)
        }
    }

    private val gson: Gson = GsonBuilder().setLenient().create()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    private val api: CdzReadApi by lazy {
        Retrofit.Builder()
            .baseUrl("$BASE/")
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(CdzReadApi::class.java)
    }

    private val jar = LinkedHashMap<String, String>()
    private var auth: SessionAuth? = null

    private data class SessionAuth(
        val token: String,
        val userId: String,
        val profileId: String,
        val profileJson: String
    )

    private data class RefreshResult(val token: String?, val profileId: String?)

    suspend fun ensureSession(): Boolean = withContext(Dispatchers.IO) {
        if (auth != null) return@withContext true
        if (jar.isEmpty()) {
            jar.putAll(CookieJarStore.collect(appContext, sessionManager))
        }
        if (jar.isEmpty()) {
            throw CdzSolveException("Нет cookie-сессии МЭШ. Войдите заново через QR или cookie.")
        }
        auth = establishSession(pageUrl)
        if (auth == null) {
            throw CdzSolveException("Не удалось обновить сессию uchebnik.mos.ru.")
        }
        true
    }

    private fun persistCookies() {
        if (jar.isNotEmpty()) {
            sessionManager.authCookies = gson.toJson(jar)
        }
    }

    private suspend fun establishSession(referer: String): SessionAuth? {
        var token: String? = null
        var profileIdOverride: String? = null

        if (CdzCookieJar.hasSessionCookies(jar)) {
            val refreshed = refreshOnce(referer)
            token = refreshed?.token
            profileIdOverride = refreshed?.profileId
        }

        if (token.isNullOrBlank()) {
            val boot = CdzSessionBootstrap.bootstrap(cookies = jar, client = httpClient)
            if (boot != null) {
                jar.putAll(boot.cookies)
                token = boot.token
                val refreshed = refreshOnce(referer)
                val refreshedToken = refreshed?.token
                if (!refreshedToken.isNullOrBlank()) token = refreshedToken
                val refreshedProfile = refreshed?.profileId
                if (!refreshedProfile.isNullOrBlank()) profileIdOverride = refreshedProfile
            }
        }

        if (token.isNullOrBlank()) {
            val refreshed = refreshOnce(referer)
            token = refreshed?.token
            profileIdOverride = refreshed?.profileId
        }

        persistCookies()
        val accessToken = token?.takeIf { it.isNotBlank() } ?: return null
        val claims = claimsOf(accessToken)
        val userId = claims.string("usr").ifBlank { claims.string("sub") }
        val profiles = profilesOf(claims)
        val preferredId = profileIdOverride?.takeIf { it.isNotBlank() }
        val profile = if (preferredId != null) {
            profiles.firstOrNull { it.string("id") == preferredId }
        } else {
            profiles.firstOrNull()
        }
        val profileId = preferredId ?: profile?.string("id").orEmpty()
        val profileJson = profile?.toString()
            ?: JsonObject().apply {
                addProperty("id", profileId)
                addProperty("type", "student")
            }.toString()
        return SessionAuth(
            token = accessToken,
            userId = userId,
            profileId = profileId,
            profileJson = profileJson
        )
    }

    private suspend fun refreshOnce(referer: String): RefreshResult? {
        val refreshHeaders = buildMap {
            put("User-Agent", UA)
            put("Accept", "application/json;charset=UTF-8")
            put("Content-Type", "application/json")
            put("X-Mes-Subsystem", "testw")
            put("Origin", BASE)
            put("Referer", referer)
            if (jar.isNotEmpty()) put("Cookie", CdzCookieJar.header(jar))
        }
        val response = api.refresh(
            headers = refreshHeaders,
            body = "null".toRequestBody("application/json".toMediaType())
        )
        CdzCookieJar.store(response.headers().values("Set-Cookie"), jar)
        if (!response.isSuccessful) {
            response.errorBody()?.close()
            return null
        }
        val raw = response.body()?.string().orEmpty()
        val payload = parseRefreshPayload(raw)
        val token = payload?.accessTokenEom?.takeIf { it.isNotBlank() }
        return RefreshResult(token, payload?.profileId)
    }

    private fun headers(referer: String): Map<String, String> {
        val current = auth ?: throw CdzSolveException("Сессия не установлена.")
        return buildMap {
            put("User-Agent", UA)
            put("Accept", "application/json;charset=UTF-8")
            put("Content-Type", "application/json")
            put("User-Id", current.userId)
            put("Profile-Id", current.profileId)
            put("Profile", current.profileJson)
            put("Authorization", "Bearer ${current.token}")
            put("X-Mes-Subsystem", "testw")
            put("Origin", BASE)
            put("Referer", referer)
            if (jar.isNotEmpty()) put("Cookie", CdzCookieJar.header(jar))
        }
    }

    private fun param(name: String): String {
        val query = pageUrl.substringAfter('?', "")
        return query.split('&')
            .firstOrNull { it.substringBefore('=') == name }
            ?.substringAfter('=', "")
            .orEmpty()
    }

    /** Повторяет запрос один раз после переустановки сессии при 401/403. */
    private suspend fun <T> withSessionRetry(
        call: suspend () -> retrofit2.Response<T>
    ): retrofit2.Response<T> {
        ensureSession()
        var response = call()
        if (response.code() == 401 || response.code() == 403) {
            response.errorBody()?.close()
            auth = null
            ensureSession()
            response = call()
        }
        persistCookies()
        return response
    }

    suspend fun challengeInfo(challenge: String): JSONObject =
        withContext(Dispatchers.IO) {
            val response = withSessionRetry {
                api.challengeInfo(challenge, headers(pageUrl))
            }
            if (!response.isSuccessful) {
                response.errorBody()?.close()
                throw CdzSolveException("Не удалось получить информацию о задании (HTTP ${response.code()}).")
            }
            JSONObject(response.body()?.string().orEmpty())
        }

    suspend fun startAttempt(challenge: String): JSONObject =
        withContext(Dispatchers.IO) {
            val personId = sessionManager.personId
            val actor = JSONObject()
                .put("objectType", "Agent")
                .put("account", JSONObject().put("name", "77:$personId"))
                .toString()
            val body = JSONObject()
                .put("actorParam", actor)
                .put("registrationParam", param("registration"))
                .put("activityIdParam", param("activityId").ifBlank { "$BASE/exam/challenge/$challenge" })
                .put("resultOverviewUrl", "$BASE/exam/challenge/$challenge/attempt/{attemptId}")
                .put(
                    "resultManagementUrl",
                    "$BASE/exam/challenge/$challenge/context/{assignmentContextId}/attempt/{attemptId}"
                )
                .put("context", param("context"))
                .put("contextCorrupted", false)
                .toString()
            val response = withSessionRetry {
                api.startAttempt(
                    challenge = challenge,
                    headers = headers(pageUrl),
                    body = body.toRequestBody("application/json".toMediaType())
                )
            }
            if (!response.isSuccessful) {
                response.errorBody()?.close()
                throw CdzSolveException("Не удалось начать попытку (HTTP ${response.code()}).")
            }
            JSONObject(response.body()?.string().orEmpty())
        }

    /** Один ответ уходит на сервер только явным действием «Сохранить». */
    suspend fun sendAnswer(taskId: Long, attemptId: Long, answer: JSONObject) =
        withContext(Dispatchers.IO) {
            val payload = JSONObject()
                .put("challenge_task_id", taskId)
                .put("challenge_attempt_id", attemptId)
                .put("answer", answer)
                .toString()
            val body = MultipartBody.Builder()
                .setType("multipart/form-data".toMediaType())
                .addFormDataPart(
                    "request",
                    "blob",
                    payload.toRequestBody("application/json".toMediaType())
                )
                .build()
            val response = withSessionRetry {
                api.sendAnswer(headers = headers(pageUrl), body = body)
            }
            if (!response.isSuccessful) {
                response.errorBody()?.close()
                throw CdzSolveException("Не удалось сохранить ответ (HTTP ${response.code()}).")
            }
            response.body()?.close()
        }

    suspend fun completeAttempt(challenge: String) = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("challenge_id", challenge.toIntOrNull() ?: 0)
            .toString()
        val response = withSessionRetry {
            api.completeAttempt(
                challenge = challenge,
                headers = headers(pageUrl),
                body = body.toRequestBody("application/json".toMediaType())
            )
        }
        if (!response.isSuccessful) {
            response.errorBody()?.close()
            throw CdzSolveException("Не удалось завершить попытку (HTTP ${response.code()}).")
        }
        response.body()?.close()
    }

    suspend fun attemptResult(challenge: String, attemptId: Long): JSONObject =
        withContext(Dispatchers.IO) {
            val response = withSessionRetry {
                api.resultRaw(challenge, attemptId, headers(pageUrl))
            }
            if (!response.isSuccessful) {
                response.errorBody()?.close()
                throw CdzSolveException("Не удалось получить результат (HTTP ${response.code()}).")
            }
            JSONObject(response.body()?.string().orEmpty())
        }

    /** История попыток: assignments/my -> context/{id}/result. */
    suspend fun attemptHistory(challenge: String): JSONObject =
        withContext(Dispatchers.IO) {
            val mine = withSessionRetry {
                api.assignmentsMy(challenge, headers(pageUrl))
            }
            if (!mine.isSuccessful) {
                mine.errorBody()?.close()
                throw CdzSolveException("Не удалось получить историю (HTTP ${mine.code()}).")
            }
            val mineJson = JSONObject(mine.body()?.string().orEmpty())
            val contextId = mineJson.optJSONObject("assignment")
                ?.optLong("assignment_context_id") ?: 0L
            val attempts = JSONArray()
            if (contextId > 0L) {
                val history = withSessionRetry {
                    api.assignmentContextResult(contextId, headers(pageUrl))
                }
                if (history.isSuccessful) {
                    val historyJson = JSONObject(history.body()?.string().orEmpty())
                    val results = historyJson.optJSONArray("user_results")
                    if (results != null) {
                        for (i in 0 until results.length()) {
                            val list = results.optJSONObject(i)?.optJSONArray("attempts") ?: continue
                            for (j in 0 until list.length()) {
                                list.optJSONObject(j)?.let { attempts.put(it) }
                            }
                        }
                    }
                } else {
                    history.errorBody()?.close()
                }
            }
            mineJson.put("attempts", attempts)
        }

    private fun parseRefreshPayload(raw: String): CdzRefreshPayload? {
        val text = raw.trim()
        if (text.isBlank()) return null
        if (looksLikeJwt(text)) return CdzRefreshPayload(accessTokenEom = text)
        return runCatching {
            val element = JsonParser.parseString(text)
            when {
                element.isJsonPrimitive && element.asJsonPrimitive.isString -> {
                    val value = element.asString.trim()
                    if (looksLikeJwt(value)) CdzRefreshPayload(accessTokenEom = value) else null
                }
                element.isJsonObject -> gson.fromJson(element, CdzRefreshPayload::class.java)
                else -> null
            }
        }.getOrNull()
    }

    private fun claimsOf(token: String): JsonObject {
        val part = token.substringAfter('.', "").substringBefore('.')
        if (part.isBlank()) return JsonObject()
        val padded = part + "=".repeat((4 - part.length % 4) % 4)
        return runCatching {
            val json = String(Base64.getUrlDecoder().decode(padded), Charsets.UTF_8)
            JsonParser.parseString(json).asJsonObject
        }.getOrDefault(JsonObject())
    }

    private fun profilesOf(claims: JsonObject): List<JsonObject> {
        val profiles = runCatching { claims.getAsJsonArray("prf") }.getOrNull()
            ?: return emptyList()
        return profiles.mapNotNull { profile ->
            if (profile.isJsonObject) profile.asJsonObject else null
        }
    }

    private fun JsonObject.string(key: String): String {
        val value = get(key) ?: return ""
        return if (value.isJsonPrimitive && value.asJsonPrimitive.isString) {
            value.asString.trim()
        } else {
            ""
        }
    }

    private fun looksLikeJwt(value: String): Boolean =
        value.count { it == '.' } == 2 && value.length > 40
}