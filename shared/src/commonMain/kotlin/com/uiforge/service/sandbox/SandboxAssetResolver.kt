package com.uiforge.service.sandbox

import com.uiforge.model.sandbox.SandboxAssetResolution
import com.uiforge.model.ui.SerialRect
import com.uiforge.utils.isFileExists
import com.uiforge.utils.listFilesInLocalDirectory
import com.uiforge.utils.looseJson
import com.uiforge.utils.readLocalFileBytes
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * 沙盒外部资产安全定位器。
 *
 * 按照需求约束：针对布局 JSON 中引用的资源（`url` / `imagePath`），
 * **严格从当前 JSON 文件所在同目录起步查找**，依次安全探测：
 * 1. `<baseDir>/<relativeUrl>`（以及纯文件名直查 `<baseDir>/<fileName>`）；
 * 2. `<baseDir>/assets/...`、`<baseDir>/images/...`、`<baseDir>/res/...` 常见同目录导出子目录；
 * 3. 若散图未命中，尝试解析同目录或 `assets/` 下的标准图集描述（`atlas.json` / `atlas_0.json` 等）及配套 PNG；
 * 4. 全流程执行路径逃逸拦截（禁止 `..`、盘符切换及网络 URI），找不到时明确返回 `isFound = false`。
 */
class SandboxAssetResolver(
    private val baseDir: String
) {
    private var atlasLoaded = false
    private val atlasFrames = mutableMapOf<String, AtlasFrameEntry>()
    private val resolutionCache = mutableMapOf<String, SandboxAssetResolution>()

    /**
     * 解析单个资源引用。
     */
    suspend fun resolve(rawUrl: String?): SandboxAssetResolution {
        val trimmed = rawUrl?.trim()?.trim('"') ?: ""
        if (trimmed.isBlank()) {
            return SandboxAssetResolution(rawUrl = "", isFound = false)
        }
        resolutionCache[trimmed]?.let { return it }

        val segments = SandboxSecurityConfig.sanitizeRelativeSegments(trimmed)
        if (segments == null || baseDir.isBlank()) {
            val missed = SandboxAssetResolution(rawUrl = trimmed, isFound = false)
            resolutionCache[trimmed] = missed
            return missed
        }

        val fileName = segments.last()
        val hasImageExt = SandboxSecurityConfig.getExtension(fileName) in SandboxSecurityConfig.ALLOWED_IMAGE_EXTENSIONS
        val candidateNames = if (hasImageExt) {
            listOf(fileName)
        } else {
            listOf(fileName, "$fileName.png", "$fileName.jpg", "$fileName.webp")
        }

        // 1. 构建安全探测路径清单（同目录优先，其次常规同目录子文件夹）
        val candidatePaths = linkedSetOf<String>()
        if (hasImageExt) {
            SandboxSecurityConfig.joinSafePath(baseDir, segments)?.let { candidatePaths += it }
        } else {
            SandboxSecurityConfig.ALLOWED_IMAGE_EXTENSIONS.take(3).forEach { ext ->
                val withExt = segments.dropLast(1) + "$fileName.$ext"
                SandboxSecurityConfig.joinSafePath(baseDir, withExt)?.let { candidatePaths += it }
            }
        }
        for (name in candidateNames) {
            SandboxSecurityConfig.joinSafePath(baseDir, listOf(name))?.let { candidatePaths += it }
            SandboxSecurityConfig.joinSafePath(baseDir, listOf("assets", name))?.let { candidatePaths += it }
            SandboxSecurityConfig.joinSafePath(baseDir, listOf("images", name))?.let { candidatePaths += it }
            SandboxSecurityConfig.joinSafePath(baseDir, listOf("res", name))?.let { candidatePaths += it }
            SandboxSecurityConfig.joinSafePath(baseDir, listOf("res", "assets", name))?.let { candidatePaths += it }
        }

        // 若原始引用带多层相对路径，也探测挂载在 assets/images/res 下的相对路径
        if (segments.size > 1 && hasImageExt) {
            SandboxSecurityConfig.joinSafePath(baseDir, listOf("assets") + segments)?.let { candidatePaths += it }
            SandboxSecurityConfig.joinSafePath(baseDir, listOf("images") + segments)?.let { candidatePaths += it }
            SandboxSecurityConfig.joinSafePath(baseDir, listOf("res") + segments)?.let { candidatePaths += it }
        }

        for (candidate in candidatePaths) {
            if (candidate.isNotBlank() && isFileExists(candidate)) {
                val found = SandboxAssetResolution(
                    rawUrl = trimmed,
                    resolvedPath = candidate,
                    isFound = true,
                    atlasRegion = null
                )
                resolutionCache[trimmed] = found
                return found
            }
        }

        // 2. 回退尝试同目录图集索引（如 atlas.json / atlas_0.json）
        ensureAtlasIndexLoaded()
        val keyWithoutExt = fileName.substringBeforeLast('.')
        val atlasHit = atlasFrames[trimmed]
            ?: atlasFrames[fileName]
            ?: atlasFrames[keyWithoutExt]
        if (atlasHit != null) {
            val found = SandboxAssetResolution(
                rawUrl = trimmed,
                resolvedPath = atlasHit.imagePath,
                isFound = true,
                atlasRegion = atlasHit.rect
            )
            resolutionCache[trimmed] = found
            return found
        }

        val notFound = SandboxAssetResolution(rawUrl = trimmed, isFound = false)
        resolutionCache[trimmed] = notFound
        return notFound
    }

    /**
     * 扫描同目录与同目录 `assets/` 中的图集 JSON（如 `atlas.json`、`atlas_0.json`），安全建立帧索引。
     */
    private suspend fun ensureAtlasIndexLoaded() {
        if (atlasLoaded || baseDir.isBlank()) return
        atlasLoaded = true

        val scanDirs = listOfNotNull(
            baseDir,
            SandboxSecurityConfig.joinSafePath(baseDir, listOf("assets"))
        )

        for (dir in scanDirs) {
            val files = try {
                listFilesInLocalDirectory(dir)
            } catch (_: Exception) {
                emptyList()
            }
            val atlasJsonNames = files
                .map { SandboxSecurityConfig.extractFileName(it) }
                .filter { name ->
                    val lower = name.lowercase()
                    lower.endsWith(".json") && lower.contains("atlas")
                }
            for (jsonName in atlasJsonNames) {
                val jsonPath = SandboxSecurityConfig.joinSafePath(dir, listOf(jsonName)) ?: continue
                if (jsonPath.isBlank()) continue
                val bytes = readLocalFileBytes(jsonPath) ?: continue
                if (bytes.size > SandboxSecurityConfig.MAX_FILE_SIZE_BYTES) continue
                val text = bytes.decodeToString()
                parseAtlasJsonIntoIndex(dir, jsonName, text)
            }
        }
    }

    private suspend fun parseAtlasJsonIntoIndex(dir: String, atlasJsonName: String, text: String) {
        val root = try {
            looseJson.parseToJsonElement(text) as? JsonObject ?: return
        } catch (_: Exception) {
            return
        }

        // 查找图集对应的 PNG 文件路径（优先读 meta.image，否则按同名 .png 回退）
        val metaObj = root["meta"] as? JsonObject
        val metaImageName = metaObj?.get("image")?.jsonPrimitive?.content
        val candidateImgNames = buildList {
            if (!metaImageName.isNullOrBlank()) add(metaImageName)
            add(atlasJsonName.substringBeforeLast('.') + ".png")
        }
        var resolvedAtlasPng: String? = null
        for (imgName in candidateImgNames) {
            val segs = SandboxSecurityConfig.sanitizeRelativeSegments(imgName) ?: continue
            val candidatePath = SandboxSecurityConfig.joinSafePath(dir, segs) ?: continue
            if (isFileExists(candidatePath)) {
                resolvedAtlasPng = candidatePath
                break
            }
        }
        if (resolvedAtlasPng == null) return

        val framesObj = root["frames"] as? JsonObject ?: return
        for ((frameKey, frameVal) in framesObj) {
            val obj = frameVal as? JsonObject ?: continue
            val frameRectObj = (obj["frame"] as? JsonObject) ?: obj
            val x = frameRectObj["x"]?.jsonPrimitive?.floatOrNull ?: continue
            val y = frameRectObj["y"]?.jsonPrimitive?.floatOrNull ?: continue
            val w = frameRectObj["w"]?.jsonPrimitive?.floatOrNull
                ?: frameRectObj["width"]?.jsonPrimitive?.floatOrNull
                ?: continue
            val h = frameRectObj["h"]?.jsonPrimitive?.floatOrNull
                ?: frameRectObj["height"]?.jsonPrimitive?.floatOrNull
                ?: continue
            if (w <= 0f || h <= 0f) continue

            val rect = SerialRect(x, y, x + w, y + h)
            val entry = AtlasFrameEntry(imagePath = resolvedAtlasPng, rect = rect)
            atlasFrames[frameKey] = entry
            val baseKey = frameKey.substringAfterLast('/').substringBeforeLast('.')
            if (baseKey.isNotBlank() && baseKey !in atlasFrames) {
                atlasFrames[baseKey] = entry
            }
        }
    }
}
