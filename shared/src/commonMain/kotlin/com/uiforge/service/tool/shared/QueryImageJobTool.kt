package com.uiforge.service.tool.shared

import kotlinx.serialization.json.*
import com.uiforge.service.job.ImageJobManager
import com.uiforge.service.job.ImageJobStatus
import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult

/**
 * 异步生图状态与产物查询工具 (Query Image Job Tool)
 *
 * 供 AI 智能体与 MCP 客户端通过 jobId 实时轮询异步生图进度、耗时与最终图像产物。
 */
class QueryImageJobTool : ToolDefinition {

    override val name: String = "query_image_job"

    override val description: String =
        "Query the live status and output of an asynchronous image generation job by jobId. Returns progress while running, image output and dimensions on success, or error details on failure."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = true,
        destructiveHint = false,
        openWorldHint = false
    )

    override val timeoutMs: Long = 10_000L

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {
            put("jobId", buildJsonObject {
                put("type", "string")
                put("description", "Unique async image job ID returned by generate_image (e.g. 'img_job_1794187939_123456').")
            })
        })
        put("required", buildJsonArray {
            add("jobId")
        })
    }

    override suspend fun execute(
        arguments: JsonObject,
        onProgress: ((progress: Float, message: String?) -> Unit)?
    ): ToolResult {
        val jobId = arguments["jobId"]?.jsonPrimitive?.contentOrNull
            ?: return ToolResult.error("参数 'jobId' 不能为空")

        val record = ImageJobManager.getJob(jobId)
            ?: return ToolResult.error("未找到指定的生图任务 [jobId: $jobId]，可能任务已过期或未成功提交")

        return when (record.status) {
            ImageJobStatus.SUBMITTED, ImageJobStatus.RUNNING -> {
                val runningJson = buildJsonObject {
                    put("status", "RUNNING")
                    put("jobId", record.jobId)
                    put("progress", record.progress)
                    put("elapsedSeconds", record.elapsedSeconds)
                    put("statusMessage", record.statusMessage)
                    put("message", "AI 生图正在生成中（${record.statusMessage}），已耗时 ${record.elapsedSeconds} 秒。请稍后继续调用 query_image_job 轮询，未确认完成前禁止执行后续依赖任务。")
                }
                ToolResult.text(runningJson.toString())
            }

            ImageJobStatus.SUCCESS -> {
                val base64 = record.base64Data ?: ""
                val mime = record.mimeType ?: "image/png"
                val resultMessage = buildString {
                    append("🎉 AI 独立文生图生成成功！\n")
                    append("🆔 任务ID: ${record.jobId}\n")
                    append("🎨 提示词: ${record.prompt}\n")
                    append("📐 画面规格: ${record.width.toInt()}x${record.height.toInt()}\n")
                    append("⏱️ 总耗时: ${record.elapsedSeconds} 秒\n")
                    if (record.savedRelativePath != null) {
                        append("📁 素材库归档: `${record.savedRelativePath}`\n")
                    } else {
                        append("💾 内存模式: 图片数据已完整持久化于会话日志中，可通过操作栏按需存入素材库。")
                    }
                }

                ToolResult.image(
                    base64Data = base64,
                    mimeType = mime,
                    message = resultMessage
                )
            }

            ImageJobStatus.FAILED -> {
                ToolResult.error("生图任务执行失败 [jobId: ${record.jobId}]: ${record.errorMessage ?: "未知错误"}")
            }
        }
    }
}
