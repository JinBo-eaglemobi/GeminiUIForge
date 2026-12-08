package com.uiforge.service.tool.shared

import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolContent
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult

import kotlinx.serialization.json.*
import com.uiforge.manager.PromptManager
import com.uiforge.utils.LocalFileStorage

/**
 * 获取指定提示词的完整文本工具
 */
class GetPromptTool(
    private val promptManager: PromptManager = PromptManager(LocalFileStorage())
) : ToolDefinition {

    override val name: String = "get_prompt"

    override val description: String =
        "Get the full text of a prompt or specification template by ID (effective version or factory default)."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = true,
        idempotentHint = true
    )

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {
            put("id", buildJsonObject {
                put("type", "string")
                put("description", "Required: Prompt template ID (discoverable via list_prompts).")
            })
            put("onlyDefault", buildJsonObject {
                put("type", "boolean")
                put("description", "Optional: Return built-in factory default ignoring user customizations, default false.")
            })
        })
        put("required", buildJsonArray {
            add("id")
        })
    }

    override suspend fun execute(
        arguments: JsonObject,
        onProgress: ((progress: Float, message: String?) -> Unit)?
    ): ToolResult {
        val id = arguments["id"]?.jsonPrimitive?.contentOrNull
            ?: return ToolResult.error("参数 'id' 不能为空")
        val onlyDefault = arguments["onlyDefault"]?.jsonPrimitive?.booleanOrNull ?: false

        val meta = promptManager.promptMetas.find { it.id == id }
            ?: return ToolResult.error("未找到标识符为 '$id' 的提示词模板。请调用 list_prompts 查看有效列表。")

        onProgress?.invoke(0.3f, "正在加载提示词 [$id] 内容...")

        return try {
            val content = if (onlyDefault) {
                promptManager.getDefaultResourcePrompt(id)
            } else {
                promptManager.getPrompt(id)
            }

            val isCustomized = try {
                promptManager.isCustomized(id)
            } catch (_: Exception) {
                false
            }

            val resultJson = buildJsonObject {
                put("id", meta.id)
                put("displayName", meta.displayNameZh)
                put("isMarkdown", meta.isMarkdown)
                put("isCustomized", isCustomized)
                put("isDefault", onlyDefault || !isCustomized)
                put("length", content.length)
                put("content", content)
            }

            ToolResult.success(resultJson.toString())
        } catch (e: Exception) {
            ToolResult.error("读取提示词 [$id] 失败: ${e.message}")
        }
    }
}

