package com.uiforge.service.tool.shared

import kotlinx.serialization.json.*
import com.uiforge.data.repository.TemplateRepository
import com.uiforge.getCurrentTimeMillis
import com.uiforge.service.mcp.McpUiActionPipeline
import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolContent
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult

/**
 * 将当前或指定工程的全部视图页面、图元布局与项目配置原子持久化落盘至本地磁盘的工具。
 *
 * 核心特性：
 * 1. 优先从当前活跃的 UI Studio 工作台提取完整运行时状态并落盘；
 * 2. 具备全工程深度原子刷盘（写入全部页面 JSON、template.json 与工作区布局缓存）；
 * 3. 保存完成后主动清空宿主 isDirty 脏标记，杜绝软件关闭后修改丢失。
 */
class SaveProjectTool(
    private val repository: TemplateRepository = TemplateRepository()
) : ToolDefinition {

    override val name: String = "save_project"

    override val description: String =
        "Atomically persist the active UI project (all view pages, block layout trees, reference topology, and workspace state) to disk. Must be called after layout edits (edit_view_layout), block tweaks, or batch updates to prevent data loss."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = false,
        destructiveHint = false,
        idempotentHint = true
    )

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {
            put("projectName", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Unique target project name. Omit to save the currently open active workspace project (recommended).")
            })
            put("reason", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Reason or summary of changes for saving (e.g. 'Finished bottom action bar layout adjustments').")
            })
        })
    }

    override suspend fun execute(
        arguments: JsonObject,
        onProgress: ((progress: Float, message: String?) -> Unit)?
    ): ToolResult {
        val targetProjectName = arguments["projectName"]?.jsonPrimitive?.contentOrNull?.ifBlank { null }
        val reason = arguments["reason"]?.jsonPrimitive?.contentOrNull?.ifBlank { null }
        val startTime = getCurrentTimeMillis()

        onProgress?.invoke(0.2f, "正在定位目标工程并准备持久化...")

        // 1. 优先尝试从活跃 UI Studio 宿主中提取完整运行时状态
        val studioVm = McpUiActionPipeline.getActiveUiStudioViewModel()
        if (studioVm != null) {
            val st = studioVm.state
            val proj = st.project
            if (proj != null && (targetProjectName == null || proj.projectId.equals(targetProjectName, ignoreCase = true))) {
                onProgress?.invoke(0.5f, "正在原子落盘 UI Studio 全部独立页面与项目公用配置...")
                try {
                    repository.saveTemplate(proj.projectId, proj, unloadedPageIds = st.unloadedPageIds)
                    studioVm.viewport.saveViewportCache(proj.projectId)
                    studioVm.viewport.saveWorkspaceLayout(proj.projectId)
                    // 清空脏状态标记
                    studioVm.saveProject(repository)

                    val elapsed = getCurrentTimeMillis() - startTime
                    val pageCount = proj.studioPages.size
                    val pageNames = proj.studioPages.joinToString(", ") { it.id }

                    val summary = buildString {
                        append("✅ 工程 '${proj.projectId}' 已成功原子持久化落盘至本地磁盘！\n")
                        append("• 保存页面总数: $pageCount 个 [ $pageNames ]\n")
                        append("• 公用索引文件: template.json 已同步更新\n")
                        append("• 工作区状态: 已重置为已保存 (isDirty = false)\n")
                        if (!reason.isNullOrBlank()) {
                            append("• 保存原因: $reason\n")
                        }
                        append("• 磁盘保存耗时: ${elapsed}ms")
                    }

                    return ToolResult.success(summary)
                } catch (e: Exception) {
                    return ToolResult.error("保存 UI Studio 工程 '${proj.projectId}' 失败: ${e.message}")
                }
            }
        }

        // 2. 离线或指定特定工程名保存
        if (!targetProjectName.isNullOrBlank()) {
            onProgress?.invoke(0.5f, "正在从本地仓储读取并二次刷盘目标工程 '$targetProjectName'...")
            try {
                val proj = repository.getTemplateByName(targetProjectName)
                    ?: return ToolResult.error("未在本地磁盘找到名为 '$targetProjectName' 的工程")
                repository.saveTemplate(targetProjectName, proj)
                val elapsed = getCurrentTimeMillis() - startTime
                return ToolResult.success("✅ 磁盘工程 '$targetProjectName' 已成功原子二次刷盘 (耗时: ${elapsed}ms)")
            } catch (e: Exception) {
                return ToolResult.error("落盘磁盘工程 '$targetProjectName' 失败: ${e.message}")
            }
        }

        return ToolResult.error("无法保存工程：当前工作区未打开任何活跃工程，且未传入 'projectName' 参数。")
    }
}
