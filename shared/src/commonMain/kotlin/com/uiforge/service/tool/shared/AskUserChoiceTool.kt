package com.uiforge.service.tool.shared

import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolContent
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult

import kotlinx.serialization.json.*
import com.uiforge.service.mcp.McpInteractionBridge
import com.uiforge.service.mcp.McpJobManager

/**
 * 用户多选一抉择弹窗工具：向用户展示多个方案选项并等待选择
 */
class AskUserChoiceTool : ToolDefinition {

    override val name: String = "ask_user_choice"

    override val description: String =
        "Show a single-choice dialog to the user and wait for their selection. Prefer ask_user_question for richer option cards, recommendations, multi-select, and custom input."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = true,
        idempotentHint = true
    )

    override val timeoutMs: Long = Long.MAX_VALUE

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {
            put("title", buildJsonObject {
                put("type", "string")
                put("description", "Required: Choice dialog title.")
            })
            put("message", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Guidance or context description.")
            })
            put("options", buildJsonObject {
                put("type", "array")
                put("description", "Required: List of 2 to 8 option labels for the user to choose from.")
                put("items", buildJsonObject { put("type", "string") })
            })
            put("allowCancel", buildJsonObject {
                put("type", "boolean")
                put("description", "Optional: Allow the user to cancel, default true.")
            })
            put("timeoutSeconds", buildJsonObject {
                put("type", "integer")
                put("description", "Optional: Timeout in seconds, default 240.")
            })
            put("async", buildJsonObject {
                put("type", "boolean")
                put("description", "Optional: Run asynchronously and return a jobId immediately, default false.")
            })
        })
        put("required", buildJsonArray {
            add("title")
            add("options")
        })
    }

    override suspend fun execute(
        arguments: JsonObject,
        onProgress: ((progress: Float, message: String?) -> Unit)?
    ): ToolResult {
        val isAsync = arguments["async"]?.jsonPrimitive?.booleanOrNull ?: false
        if (isAsync) {
            val jobId = McpJobManager.submitJob(name) { progressReporter ->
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
        val title = arguments["title"]?.jsonPrimitive?.contentOrNull
            ?: return ToolResult.error("参数 'title' 不能为空")
        val message = arguments["message"]?.jsonPrimitive?.contentOrNull ?: ""
        val optionsArray = arguments["options"]?.jsonArray
            ?: return ToolResult.error("参数 'options' 不能为空且必须为数组")
        val options = optionsArray.mapNotNull { it.jsonPrimitive.contentOrNull }
        if (options.size < 2) {
            return ToolResult.error("选项列表至少需要提供 2 个候选方案")
        }
        val allowCancel = arguments["allowCancel"]?.jsonPrimitive?.booleanOrNull ?: true
        val timeoutMs = Long.MAX_VALUE

        onProgress?.invoke(0.2f, "正在向用户屏幕推送选项弹窗...")
        val result = McpInteractionBridge.requestChoice(
            title = title,
            message = message,
            options = options,
            allowCancel = allowCancel,
            timeoutMs = timeoutMs
        )

        val responseJson = buildJsonObject {
            put("selectedIndex", result.selectedIndex)
            put("selectedOption", result.selectedOption)
            put("reason", result.reason)
        }

        return ToolResult.success(responseJson.toString())
    }
}
