package com.uiforge.utils

import java.io.File

/**
 * JVM 外部命令执行审计工具。
 * 将全项目所有通过 ProcessBuilder 触发的外部命令统一记录到独立的 `app_command.log`，
 * 并在命令异常或非零退出时同步上报至 `app_error.log`。
 */
object CommandLogger {
    private const val MAX_OUTPUT_CHARS = 8000
    private const val HEAD_CHARS = 3000
    private const val TAIL_CHARS = 4500

    /**
     * 记录命令开始执行。
     */
    fun logStart(
        tag: String,
        command: List<String>,
        workDir: File? = null
    ) {
        val cmdLine = sanitizeText(command.joinToString(" "))
        val cwd = workDir?.absolutePath ?: "CWD"
        AppLogger.cmd(tag, "▶ START | cwd=$cwd | cmd=$cmdLine")
    }

    /**
     * 记录命令执行结果（包含耗时、退出码及截断后的输出内容）。
     * 非零退出码或异常时同步写入 AppLogger.e。
     */
    fun logResult(
        tag: String,
        command: List<String>,
        workDir: File? = null,
        exitCode: Int,
        durationMs: Long,
        output: String = "",
        error: Throwable? = null
    ) {
        val cmdLine = sanitizeText(command.joinToString(" "))
        val cwd = workDir?.absolutePath ?: "CWD"
        val statusIcon = if (error == null && exitCode == 0) "✅ OK" else "❌ FAIL"
        val trimmedOutput = sanitizeText(truncateOutput(output.trim()))
        val msg = buildString {
            append("$statusIcon | exit=$exitCode | ${durationMs}ms | cwd=$cwd | cmd=$cmdLine")
            if (trimmedOutput.isNotEmpty()) {
                append("\n--- OUTPUT ---\n")
                append(trimmedOutput)
                append("\n--- END OUTPUT ---")
            }
        }
        AppLogger.cmd(tag, msg, error)
        if (error != null || exitCode != 0) {
            AppLogger.e(tag, "命令执行失败 (exit=$exitCode, ${durationMs}ms): $cmdLine", error)
        }
    }

    /**
     * 针对无需等待输出的后台拉起命令（如打开资源管理器/提权重启）记录触发审计。
     */
    fun logLaunch(
        tag: String,
        command: List<String>,
        workDir: File? = null,
        error: Throwable? = null
    ) {
        val cmdLine = sanitizeText(command.joinToString(" "))
        val cwd = workDir?.absolutePath ?: "CWD"
        if (error == null) {
            AppLogger.cmd(tag, "🚀 LAUNCH | cwd=$cwd | cmd=$cmdLine")
        } else {
            AppLogger.cmd(tag, "❌ LAUNCH FAIL | cwd=$cwd | cmd=$cmdLine", error)
            AppLogger.e(tag, "命令拉起失败: $cmdLine", error)
        }
    }

    private val urlCredentialRegex = Regex("""(https?://)([^:@\s/]+):([^@\s/]+)@""")
    private val passwordLineRegex = Regex("""(?im)^(\s*password\s*=).*$""")

    private fun sanitizeText(text: String): String {
        if (text.isEmpty()) return text
        return text
            .replace(urlCredentialRegex, "$1***:***@")
            .replace(passwordLineRegex, "$1***")
    }

    private fun truncateOutput(text: String): String {
        if (text.length <= MAX_OUTPUT_CHARS) return text
        val omitted = text.length - HEAD_CHARS - TAIL_CHARS
        return buildString {
            append(text.substring(0, HEAD_CHARS))
            append("\n... [已截断 $omitted 字符] ...\n")
            append(text.substring(text.length - TAIL_CHARS))
        }
    }
}
