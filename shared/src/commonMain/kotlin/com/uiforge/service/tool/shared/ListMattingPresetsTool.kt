package com.uiforge.service.tool.shared

import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolContent
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult

import kotlinx.serialization.json.*
import com.uiforge.manager.PromptPresetManager
import com.uiforge.utils.LocalFileStorage

/**
 * 查询内置抠图/改图/高频生图场景预设方案列表工具
 */
class ListMattingPresetsTool(
    private val presetManager: PromptPresetManager = PromptPresetManager(LocalFileStorage())
) : ToolDefinition {

    override val name: String = "list_matting_presets"

    override val description: String =
        "List built-in AI matting, image editing, and material conversion prompt presets."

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
        onProgress?.invoke(0.3f, "正在加载抠图与材质微调预设清单...")
        val presets = presetManager.loadPresets()

        val presetsArray = buildJsonArray {
            presets.forEach { preset ->
                add(buildJsonObject {
                    put("id", preset.id)
                    put("nameZh", preset.nameZh)
                    put("descriptionZh", preset.descriptionZh)
                    put("promptZh", preset.promptZh)
                    put("nameEn", preset.nameEn)
                    put("descriptionEn", preset.descriptionEn)
                    put("promptEn", preset.promptEn)
                })
            }
        }

        val resultJson = buildJsonObject {
            put("count", presets.size)
            put("presets", presetsArray)
        }

        return ToolResult.success(resultJson.toString())
    }
}

