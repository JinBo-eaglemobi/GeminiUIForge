package com.uiforge.service.tool.shared

import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolContent
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult

import kotlinx.serialization.json.*
import com.uiforge.service.mcp.McpInteractionBridge
import com.uiforge.service.mcp.McpJobManager

/**
 * 询问确认弹窗工具：向真实用户弹出确认弹窗并挂起等待人工决策
 */
class AskUserConfirmationTool : ToolDefinition {

    override val name: String = "ask_user_confirmation"

    override val description: String =
        "Show a confirmation dialog to the user and wait for explicit approval before destructive or major operations (deleting templates, resetting configs, batch generation). Returns denied on timeout or unreachable UI."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = true,
        idempotentHint = true
    )

    override val timeoutMs: Long = Long.MAX_VALUE // 无限挂起等待用户真实决策

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {
            put("title", buildJsonObject {
                put("type", "string")
                put("description", "Required: Confirmation dialog title.")
            })
            put("message", buildJsonObject {
                put("type", "string")
                put("description", "Required: Detailed explanation of the operation and its impact.")
            })
            put("isDestructive", buildJsonObject {
                put("type", "boolean")
                put("description", "Optional: Highlights confirm button in warning red when true, default false.")
            })
            put("confirmText", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Custom confirm button label.")
            })
            put("dismissText", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Custom cancel button label.")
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
            add("message")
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
        val message = arguments["message"]?.jsonPrimitive?.contentOrNull
            ?: return ToolResult.error("参数 'message' 不能为空")
        val isDestructive = arguments["isDestructive"]?.jsonPrimitive?.booleanOrNull ?: false
        val confirmText = arguments["confirmText"]?.jsonPrimitive?.contentOrNull ?: "允许执行"
        val dismissText = arguments["dismissText"]?.jsonPrimitive?.contentOrNull ?: "拒绝"
        val timeoutMs = Long.MAX_VALUE

        onProgress?.invoke(0.2f, "正在向用户屏幕推送确认弹窗...")
        val result = McpInteractionBridge.requestConfirmation(
            title = title,
            message = message,
            confirmText = confirmText,
            dismissText = dismissText,
            isDestructive = isDestructive,
            timeoutMs = timeoutMs
        )

        val responseJson = buildJsonObject {
            put("approved", result.approved)
            put("reason", result.reason)
            put("details", when (result.reason) {
                "user_confirmed" -> "用户在界面上明确点击了确认授权"
                "user_rejected" -> "用户在界面上主动点击了拒绝或关闭"
                "timeout" -> "等待用户授权超时（默认判定为拒绝）"
                "ui_unreachable" -> "应用程序前台窗口未就绪或未处于可交互状态"
                else -> result.reason
            })
        }

        return if (result.approved) {
            ToolResult.success(responseJson.toString())
        } else {
            // 返回正常 JSON，但 approved 为 false
            ToolResult.text(responseJson.toString(), isError = false)
        }
    }
}
