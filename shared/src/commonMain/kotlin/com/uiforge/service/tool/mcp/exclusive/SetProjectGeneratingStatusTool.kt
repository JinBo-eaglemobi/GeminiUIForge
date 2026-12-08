package com.uiforge.service.tool.mcp.exclusive

import com.uiforge.service.mcp.UiRoadmapRegistry
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/**
 * 设置或解除大厅模板工程的 AI 生成中锁定状态工具。
 * 用于在后台生成或装配工程期间保护工程完整性，防止用户误触大厅卡片进入未准备就绪的工作台。
 */
class SetProjectGeneratingStatusTool : ToolDefinition {
    override val name: String = "set_project_generating_status"
    override val description: String = "Set or clear the AI-generating lock state on a lobby project card. When isGenerating is true, the card displays a breathing indicator and blocks user entry."
    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        putJsonObject("properties") {
            putJsonObject("projectName") {
                put("type", "string")
                put("description", "Required: Target project name.")
            }
            putJsonObject("isGenerating") {
                put("type", "boolean")
                put("description", "Required: True to lock the project card as generating, false to unlock.")
            }
            putJsonObject("status") {
                put("type", "string")
                put("description", "Optional: Status message displayed on the project card.")
            }
        }
        put("required", buildJsonArray {
            add("projectName")
            add("isGenerating")
        })
    }

    override suspend fun execute(
        arguments: JsonObject,
        onProgress: ((progress: Float, message: String?) -> Unit)?
    ): ToolResult {
        val projectName = arguments["projectName"]?.jsonPrimitive?.contentOrNull
            ?: return ToolResult.error("参数 'projectName' 不能为空")
        val isGenerating = arguments["isGenerating"]?.jsonPrimitive?.booleanOrNull
            ?: return ToolResult.error("参数 'isGenerating' 不能为空")
        val status = arguments["status"]?.jsonPrimitive?.contentOrNull

        if (isGenerating) {
            val statusMsg = status ?: "正在由 AI 生成工程..."
            UiRoadmapRegistry.markProjectGenerating(projectName, statusMsg)
        } else {
            UiRoadmapRegistry.unmarkProjectGenerating(projectName)
        }

        val resultJson = buildJsonObject {
            put("success", true)
            put("projectName", projectName)
            put("isGenerating", isGenerating)
            put("currentGeneratingCount", UiRoadmapRegistry.generatingProjects.value.size)
        }.toString()

        return ToolResult.text(resultJson)
    }
}
