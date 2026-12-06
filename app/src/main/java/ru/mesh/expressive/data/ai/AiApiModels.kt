package ru.mesh.expressive.data.ai

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName

data class AiChatMessage(
    @SerializedName("role") val role: String,
    @SerializedName("content") val content: String,
)

data class AiChatRequest(
    @SerializedName("model") val model: String,
    @SerializedName("messages") val messages: List<AiChatMessage>,
    @SerializedName("stream") val stream: Boolean = false,
)

data class AiChatResponse(
    @SerializedName("choices") val choices: List<AiChatChoice> = emptyList(),
    @SerializedName("error") val error: AiApiError? = null,
)

data class AiChatChoice(
    @SerializedName("message") val message: AiChatMessageResponse? = null,
    @SerializedName("text") val text: String? = null,
)

/** Один SSE-чанк `chat.completion.chunk`. */
data class AiChatStreamChunk(
    @SerializedName("choices") val choices: List<AiChatStreamChoice> = emptyList(),
    @SerializedName("error") val error: AiApiError? = null,
)

data class AiChatStreamChoice(
    @SerializedName("delta") val delta: AiChatMessageResponse? = null,
    @SerializedName("message") val message: AiChatMessageResponse? = null,
    @SerializedName("text") val text: String? = null,
    @SerializedName("finish_reason") val finishReason: String? = null,
)

data class AiChatMessageResponse(
    @SerializedName("role") val role: String? = null,
    @SerializedName("content") val content: JsonElement? = null,
)

data class AiApiError(
    @SerializedName("message") val message: String? = null,
)

data class AiErrorEnvelope(
    @SerializedName("error") val error: AiApiError? = null,
    @SerializedName("message") val message: String? = null,
)

/** Текст ответа: строка или массив частей `{ "type": "text", "text": "..." }`. */
fun JsonElement?.contentText(): String? {
    val value = this ?: return null
    if (value.isJsonPrimitive) {
        return value.asString.takeIf { it.isNotBlank() }
    }
    if (value.isJsonArray) {
        val parts = value.asJsonArray.mapNotNull { part ->
            when {
                part.isJsonPrimitive -> part.asString
                part.isJsonObject -> part.asJsonObject.stringOrNull("text")
                    ?: part.asJsonObject.stringOrNull("content")
                else -> null
            }?.takeIf { it.isNotBlank() }
        }
        return parts.joinToString("\n").takeIf { it.isNotBlank() }
    }
    if (value.isJsonObject) {
        return value.asJsonObject.stringOrNull("text")
            ?: value.asJsonObject.stringOrNull("content")
    }
    return null
}

/**
 * Разбирает ответ `GET /models` у разных OpenAI-совместимых серверов:
 * `{data:[...]}`, `{models:[...]}`, просто массив или массив строк.
 */
fun extractAiModelIds(root: JsonElement?): List<String> {
    val value = root ?: return emptyList()
    val array = when {
        value.isJsonArray -> value.asJsonArray
        value.isJsonObject -> {
            val obj = value.asJsonObject
            when {
                obj.get("data")?.isJsonArray == true -> obj.getAsJsonArray("data")
                obj.get("models")?.isJsonArray == true -> obj.getAsJsonArray("models")
                else -> null
            }
        }
        else -> null
    } ?: return emptyList()

    return array.mapNotNull { item ->
        when {
            item.isJsonPrimitive -> item.asString
            item.isJsonObject -> item.asJsonObject.stringOrNull("id")
                ?: item.asJsonObject.stringOrNull("name")
            else -> null
        }?.trim()?.takeIf { it.isNotBlank() }
    }.distinct()
}

private fun JsonObject.stringOrNull(key: String): String? {
    val value = get(key) ?: return null
    return if (value.isJsonPrimitive) value.asString else null
}
