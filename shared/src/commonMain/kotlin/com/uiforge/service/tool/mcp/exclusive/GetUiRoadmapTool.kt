package com.uiforge.service.tool.mcp.exclusive

import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolContent
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.uiforge.service.mcp.UiRoadmapRegistry

/**
 * 获取当前应用 UI 结构图与活动弹窗感知工具
 * 供 AI 在执行 UI 流转前感知当前界面位置、前台活动弹窗与未保存风险
 */
class GetUiRoadmapTool : ToolDefinition {
    override val name: String = "get_ui_roadmap"
    override val description: String = "Get the global application UI roadmap including current screen, active foreground dialogs, unsaved state, and navigation risks. Handle foreground dialogs before interacting with underlying pages."
    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {})
    }

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    override suspend fun execute(
        arguments: JsonObject,
        onProgress: ((progress: Float, message: String?) -> Unit)?
    ): ToolResult {
        val roadmap = UiRoadmapRegistry.getFullRoadmap()
        val roadmapJson = json.encodeToString(roadmap)
        return ToolResult.text(roadmapJson)
    }
}

