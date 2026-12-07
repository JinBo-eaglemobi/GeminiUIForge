package com.uiforge.service.ai

import com.uiforge.data.remote.ApiConfig
import com.uiforge.data.remote.NetworkClient
import com.uiforge.manager.ConfigManager
import com.uiforge.model.ai.AiModelInfo
import com.uiforge.utils.AppLogger
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.encodeURLParameter
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * 通用远端 AI 模型列表拉取服务。
 *
 * 负责向远端服务接口请求最新可用模型列表，并归一化为统一的 [AiModelInfo] 数据结构。
 * 当前内置支持 Gemini `v1beta/models` 接口（含分页拉取），后续可扩展多供应商适配器。
 */
class AiModelSyncService(
    private val configManager: ConfigManager = ConfigManager()
) {
    private val TAG = "AiModelSyncService"
    private val jsonParser = Json { ignoreUnknownKeys = true; isLenient = true }

    /**
     * 从远端拉取最新可用模型列表。
     *
     * @param explicitApiKey 显式传入的 API Key；为空时自动回退读取本地/全局配置
     * @param explicitBaseUrl 显式传入的接口基础地址；为空时自动回退读取配置或官方默认地址
     */
    suspend fun fetchModels(
        explicitApiKey: String? = null,
        explicitBaseUrl: String? = null
    ): Result<List<AiModelInfo>> {
        val apiKey = explicitApiKey?.trim()?.ifBlank { null }
            ?: configManager.loadKey("GEMINI_API_KEY")?.trim()?.ifBlank { null }
            ?: configManager.loadGlobalGeminiKey()?.trim()?.ifBlank { null }
            ?: return Result.failure(IllegalStateException("未配置 API Key，无法拉取远端模型列表"))

        val baseUrl = (explicitBaseUrl?.trim()?.ifBlank { null }
            ?: configManager.loadKey("GEMINI_BASE_URL")?.trim()?.ifBlank { null }
            ?: ApiConfig.BASE_URL).trimEnd('/')

        return try {
            val collected = mutableListOf<AiModelInfo>()
            var nextPageToken: String? = null
            var pageGuard = 0

            do {
                pageGuard++
                val pageQuery = if (!nextPageToken.isNullOrBlank()) {
                    "&pageToken=${nextPageToken.encodeURLParameter()}"
                } else ""
                val url = "$baseUrl/v1beta/models?pageSize=100$pageQuery&key=${apiKey.encodeURLParameter()}"

                val response = NetworkClient.shared.get(url)
                val body = response.bodyAsText()
                if (response.status.value !in 200..299) {
                    AppLogger.w(TAG, "拉取远端模型列表失败: status=${response.status.value}, body=${body.take(300)}")
                    return Result.failure(IllegalStateException("远端接口返回 ${response.status.value}"))
                }

                val root = jsonParser.parseToJsonElement(body).jsonObject
                val modelsArray = root["models"]?.jsonArray
                modelsArray?.forEach { element ->
                    parseGeminiModelElement(element.jsonObject)?.let { collected.add(it) }
                }
                nextPageToken = root["nextPageToken"]?.jsonPrimitive?.content?.ifBlank { null }
            } while (!nextPageToken.isNullOrBlank() && pageGuard < 10)

            val deduplicated = collected.distinctBy { it.modelName }
            if (deduplicated.isEmpty()) {
                return Result.failure(IllegalStateException("远端未返回任何可用模型"))
            }

            AppLogger.i(TAG, "✅ 成功从远端拉取 ${deduplicated.size} 个最新模型")
            Result.success(deduplicated)
        } catch (e: Exception) {
            AppLogger.w(TAG, "拉取远端模型列表异常: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * 解析单条 Gemini `models.list` JSON 节点为通用 [AiModelInfo]
     */
    private fun parseGeminiModelElement(obj: kotlinx.serialization.json.JsonObject): AiModelInfo? {
        val rawName = obj["name"]?.jsonPrimitive?.content ?: return null
        val modelName = rawName.removePrefix("models/").trim()
        if (modelName.isBlank()) return null

        val displayName = obj["displayName"]?.jsonPrimitive?.content?.trim().orEmpty().ifBlank { modelName }
        val description = obj["description"]?.jsonPrimitive?.content
            ?.replace("\r\n", " ")
            ?.replace("\n", " ")
            ?.trim()
            .orEmpty()
        val methods = obj["supportedGenerationMethods"]?.jsonArray
            ?.mapNotNull { it.jsonPrimitive.content.trim().ifBlank { null } }
            ?: emptyList()

        val version = obj["version"]?.jsonPrimitive?.content?.trim().orEmpty()
        val baseModelId = obj["baseModelId"]?.jsonPrimitive?.content?.trim().orEmpty()
        val inputTokenLimit = obj["inputTokenLimit"]?.jsonPrimitive?.longOrNull ?: 0L
        val outputTokenLimit = obj["outputTokenLimit"]?.jsonPrimitive?.longOrNull ?: 0L
        val temperature = obj["temperature"]?.jsonPrimitive?.floatOrNull
        val maxTemperature = obj["maxTemperature"]?.jsonPrimitive?.floatOrNull
        val topP = obj["topP"]?.jsonPrimitive?.floatOrNull
        val topK = obj["topK"]?.jsonPrimitive?.intOrNull

        val supportsThinking = obj["thinking"]?.jsonPrimitive?.booleanOrNull
            ?: (description.contains("thinking", ignoreCase = true) ||
                description.contains("reasoning", ignoreCase = true) ||
                modelName.contains("thinking", ignoreCase = true))

        return AiModelInfo(
            modelName = modelName,
            displayName = displayName,
            description = description,
            provider = "gemini",
            supportedMethods = methods,
            version = version,
            baseModelId = baseModelId,
            inputTokenLimit = inputTokenLimit,
            outputTokenLimit = outputTokenLimit,
            temperature = temperature,
            maxTemperature = maxTemperature,
            topP = topP,
            topK = topK,
            supportsThinking = supportsThinking
        )
    }
}
