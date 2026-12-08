package com.uiforge.service.tool.shared

import kotlinx.serialization.json.*
import com.uiforge.data.repository.TemplateRepository
import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult

/**
 * 创建全新空白 UI Studio 项目工程工具（统一复用 TemplateRepository.createStudioProject 公用函数）
 */
class CreateTemplateTool(
    private val repository: TemplateRepository = TemplateRepository()
) : ToolDefinition {

    override val name: String = "create_template"

    override val description: String =
        "Create a new blank UI Studio project with a default main view page and specified canvas dimensions."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = false,
        destructiveHint = false
    )

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {
            put("projectName", buildJsonObject {
                put("type", "string")
                put("description", "Required: Unique name for the new project.")
            })
            put("canvasWidth", buildJsonObject {
                put("type", "number")
                put("description", "Optional: Canvas width in pixels, default 1280.0.")
            })
            put("canvasHeight", buildJsonObject {
                put("type", "number")
                put("description", "Optional: Canvas height in pixels, default 720.0.")
            })
            put("initialViewId", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Initial main view ID, default 'MainPage'.")
            })
        })
        put("required", buildJsonArray { add("projectName") })
    }

    override suspend fun execute(
        arguments: JsonObject,
        onProgress: ((progress: Float, message: String?) -> Unit)?
    ): ToolResult {
        val projectName = arguments["projectName"]?.jsonPrimitive?.contentOrNull?.trim()
            ?: return ToolResult.error("参数 'projectName' 不能为空")

        val width = arguments["canvasWidth"]?.jsonPrimitive?.floatOrNull ?: 1280f
        val height = arguments["canvasHeight"]?.jsonPrimitive?.floatOrNull ?: 720f
        val initialViewId = arguments["initialViewId"]?.jsonPrimitive?.contentOrNull?.trim()?.ifBlank { "MainPage" } ?: "MainPage"

        onProgress?.invoke(0.3f, "正在初始化并持久化 UI Studio 工程骨架...")
        val projectState = repository.createStudioProject(
            projectName = projectName,
            canvasWidth = width,
            canvasHeight = height,
            initialViewId = initialViewId,
            persistToDisk = true
        )
        onProgress?.invoke(1.0f, "工程已就绪")

        val resultJson = buildJsonObject {
            put("success", true)
            put("projectName", projectState.projectId)
            put("initialViewId", initialViewId)
            put("canvasWidth", width)
            put("canvasHeight", height)
        }.toString()

        return ToolResult.text(resultJson)
    }
}
