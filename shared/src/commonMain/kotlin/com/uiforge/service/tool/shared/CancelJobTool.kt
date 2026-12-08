package com.uiforge.service.tool.shared

import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolContent
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import com.uiforge.service.mcp.McpJobManager

/**
 * 取消后台异步长任务工具
 */
class CancelJobTool : ToolDefinition {

    override val name: String = "cancel_job"

    override val description: String =
        "Cancel a running asynchronous background job by jobId."

    override val annotations: ToolAnnotations = ToolAnnotations(
        destructiveHint = true
    )

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {
            put("jobId", buildJsonObject {
                put("type", "string")
                put("description", "Required: Target job ID to cancel.")
            })
        })
        put("required", buildJsonArray {
            add(kotlinx.serialization.json.JsonPrimitive("jobId"))
        })
    }

    override suspend fun execute(
        arguments: JsonObject,
        onProgress: ((progress: Float, message: String?) -> Unit)?
    ): ToolResult {
        val jobId = arguments["jobId"]?.jsonPrimitive?.content
            ?: return ToolResult.error("缺少必需参数: jobId")

        val cancelled = McpJobManager.cancelJob(jobId)
        return if (cancelled) {
            ToolResult.success("作业 [$jobId] 已成功发送取消信号")
        } else {
            ToolResult.error("作业 [$jobId] 不存在或已处于完成/终止状态，无法取消")
        }
    }
}

