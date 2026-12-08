package com.uiforge.service.tool.shared

import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolContent
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult

import kotlinx.serialization.json.*
import com.uiforge.manager.PromptManager
import com.uiforge.utils.LocalFileStorage

/**
 * 保存或覆盖提示词工具
 */
class SavePromptTool(
    private val promptManager: PromptManager = PromptManager(LocalFileStorage())
) : ToolDefinition {

    override val name: String = "save_prompt"

    override val description: String =
        "Save or update the content of a specified AI prompt or spec template. Persists immediately to local external storage (~/.uiforge/prompts/) and takes effect for all subsequent tasks."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = false,
        idempotentHint = true
    )

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {
            put("id", buildJsonObject {
                put("type", "string")
                put("description", "Prompt template ID to update (e.g. 'analyze_template', 'IMAGE_TO_UI_SPEC').")
            })
            put("content", buildJsonObject {
                put("type", "string")
                put("description", "New complete prompt or spec text content (must not be blank).")
            })
        })
        put("required", buildJsonArray {
            add("id")
            add("content")
        })
    }

    override suspend fun execute(
        arguments: JsonObject,
        onProgress: ((progress: Float, message: String?) -> Unit)?
    ): ToolResult {
        val id = arguments["id"]?.jsonPrimitive?.contentOrNull
            ?: return ToolResult.error("参数 'id' 不能为空")
        val content = arguments["content"]?.jsonPrimitive?.contentOrNull
            ?: return ToolResult.error("参数 'content' 不能为空")

        if (content.isBlank()) {
            return ToolResult.error("提示词内容不能为空白字符串")
        }

        val meta = promptManager.promptMetas.find { it.id == id }
            ?: return ToolResult.error("未找到标识符为 '$id' 的提示词模板。请调用 list_prompts 查看有效列表。")

        onProgress?.invoke(0.3f, "正在写入外部本地存储...")
        val success = promptManager.savePrompt(id, content)

        if (!success) {
            return ToolResult.error("保存提示词 [$id] 到本地磁盘失败，请检查文件系统写权限")
        }

        val isCustomized = try {
            promptManager.isCustomized(id)
        } catch (_: Exception) {
            true
        }

        val resultJson = buildJsonObject {
            put("id", meta.id)
            put("displayName", meta.displayNameZh)
            put("fileName", meta.fileName)
            put("saved", true)
            put("isCustomized", isCustomized)
            put("length", content.length)
        }

        return ToolResult.success(resultJson.toString())
    }
}

