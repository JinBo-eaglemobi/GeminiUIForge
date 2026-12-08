package com.uiforge.service.tool.shared

import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolContent
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult

import kotlinx.serialization.json.*
import com.uiforge.manager.PromptManager
import com.uiforge.utils.LocalFileStorage

/**
 * 列出所有 AI 提示词与规范模板清单及定制状态工具
 */
class ListPromptsTool(
    private val promptManager: PromptManager = PromptManager(LocalFileStorage())
) : ToolDefinition {

    override val name: String = "list_prompts"

    override val description: String =
        "List all registered AI prompt templates, system tuning instructions, and component spec metadata, including each template's unique id, display name, purpose description, and customization status."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = true,
        idempotentHint = true
    )

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {})
    }

    override suspend fun execute(
        arguments: JsonObject,
        onProgress: ((progress: Float, message: String?) -> Unit)?
    ): ToolResult {
        onProgress?.invoke(0.3f, "正在读取提示词元数据与自定义状态...")
        val promptsArray = buildJsonArray {
            promptManager.promptMetas.forEach { meta ->
                val isCustomized = try {
                    promptManager.isCustomized(meta.id)
                } catch (_: Exception) {
                    false
                }
                val hasPhysicalFile = try {
                    promptManager.hasPhysicalExternalFile(meta.id)
                } catch (_: Exception) {
                    false
                }

                add(buildJsonObject {
                    put("id", meta.id)
                    put("displayName", meta.displayNameZh)
                    put("description", meta.descZh)
                    put("fileName", meta.fileName)
                    put("isMarkdown", meta.isMarkdown)
                    put("isCustomized", isCustomized)
                    put("hasExternalOverride", hasPhysicalFile)
                })
            }
        }

        val resultJson = buildJsonObject {
            put("count", promptManager.promptMetas.size)
            put("prompts", promptsArray)
        }

        return ToolResult.success(resultJson.toString())
    }
}

