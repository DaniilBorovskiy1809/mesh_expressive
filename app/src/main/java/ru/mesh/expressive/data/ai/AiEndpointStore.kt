package ru.mesh.expressive.data.ai

import com.google.gson.Gson
import ru.mesh.expressive.data.local.SessionManager
import java.util.UUID

/**
 * Хранит OpenAI-совместимые API в тех же зашифрованных prefs, что и токены
 * сессии. Отдельный слой хранения не нужен.
 */
class AiEndpointStore(private val sessionManager: SessionManager) {
    private val gson = Gson()

    fun load(): AiEndpointConfig {
        val raw = sessionManager.aiEndpointsJson
        if (raw.isNullOrBlank()) return AiEndpointConfig()
        return runCatching {
            gson.fromJson(raw, AiEndpointConfig::class.java) ?: AiEndpointConfig()
        }.getOrDefault(AiEndpointConfig()).sanitized()
    }

    fun save(config: AiEndpointConfig): AiEndpointConfig {
        val clean = config.sanitized()
        sessionManager.aiEndpointsJson = gson.toJson(clean)
        return clean
    }

    fun activeReadyEndpoint(): AiEndpoint? = load().activeReadyEndpoint()

    fun upsert(endpoint: AiEndpoint): AiEndpointConfig {
        val id = endpoint.id.ifBlank { UUID.randomUUID().toString() }
        return save(load().withEndpoint(endpoint.copy(id = id)))
    }

    fun delete(id: String): AiEndpointConfig =
        save(load().withoutEndpoint(id))

    fun setActive(id: String): AiEndpointConfig =
        save(load().withActive(id))

    private fun AiEndpointConfig.sanitized(): AiEndpointConfig {
        val seen = linkedSetOf<String>()
        val clean = endpoints.mapNotNull { raw ->
            val endpoint = raw.normalized()
            if (endpoint.id.isBlank() || !seen.add(endpoint.id)) return@mapNotNull null
            endpoint
        }
        val cleanActive = activeId?.takeIf { id -> clean.any { it.id == id } }
            ?: clean.firstOrNull { it.isReady() }?.id
            ?: clean.firstOrNull()?.id
        return copy(endpoints = clean, activeId = cleanActive)
    }
}
