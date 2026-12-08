package com.uiforge.service.tool.ai.exclusive

import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolContent
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult

import kotlinx.serialization.json.*
import com.uiforge.manager.UiStudioSkillManager

/**
 * 搜索已启用专业技能元工具
 *
 * 核心特性：
 * 1. 【安全红线门禁】未启用的技能（Disabled）绝对不允许被搜索或列出；
 * 2. 支持多关键词并发检索 (queries: array)，一次性返回所有匹配的专业技能，杜绝多次反复调用。
 */
class SearchSkillsTool : ToolDefinition {
    override val name: String = "search_skills"
    override val description: String =
        "Search enabled professional skills and specifications by keyword (query) or keyword list (queries)."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = true,
        idempotentHint = true
    )

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        putJsonObject("properties") {
            putJsonObject("queries") {
                put("type", "array")
                put("items", buildJsonObject { put("type", "string") })
                put(
                    "description",
                    "Optional: List of keywords or scenarios to search in batch (e.g. ['layout', 'slot', 'ui'])."
                )
            }
            putJsonObject("query") {
                put("type", "string")
                put("description", "Optional: Single keyword or comma/space-separated keywords.")
            }
        }
    }

    override suspend fun execute(
        arguments: JsonObject,
        onProgress: ((progress: Float, message: String?) -> Unit)?
    ): ToolResult {
        val keywordSet = mutableSetOf<String>()

        // 1. 从 queries 数组提取
        arguments["queries"]?.jsonArray?.forEach { element ->
            element.jsonPrimitive.contentOrNull?.trim()?.lowercase()?.takeIf { it.isNotBlank() }?.let {
                keywordSet.add(it)
            }
        }

        // 2. 从 query 字符串提取
        arguments["query"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase()?.let { rawQuery ->
            rawQuery.split(',', '，', ';', '；', ' ').map { it.trim() }.filter { it.isNotBlank() }.forEach {
                keywordSet.add(it)
            }
        }

        if (keywordSet.isEmpty()) {
            return ToolResult.error("请至少提供一个技能搜索关键词 (query 或 queries)")
        }

        // 仅获取已启用的技能，严格物理隔离未启用的技能
        val enabledSkills = UiStudioSkillManager.getEnabledSkills()

        val matched = enabledSkills.filter { skill ->
            keywordSet.any { kw ->
                skill.id.lowercase().contains(kw) ||
                        skill.name.lowercase().contains(kw) ||
                        skill.description.lowercase().contains(kw) ||
                        skill.effectiveTriggers.any { it.lowercase().contains(kw) }
            }
        }

        val resultArray = buildJsonArray {
            matched.forEach { skill ->
                addJsonObject {
                    put("skillId", skill.id)
                    put("name", skill.name)
                    put("description", skill.description)
                    put("triggers", buildJsonArray { skill.effectiveTriggers.forEach { add(it) } })
                }
            }
        }

        val response = buildJsonObject {
            put("searchedQueries", buildJsonArray { keywordSet.forEach { add(it) } })
            put("totalMatched", resultArray.size)
            put("skills", resultArray)
            if (resultArray.isEmpty()) {
                put(
                    "message",
                    "未找到匹配的已启用技能（未启用技能已被系统安全隔离）。你可以直接基于自身的意图理解和通用工具完成任务。"
                )
            }
        }

        return ToolResult.success(response.toString())
    }
}

