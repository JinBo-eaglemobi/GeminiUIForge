package com.uiforge.service.tool.shared

import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolContent
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import com.uiforge.service.mcp.McpJobManager
import com.uiforge.service.mcp.McpJobState

/**
 * 异步作业状态与长轮询查询工具
 */
class GetJobStatusTool : ToolDefinition {

    override val name: String = "get_job_status"

    override val description: String =
        "Query asynchronous background job status and artifacts with adaptive server-side long polling (default 25s, max 45s)."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = true,
        idempotentHint = true
    )

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {
            put("jobId", buildJsonObject {
                put("type", "string")
                put("description", "Required: Unique job ID returned when submitting an async task.")
            })
            put("waitSeconds", buildJsonObject {
                put("type", "integer")
                put("description", "Optional: Server-side long-polling wait seconds (0 = return immediately; default 25, max 45).")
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

        val waitSeconds = arguments["waitSeconds"]?.jsonPrimitive?.intOrNull

        val pair = McpJobManager.awaitJob(jobId, waitSeconds)
            ?: return ToolResult.error("未找到指定的作业或该作业记录已过期: $jobId")

        val (snapshot, originalResult) = pair

        // 如果任务已成功完成且有产物，将状态摘要与多模态产物合并输出
        return if (snapshot.state == McpJobState.COMPLETED && originalResult != null) {
            val statusSummaryText = "【异步作业已完成】${snapshot.jobId} (耗时: ${snapshot.durationMs}ms)"
            val combinedContents = buildList {
                add(ToolContent.Text(statusSummaryText))
                addAll(originalResult.content)
            }
            ToolResult(combinedContents, isError = false)
        } else if (snapshot.state == McpJobState.FAILED) {
            ToolResult.error("异步作业执行失败 [${snapshot.jobId}]: ${snapshot.error ?: snapshot.stageMessage}")
        } else if (snapshot.state == McpJobState.CANCELLED) {
            ToolResult.error("异步作业已被取消 [${snapshot.jobId}]")
        } else {
            // 仍在运行中（PENDING / RUNNING）
            val jsonText = com.uiforge.utils.looseJson.encodeToString(
                JsonObject.serializer(),
                snapshot.toJson()
            )
            ToolResult.success(jsonText)
        }
    }
}

