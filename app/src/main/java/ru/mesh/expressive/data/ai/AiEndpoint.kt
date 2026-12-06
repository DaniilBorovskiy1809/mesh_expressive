package ru.mesh.expressive.data.ai

import com.google.gson.annotations.SerializedName

/**
 * Один OpenAI-совместимый endpoint.
 *
 * [baseUrl] хранится уже нормализованным: без хвостового `/`, без
 * `/chat/completions` и `/models`. Ключ и модель не имеют значений по
 * умолчанию: пока пользователь их не указал, endpoint не считается готовым.
 */
data class AiEndpoint(
    @SerializedName("id") val id: String = "",
    @SerializedName("name") val name: String = "",
    @SerializedName("base_url") val baseUrl: String = "",
    @SerializedName("api_key") val apiKey: String = "",
    @SerializedName("model") val model: String = "",
)

data class AiEndpointConfig(
    @SerializedName("endpoints") val endpoints: List<AiEndpoint> = emptyList(),
    @SerializedName("active_id") val activeId: String? = null,
)

/**
 * Приводит адрес к виду, пригодному для Retrofit `baseUrl`.
 *
 * Полный адрес `.../chat/completions` или `.../models` тоже принимается:
 * пользователь может скопировать его из документации провайдера.
 */
fun normalizeAiBaseUrl(raw: String): String {
    var value = raw.trim()
    if (value.isBlank()) return ""
    if (!value.startsWith("http://", ignoreCase = true) &&
        !value.startsWith("https://", ignoreCase = true)
    ) {
        value = "https://$value"
    }
    value = value.trimEnd('/')
    val suffix = when {
        value.endsWith("/chat/completions", ignoreCase = true) -> "/chat/completions"
        value.endsWith("/models", ignoreCase = true) -> "/models"
        else -> null
    }
    if (suffix != null) value = value.dropLast(suffix.length).trimEnd('/')
    return value
}

fun AiEndpoint.normalized(): AiEndpoint = copy(
    name = name.trim(),
    baseUrl = normalizeAiBaseUrl(baseUrl),
    apiKey = apiKey.trim(),
    model = model.trim(),
)

fun AiEndpoint.isReady(): Boolean =
    id.isNotBlank() && baseUrl.isNotBlank() && model.isNotBlank()

/**
 * Активный endpoint нужен кнопке молнии в ЦДЗ. Если он выбран, но модель
 * ещё не заполнена, кнопка не должна появляться.
 */
fun AiEndpointConfig.activeReadyEndpoint(): AiEndpoint? {
    val active = activeId?.let { id -> endpoints.firstOrNull { it.id == id } }
        ?: endpoints.firstOrNull()
    return active?.takeIf { it.isReady() }
}

fun AiEndpointConfig.withEndpoint(endpoint: AiEndpoint): AiEndpointConfig {
    val normalized = endpoint.normalized()
    if (normalized.id.isBlank()) return this
    val existingIndex = endpoints.indexOfFirst { it.id == normalized.id }
    val updated = if (existingIndex >= 0) {
        endpoints.toMutableList().also { it[existingIndex] = normalized }
    } else {
        endpoints + normalized
    }
    val nextActive = when {
        activeId != null && updated.any { it.id == activeId } -> activeId
        updated.size == 1 -> normalized.id
        else -> activeId
    }
    return copy(endpoints = updated, activeId = nextActive)
}

fun AiEndpointConfig.withoutEndpoint(id: String): AiEndpointConfig {
    val updated = endpoints.filterNot { it.id == id }
    val nextActive = when {
        updated.isEmpty() -> null
        activeId == id || activeId == null -> updated.firstOrNull { it.isReady() }?.id
            ?: updated.first().id
        else -> activeId
    }
    return copy(endpoints = updated, activeId = nextActive)
}

fun AiEndpointConfig.withActive(id: String): AiEndpointConfig =
    if (endpoints.any { it.id == id }) copy(activeId = id) else this
