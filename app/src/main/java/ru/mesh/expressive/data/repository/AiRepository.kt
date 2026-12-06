package ru.mesh.expressive.data.repository

import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import ru.mesh.expressive.data.ai.AiChatMessage
import ru.mesh.expressive.data.ai.AiChatRequest
import ru.mesh.expressive.data.ai.AiEndpoint
import ru.mesh.expressive.data.ai.AiErrorEnvelope
import ru.mesh.expressive.data.ai.contentText
import ru.mesh.expressive.data.ai.extractAiModelIds
import ru.mesh.expressive.data.ai.normalizeAiBaseUrl
import ru.mesh.expressive.data.remote.AiApiService
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class AiRequestException(message: String) : Exception(message)

/**
 * Клиент сторонних OpenAI-совместимых API.
 *
 * Сеть — Retrofit + Gson. Ключ не логируется и не попадает в тексты ошибок.
 */
class AiRepository(
    private val gson: Gson = Gson(),
    private val httpClient: OkHttpClient = defaultHttpClient(),
) {
    private val services = ConcurrentHashMap<String, AiApiService>()

    suspend fun listModels(endpoint: AiEndpoint): Result<List<String>> = withContext(Dispatchers.IO) {
        try {
            val response = service(endpoint).listModels(authorization(endpoint))
            if (!response.isSuccessful) {
                return@withContext Result.failure(AiRequestException(httpError(response)))
            }
            Result.success(extractAiModelIds(response.body()))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Result.failure(failure.asAiException())
        }
    }

    suspend fun complete(
        endpoint: AiEndpoint,
        userPrompt: String,
        systemPrompt: String = DEFAULT_SYSTEM_PROMPT,
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val response = service(endpoint).chat(
                authorization = authorization(endpoint),
                request = AiChatRequest(
                    model = endpoint.model.trim(),
                    messages = listOf(
                        AiChatMessage(role = "system", content = systemPrompt),
                        AiChatMessage(role = "user", content = userPrompt),
                    ),
                ),
            )
            if (!response.isSuccessful) {
                return@withContext Result.failure(AiRequestException(httpError(response)))
            }
            val body = response.body()
                ?: return@withContext Result.failure(AiRequestException("Пустой ответ API."))
            body.error?.message?.takeIf { it.isNotBlank() }?.let {
                return@withContext Result.failure(AiRequestException(it))
            }
            val text = body.choices.firstOrNull()?.message?.content?.contentText()
                ?: body.choices.firstOrNull()?.text
            if (text.isNullOrBlank()) {
                Result.failure(AiRequestException("Модель вернула пустой ответ."))
            } else {
                Result.success(text.trim())
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Result.failure(failure.asAiException())
        }
    }

    private fun service(endpoint: AiEndpoint): AiApiService {
        val baseUrl = normalizeAiBaseUrl(endpoint.baseUrl).trimEnd('/') + "/"
        return services.getOrPut(baseUrl) {
            Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(httpClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()
                .create(AiApiService::class.java)
        }
    }

    private fun authorization(endpoint: AiEndpoint): String? =
        endpoint.apiKey.trim().takeIf { it.isNotBlank() }?.let { "Bearer $it" }

    private fun httpError(response: Response<*>): String {
        val raw = runCatching { response.errorBody()?.string().orEmpty() }.getOrDefault("")
        val parsed = runCatching { gson.fromJson(raw, AiErrorEnvelope::class.java) }.getOrNull()
        val message = parsed?.error?.message
            ?.takeIf { it.isNotBlank() }
            ?: parsed?.message?.takeIf { it.isNotBlank() }
        return message ?: "HTTP ${response.code()}"
    }

    private fun Exception.asAiException(): AiRequestException {
        if (this is AiRequestException) return this
        val message = message?.takeIf { it.isNotBlank() } ?: javaClass.simpleName
        return AiRequestException(message)
    }

    companion object {
        private const val DEFAULT_SYSTEM_PROMPT =
            "Ты решаешь задания ЦДЗ. Внимательно прочитай условие и варианты. " +
                "Верни только валидный JSON в формате из сообщения пользователя, без пояснений."

        private fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(180, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .callTimeout(240, TimeUnit.SECONDS)
            .build()
    }
}
