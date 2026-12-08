package com.uiforge.service.tool.shared

import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolContent
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult

import kotlinx.serialization.json.*
import com.uiforge.manager.PromptManager
import com.uiforge.utils.LocalFileStorage

/**
 * 恢复出厂默认提示词工具
 */
class ResetPromptTool(
    private val promptManager: PromptManager = PromptManager(LocalFileStorage())
) : ToolDefinition {

    override val name: String = "reset_prompt"

    override val description: String =
        "Clear the local external override for a specified prompt template and revert to the built-in default preset. For global resets or important overrides, obtain user confirmation via ask_user_confirmation first."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = false,
        destructiveHint = true
    )

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {
            put("id", buildJsonObject {
                put("type", "string")
                put("description", "Prompt template ID to reset (e.g. 'analyze_template', 'IMAGE_TO_UI_SPEC').")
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

        val meta = promptManager.promptMetas.find { it.id == id }
            ?: return ToolResult.error("未找到标识符为 '$id' 的提示词模板。请调用 list_prompts 查看有效列表。")

        onProgress?.invoke(0.3f, "正在清除外部自定义缓存...")
        val existed = promptManager.hasPhysicalExternalFile(id)
        val resetSuccess = promptManager.resetPrompt(id)

        val defaultContent = try {
            promptManager.getDefaultResourcePrompt(id)
        } catch (_: Exception) {
            ""
        }

        val resultJson = buildJsonObject {
            put("id", meta.id)
            put("displayName", meta.displayNameZh)
            put("hadExternalOverride", existed)
            put("resetSuccess", resetSuccess)
            put("currentEffectiveDefaultLength", defaultContent.length)
        }

        return ToolResult.success(resultJson.toString())
    }
}

