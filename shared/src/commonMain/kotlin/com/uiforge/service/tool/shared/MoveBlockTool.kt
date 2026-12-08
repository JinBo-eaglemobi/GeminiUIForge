package com.uiforge.service.tool.shared

import kotlinx.serialization.json.*
import com.uiforge.data.repository.TemplateRepository
import com.uiforge.service.studio.UiStudioLayoutService
import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult

/**
 * 移动/调整 UI Studio 图元层级或顺序工具（100% 复用 UiStudioLayoutService.moveStudioBlock 公用函数）
 */
class MoveBlockTool(
    private val repository: TemplateRepository = TemplateRepository()
) : ToolDefinition {

    override val name: String = "move_block"

    override val description: String =
        "Move or reorder a UI Studio block node. Can reparent a block into a new parent container (automatically recalculating local relative bounds) or change its sibling index."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = false,
        destructiveHint = false
    )

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {
            put("projectName", buildJsonObject {
                put("type", "string")
                put("description", "Target project name.")
            })
            put("viewName", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Target view ID (e.g. 'MainPage').")
            })
            put("id", buildJsonObject {
                put("type", "string")
                put("description", "Unique ID of the target block to move.")
            })
            put("newParentId", buildJsonObject {
                put("type", "string")
                put("description", "Optional: New parent container block ID; null or empty string moves the block to the root level.")
            })
            put("insertIndex", buildJsonObject {
                put("type", "integer")
                put("description", "Optional: Insertion index in the target container's child list. Defaults to appending at the end.")
            })
        })
        put("required", buildJsonArray {
            add("projectName")
            add("id")
        })
    }

    override suspend fun execute(
        arguments: JsonObject,
        onProgress: ((progress: Float, message: String?) -> Unit)?
    ): ToolResult {
        val projectName = arguments["projectName"]?.jsonPrimitive?.contentOrNull
            ?: return ToolResult.error("参数 'projectName' 不能为空")
        val targetId = arguments["id"]?.jsonPrimitive?.contentOrNull
            ?: return ToolResult.error("参数 'id' 不能为空")
        val viewName = arguments["viewName"]?.jsonPrimitive?.contentOrNull?.trim()
        val newParentId = arguments["newParentId"]?.jsonPrimitive?.contentOrNull
        val insertIndex = arguments["insertIndex"]?.jsonPrimitive?.intOrNull

        val res = UiStudioLayoutService.moveStudioBlock(
            projectName = projectName,
            viewName = viewName,
            id = targetId,
            newParentId = newParentId,
            insertIndex = insertIndex,
            preserveAbsolutePosition = true,
            repository = repository,
            recordUndo = true,
            syncActiveWorkspace = true
        )

        return res.fold(
            onSuccess = { viewId ->
                ToolResult.text(buildJsonObject {
                    put("success", true)
                    put("viewId", viewId)
                    put("id", targetId)
                    put("newParentId", newParentId)
                }.toString())
            },
            onFailure = { err -> ToolResult.error(err.message ?: "移动图元失败") }
        )
    }
}
