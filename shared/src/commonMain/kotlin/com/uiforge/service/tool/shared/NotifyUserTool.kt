package com.uiforge.service.tool.shared

import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolContent
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult

import kotlinx.serialization.json.*
import com.uiforge.service.mcp.McpInteractionBridge

/**
 * 用户消息通知工具：向用户桌面应用推送即时轻量 Toast 提示
 */
class NotifyUserTool : ToolDefinition {

    override val name: String = "notify_user"

    override val description: String =
        "Push an instant lightweight toast notification to the desktop application. Useful for completion alerts, milestone updates, or status notices without blocking execution."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = true,
        idempotentHint = true
    )

    override val timeoutMs: Long = 10_000L

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {
            put("message", buildJsonObject {
                put("type", "string")
                put("description", "Notification text content to display to the user.")
            })
            put("type", buildJsonObject {
                put("type", "string")
                put("description", "Notification severity type: INFO (default), SUCCESS, WARNING, or ERROR.")
                put("enum", buildJsonArray {
                    add("INFO")
                    add("SUCCESS")
                    add("WARNING")
                    add("ERROR")
                })
            })
            put("durationMillis", buildJsonObject {
                put("type", "integer")
                put("description", "Optional: Toast display duration in milliseconds. Defaults to 3000.")
            })
        })
        put("required", buildJsonArray {
            add("message")
        })
    }

    override suspend fun execute(
        arguments: JsonObject,
        onProgress: ((progress: Float, message: String?) -> Unit)?
    ): ToolResult {
        val message = arguments["message"]?.jsonPrimitive?.contentOrNull
            ?: return ToolResult.error("参数 'message' 不能为空")
        val type = arguments["type"]?.jsonPrimitive?.contentOrNull ?: "INFO"
        val durationMillis = arguments["durationMillis"]?.jsonPrimitive?.longOrNull ?: 3000L

        val delivered = McpInteractionBridge.sendNotification(
            message = message,
            type = type,
            durationMillis = durationMillis
        )

        val responseJson = buildJsonObject {
            put("delivered", delivered)
            put("uiReachable", McpInteractionBridge.isUiReachable())
            put("message", message)
        }

        return ToolResult.success(responseJson.toString())
    }
}
