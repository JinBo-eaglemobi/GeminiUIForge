package com.uiforge.service.tool.shared

import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolContent
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult

import kotlinx.serialization.json.*
import com.uiforge.manager.ConfigManager
import com.uiforge.model.ai.AiModelRole
import com.uiforge.service.GeminiClient
import com.uiforge.service.ai.AiModelRegistry
import com.uiforge.service.ai.GeminiChatEngine
import com.uiforge.service.ai.GeminiChatRequest
import com.uiforge.service.ai.GeminiGenerationConfig

/**
 * AI 直调工具：使用应用程序已配置的 Gemini 密钥直接进行纯文本推理调用
 * 零接触任何工程与模板文件，不改变应用程序状态
 */
class InvokeAiTextTool(
    private val configManager: ConfigManager = ConfigManager(),
    private val chatEngine: GeminiChatEngine = GeminiChatEngine()
) : ToolDefinition {

    override val name: String = "invoke_ai_text"

    override val description: String =
        "Invoke Gemini text inference directly using the configured API key without modifying any project files or app state."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = false,
        openWorldHint = true
    )

    override val timeoutMs: Long = 120_000L

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {
            put("prompt", buildJsonObject {
                put("type", "string")
                put("description", "Required: User prompt or text to process.")
            })
            put("systemPrompt", buildJsonObject {
                put("type", "string")
                put("description", "Optional: System instruction.")
            })
            put("model", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Gemini model name. Defaults to system fast text model.")
            })
            put("temperature", buildJsonObject {
                put("type", "number")
                put("description", "Optional: Sampling temperature (0.0 ~ 2.0), default 0.7.")
            })
            put("async", buildJsonObject {
                put("type", "boolean")
                put("description", "Optional: Run asynchronously and return jobId, default true.")
            })
        })
        put("required", buildJsonArray {
            add("prompt")
        })
    }

    override suspend fun execute(
        arguments: JsonObject,
        onProgress: ((progress: Float, message: String?) -> Unit)?
    ): ToolResult {
        val isAsync = arguments["async"]?.jsonPrimitive?.booleanOrNull ?: true
        if (isAsync) {
            val jobId = com.uiforge.service.mcp.McpJobManager.submitJob(name) { progressReporter ->
                executeInternal(arguments, progressReporter)
            }
            val initialJson = buildJsonObject {
                put("success", true)
                put("jobId", jobId)
                put("status", "PENDING")
                put("message", "任务已提交至后台异步执行，请调用 'get_job_status' 配合 waitSeconds 参数进行长轮询获取进度与结果")
            }.toString()
            return ToolResult.text(initialJson)
        }
        return executeInternal(arguments, onProgress)
    }

    private suspend fun executeInternal(
        arguments: JsonObject,
        onProgress: ((progress: Float, message: String?) -> Unit)?
    ): ToolResult {
        val prompt = arguments["prompt"]?.jsonPrimitive?.contentOrNull
            ?: return ToolResult.error("参数 'prompt' 不能为空")
        val systemPrompt = arguments["systemPrompt"]?.jsonPrimitive?.contentOrNull
        val model = arguments["model"]?.jsonPrimitive?.contentOrNull?.ifBlank { null }
            ?: AiModelRegistry.getDefaultModelId(AiModelRole.FAST)
        val temperature = arguments["temperature"]?.jsonPrimitive?.doubleOrNull ?: 0.7

        onProgress?.invoke(0.1f, "正在读取已配置的 Gemini 凭据...")
        val apiKey = configManager.loadKey("GEMINI_API_KEY")?.ifBlank { null }
            ?: configManager.loadGlobalGeminiKey()?.ifBlank { null }
            ?: return ToolResult.error("本地未配置 Gemini API Key，请先在应用设置中填写 GEMINI_API_KEY 或配置环境变量")

        onProgress?.invoke(0.3f, "正在向 Gemini 发起生成推理 ($model)...")

        return try {
            val resolvedModel = AiModelRegistry.resolveOrFallback(
                name = model,
                fallbackRole = AiModelRole.FAST
            )

            val request = GeminiChatRequest(
                apiKey = apiKey,
                model = resolvedModel,
                prompt = prompt,
                systemInstruction = systemPrompt,
                generationConfig = GeminiGenerationConfig(
                    temperature = temperature
                )
            )

            val result = chatEngine.executeChat(
                request = request,
                onChunk = { _ ->
                    onProgress?.invoke(0.6f, "正在流式生成...")
                }
            )

            val resultJson = buildJsonObject {
                put("model", model)
                put("text", result.text)
                if (result.thoughtText != null) {
                    put("thinking", result.thoughtText)
                }
                put("length", result.text.length)
            }
            ToolResult.success(resultJson.toString())
        } catch (e: Exception) {
            ToolResult.error("调用 Gemini 失败: ${e.message}")
        }
    }
}

