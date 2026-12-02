package com.uiforge.utils

import com.uiforge.ui.component.ToastType

/**
 * 获取本地文件大小 (字节)
 */
expect suspend fun getLocalFileSize(filePath: String): Long

/**
 * 重命名/移动本地文件
 */
expect suspend fun renameLocalFile(oldPath: String, newPath: String): Boolean

/**
 * 获取本地文件的最后修改时间 (毫秒)
 */
expect suspend fun getLocalFileLastModified(filePath: String): Long

/**
 * 删除本地文件
 */
expect suspend fun deleteLocalFile(filePath: String): Boolean

/**
 * 列出指定目录下的所有文件路径 (非递归)
 */
expect suspend fun listFilesInLocalDirectory(dirPath: String): List<String>

/**
 * 跨平台将 Throwable 转换为详尽的堆栈跟踪字符串。
 */
expect fun Throwable.getPlatformStackTrace(): String

/**
 * 跨平台读取本地文件为字节数组 (异步版，以支持 JS OPFS)
 */
expect suspend fun readLocalFileBytes(filePath: String): ByteArray?

/**
 * 跨平台读取文件的最后 N 行 (分段读取)，用于提升读取大日志文件时的性能。
 */
expect suspend fun readLocalFileTail(filePath: String, maxLines: Int = 1000): String?


/**
 * 将文本以追加模式高效写入到文件末尾 (支持日志持久化)
 */
expect suspend fun appendToLocalFile(filePath: String, content: String): Boolean

/**
 * 跨平台计算字节数组的 MD5 哈希值（十六进制字符串）
 */
expect fun ByteArray.calculateMd5(): String

/**
 * 跨平台判断本地文件是否存在 (异步版，以支持 JS OPFS)
 * 用于轻量化预验证，避免直接加载大文件进内存。
 */
expect suspend fun isFileExists(filePath: String): Boolean

/**
 * 跨平台判定本地路径是否为目录（用于精准分流空目录与单文件，避免与不存在路径混淆）
 */
expect suspend fun isLocalDirectory(dirPath: String): Boolean

/**
 * 跨平台执行系统命令并捕获日志。
 * @param command 命令 (如 "python")
 * @param args 参数列表
 * @param onLog 日志回调
 */
expect suspend fun executeSystemCommand(
    command: String,
    args: List<String>,
    onLog: (String) -> Unit
): Boolean

/**
 * 跨平台计算文件的 SHA-256 哈希值 (流式读取，内存安全)
 */
expect suspend fun calculateFileHash(filePath: String): String?

/**
 * 紧凑短哈希标准截断长度 (16 位十六进制，碰撞概率约 1/2^64，完全满足本地资源去重与视觉美观)
 */
const val SHORT_HASH_LENGTH = 16

/**
 * 将任意完整哈希字符串规整为指定长度的紧凑短哈希 (小写)
 */
fun String.toShortHash(length: Int = SHORT_HASH_LENGTH): String {
    val clean = this.trim().lowercase()
    return if (clean.length > length) clean.take(length) else clean
}

/**
 * 跨平台计算文件的紧凑短哈希 (截取前 16 位十六进制)
 */
suspend fun calculateShortFileHash(filePath: String, length: Int = SHORT_HASH_LENGTH): String? {
    return calculateFileHash(filePath)?.toShortHash(length)
}

/**
 * 跨平台安全复制文件 (流式写入，内存安全)
 */
expect suspend fun copyLocalFile(sourcePath: String, destPath: String): Boolean

/**
 * 根据文件路径或 URI 后缀名推断准确的 MIME 类型。
 * 确保 Gemini API 能接收到正确的媒体格式描述，从而提高识别准确度。
 */
fun getMimeType(uri: String): String {
    val extension = uri.substringAfterLast(".", "").lowercase()
    return when (extension) {
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "heic" -> "image/heic"
        "gif" -> "image/gif"
        else -> "image/jpeg" // 默认兜底为 JPEG
    }
}

/**
 * 格式化字节大小为可读字符串
 */
fun formatSize(bytes: Int): String {
    return if (bytes < 1024 * 1024) {
        "${bytes / 1024} KB"
    } else {
        "${(bytes.toFloat() / (1024 * 1024) * 100).toInt() / 100f} MB"
    }
}

expect suspend fun streamLocalFileLines(filePath: String, onChunk: (List<String>) -> Unit)

/**
 * 跨平台安全在系统文件管理器中定位文件或其父目录。
 * 1. 若目标路径存在（文件或目录），直接在资源管理器中打开并高亮选中；
 * 2. 若目标不存在，尝试提取其父目录；若父目录存在则打开父目录；
 * 3. 若均不存在，弹出 Toast 友好提示，防止静默无响应。
 */
suspend fun openFileOrParentInExplorer(path: String) {
    if (path.isBlank()) {
        Toast.show("路径为空，无法打开目录", ToastType.INFO)
        return
    }
    val cleanPath = path.replace("\\", "/")
    if (isFileExists(cleanPath)) {
        com.uiforge.getPlatform().openInFileExplorer(cleanPath)
        return
    }
    val parent = cleanPath.substringBeforeLast('/', "")
    if (parent.isNotBlank() && isFileExists(parent)) {
        com.uiforge.getPlatform().openInFileExplorer(parent)
        Toast.show("原文件已不存在，已为您打开所在目录", ToastType.INFO)
    } else {
        Toast.show("文件或目录在本地已不存在", ToastType.ERROR)
    }
}

