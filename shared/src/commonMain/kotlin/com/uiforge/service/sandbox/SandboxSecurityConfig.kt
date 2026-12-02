package com.uiforge.service.sandbox

/**
 * 外部文件隔离沙盒安全策略与路径消毒工具。
 *
 * 强制约束：
 * 1. 单文件最大只读加载体积上限（10 MB），防止 OOM；
 * 2. JSON 最大嵌套深度上限（64 层）与最大解析节点数上限（10,000），防止堆栈溢出；
 * 3. `src` 子组件递归引用深度上限（12 层），防止循环引用死循环；
 * 4. 严格禁止 `..` 父目录穿越、绝对盘符跳转、UNC 路径与网络协议 URL (`http://`, `file://` 等)。
 */
object SandboxSecurityConfig {

    const val MAX_FILE_SIZE_BYTES: Long = 10L * 1024L * 1024L
    const val MAX_JSON_DEPTH: Int = 64
    const val MAX_JSON_NODES: Int = 10_000
    const val MAX_LAYOUT_NODES_PER_PAGE: Int = 4_000
    const val MAX_SRC_INCLUDE_DEPTH: Int = 12
    const val MAX_FORMAT_PREVIEW_CHARS: Int = 1_500_000

    private val JSON_EXTENSIONS = setOf("json")
    private val MARKDOWN_EXTENSIONS = setOf("md", "markdown")
    val ALLOWED_IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "webp")

    fun getExtension(filePath: String): String {
        val name = extractFileName(filePath)
        val dotIdx = name.lastIndexOf('.')
        if (dotIdx < 0 || dotIdx == name.lastIndex) return ""
        return name.substring(dotIdx + 1).lowercase()
    }

    fun isJsonExtension(filePath: String): Boolean = getExtension(filePath) in JSON_EXTENSIONS

    fun isMarkdownExtension(filePath: String): Boolean = getExtension(filePath) in MARKDOWN_EXTENSIONS

    fun isTextLayoutOrDocExtension(filePath: String): Boolean =
        isJsonExtension(filePath) || isMarkdownExtension(filePath)

    fun isAllowedSandboxFile(filePath: String): Boolean = filePath.isNotBlank()

    fun extractFileName(filePath: String): String {
        val normalized = filePath.trim().replace('\\', '/')
        val slashIdx = normalized.lastIndexOf('/')
        return if (slashIdx >= 0) normalized.substring(slashIdx + 1) else normalized
    }

    fun extractFileStem(filePath: String): String {
        val name = extractFileName(filePath)
        val dotIdx = name.lastIndexOf('.')
        return if (dotIdx > 0) name.substring(0, dotIdx) else name
    }

    fun extractParentDir(filePath: String): String {
        val normalized = filePath.trim().replace('\\', '/')
        val slashIdx = normalized.lastIndexOf('/')
        if (slashIdx <= 0) return ""
        return normalized.substring(0, slashIdx)
    }

    /**
     * 对来自外部 JSON 的相对资源路径执行严格路径清洗：
     * - 拒绝包含 `http://`, `https://`, `file://`, `data:`, `ui://` 等协议的资源；
     * - 拒绝绝对路径、Windows 盘符路径（含 `:`）及任何 `..` 级联跳跃；
     * - 仅返回安全的相对路径分段列表。
     */
    fun sanitizeRelativeSegments(rawRef: String): List<String>? {
        val trimmed = rawRef.trim()
        if (trimmed.isEmpty()) return null
        val lower = trimmed.lowercase()
        if (
            lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("file://") ||
            lower.startsWith("data:") ||
            lower.startsWith("ui://") ||
            lower.startsWith("/") ||
            lower.startsWith("\\") ||
            trimmed.contains(':')
        ) {
            return null
        }
        val parts = trimmed.replace('\\', '/')
            .split('/')
            .filter { it.isNotEmpty() && it != "." }
        if (parts.isEmpty()) return null
        if (parts.any { it == ".." || it.contains('\u0000') }) {
            return null
        }
        return parts
    }

    /**
     * 将清洗后的相对路径分段安全拼接到外部文件所在基准目录下。
     */
    fun joinSafePath(baseDir: String, segments: List<String>): String? {
        if (baseDir.isBlank() || segments.isEmpty()) return null
        val cleanBase = baseDir.trimEnd('/', '\\')
        val sep = if (cleanBase.contains('\\') && !cleanBase.contains('/')) '\\' else '/'
        return buildString {
            append(cleanBase)
            segments.forEach { seg ->
                append(sep)
                append(seg)
            }
        }
    }

    /**
     * 生成外部 `src` 或 `targetPageId` 在当前沙盒 `baseDir` 下的安全候选文件路径列表（含 `.json` 与 `.bin` 自动互探）。
     * 严格限定于 `baseDir` 内部及同级文件名匹配，杜绝任何 `..` 目录穿越。
     */
    fun buildExternalSrcCandidates(baseDir: String, rawSrcOrPageId: String, preferBinary: Boolean): List<String> {
        if (baseDir.isBlank() || rawSrcOrPageId.isBlank()) return emptyList()
        val segments = sanitizeRelativeSegments(rawSrcOrPageId) ?: return emptyList()
        val rawFileName = segments.last()
        val dotIdx = rawFileName.lastIndexOf('.')
        val stem = if (dotIdx > 0) rawFileName.substring(0, dotIdx) else rawFileName
        val explicitExt = if (dotIdx > 0 && dotIdx < rawFileName.lastIndex) rawFileName.substring(dotIdx + 1).lowercase() else ""

        val fileNameVariants = buildList {
            if (explicitExt == "json" || explicitExt == "bin") {
                if (preferBinary) {
                    add("$stem.bin")
                    add("$stem.json")
                } else {
                    add(rawFileName)
                    add(if (explicitExt == "json") "$stem.bin" else "$stem.json")
                }
            } else {
                if (preferBinary) {
                    add("$stem.bin")
                    add("$stem.json")
                } else {
                    add("$stem.json")
                    add("$stem.bin")
                }
            }
        }.distinct()

        val candidates = linkedSetOf<String>()
        // 1. 优先尝试相对于 baseDir 的完整安全子路径（例如 baseDir/res/layout/Sub.json）
        if (segments.size > 1) {
            val prefixSegments = segments.dropLast(1)
            fileNameVariants.forEach { name ->
                joinSafePath(baseDir, prefixSegments + name)?.let { candidates += it }
            }
        }
        // 2. 同目录直接匹配（典型场景：外部拖入的文件本身已经在 res/layout/ 下，而内部 src 写为 res/layout/Sub.json）
        fileNameVariants.forEach { name ->
            joinSafePath(baseDir, listOf(name))?.let { candidates += it }
        }
        // 3. 常见子目录兜底（layout/, res/layout/, pages/）
        listOf("layout", "res/layout", "pages").forEach { subDir ->
            val subSegs = subDir.split('/')
            fileNameVariants.forEach { name ->
                joinSafePath(baseDir, subSegs + name)?.let { candidates += it }
            }
        }
        return candidates.toList()
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return "${((kb * 10).toLong() / 10.0)} KB"
        val mb = kb / 1024.0
        return "${((mb * 100).toLong() / 100.0)} MB"
    }
}
