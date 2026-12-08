package com.uiforge.service.tool.shared

import kotlinx.serialization.json.*
import com.uiforge.data.repository.TemplateRepository
import com.uiforge.service.studio.UiStudioLayoutService
import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult

/**
 * 删除 UI Studio 指定图元及其子节点工具（100% 复用 UiStudioLayoutService.deleteStudioBlock 公用函数）
 */
class DeleteBlockTool(
    private val repository: TemplateRepository = TemplateRepository()
) : ToolDefinition {

    override val name: String = "delete_block"

    override val description: String =
        "Permanently delete a UI block and all of its nested children from a UI Studio project view."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = false,
        destructiveHint = true
    )

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {
            put("projectName", buildJsonObject {
                put("type", "string")
                put("description", "Required: Project name.")
            })
            put("viewName", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Target view ID (e.g. 'MainPage').")
            })
            put("id", buildJsonObject {
                put("type", "string")
                put("description", "Required: Unique ID of the block to delete.")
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

        val res = UiStudioLayoutService.deleteStudioBlock(
            projectName = projectName,
            viewName = viewName,
            id = targetId,
            repository = repository,
            recordUndo = true,
            syncActiveWorkspace = true
        )

        return res.fold(
            onSuccess = { viewId ->
                ToolResult.text(buildJsonObject {
                    put("success", true)
                    put("viewId", viewId)
                    put("deletedId", targetId)
                }.toString())
            },
            onFailure = { err -> ToolResult.error(err.message ?: "删除图元失败") }
        )
    }
}
