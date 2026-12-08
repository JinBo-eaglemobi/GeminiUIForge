package com.uiforge.service

class AndroidScriptExecutionService : ScriptExecutionService {
    override suspend fun probeCapabilities(): ScriptRuntimeCapabilities = ScriptRuntimeCapabilities(
        pythonAvailable = false,
        nodeAvailable = false,
        shellAvailable = false,
        shellName = "unsupported",
        recommendedLanguage = "unsupported"
    )

    override suspend fun execute(request: ScriptExecutionRequest): ScriptExecutionResult = ScriptExecutionResult(
        success = false,
        selectedLanguage = request.language,
        runtimeCommand = "",
        exitCode = -1,
        stdout = "",
        stderr = "",
        errorMessage = "Local script execution is only supported on Desktop (JVM)."
    )
}

actual fun createScriptExecutionService(): ScriptExecutionService = AndroidScriptExecutionService()
