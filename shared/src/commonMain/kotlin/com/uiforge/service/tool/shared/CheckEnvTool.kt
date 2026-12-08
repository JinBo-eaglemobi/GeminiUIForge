package com.uiforge.service.tool.shared

import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolContent
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult

import kotlinx.serialization.json.*
import com.uiforge.service.createEnvironmentCheckService
import com.uiforge.service.createScriptExecutionService

/**
 * 检查当前主机的依赖与运行环境
 */
class CheckEnvTool : ToolDefinition {

    override val name: String = "check_environment"

    override val description: String =
        "Check host runtime environment readiness, including Python, Node.js, Shell availability, and required Python packages."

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
        onProgress?.invoke(0.2f, "Probing Python, Node.js, and Shell runtimes...")
        val envService = createEnvironmentCheckService()
        val scriptService = createScriptExecutionService()
        val isPythonOk = envService.isPythonAvailable()
        val scriptCaps = scriptService.probeCapabilities()
        onProgress?.invoke(0.6f, "Checking installed Python packages...")
        val status = envService.checkAll()
        onProgress?.invoke(1.0f, "Environment check completed")

        val resultJson = buildJsonObject {
            put("isPythonAvailable", isPythonOk)
            put("isNodeAvailable", scriptCaps.nodeAvailable)
            scriptCaps.nodeVersion?.let { put("nodeVersion", it) }
            put("isShellAvailable", scriptCaps.shellAvailable)
            put("shellName", scriptCaps.shellName)
            put("recommendedScriptLanguage", scriptCaps.recommendedLanguage)
            put("isAllReady", status.isAllReady)
            put("dependencies", buildJsonArray {
                status.items.forEach { item ->
                    add(buildJsonObject {
                        put("name", item.name)
                        put("isInstalled", item.isInstalled)
                        put("version", item.version)
                    })
                }
            })
        }.toString()

        return ToolResult.text(resultJson)
    }
}

