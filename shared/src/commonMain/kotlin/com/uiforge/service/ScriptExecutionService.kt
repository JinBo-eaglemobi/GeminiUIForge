package com.uiforge.service

/**
 * 宿主机脚本运行时能力探测结果
 */
data class ScriptRuntimeCapabilities(
    val pythonAvailable: Boolean,
    val pythonCommand: String? = null,
    val nodeAvailable: Boolean,
    val nodeVersion: String? = null,
    val shellAvailable: Boolean,
    val shellName: String,
    val recommendedLanguage: String
)

/**
 * 自适应脚本执行请求
 */
data class ScriptExecutionRequest(
    val language: String = "auto",
    val script: String? = null,
    val scriptPath: String? = null,
    val args: List<String> = emptyList(),
    val workingDir: String? = null,
    val timeoutSeconds: Int = 60
)

/**
 * 脚本执行结果
 */
data class ScriptExecutionResult(
    val success: Boolean,
    val selectedLanguage: String,
    val runtimeCommand: String,
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
    val stdoutTruncated: Boolean = false,
    val stderrTruncated: Boolean = false,
    val timedOut: Boolean = false,
    val durationMs: Long = 0L,
    val errorMessage: String? = null
)

/**
 * 跨平台本地脚本自适应执行服务接口
 */
interface ScriptExecutionService {
    suspend fun probeCapabilities(): ScriptRuntimeCapabilities
    suspend fun execute(request: ScriptExecutionRequest): ScriptExecutionResult
}

expect fun createScriptExecutionService(): ScriptExecutionService
