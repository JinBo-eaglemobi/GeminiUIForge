package com.uiforge.service.tool.shared

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import com.uiforge.data.TemplateFile
import com.uiforge.data.repository.TemplateRepository
import com.uiforge.manager.ConfigManager
import com.uiforge.model.ui.UIStudioBlock
import com.uiforge.model.ui.UIStudioPage
import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolContent
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult
import com.uiforge.ui.uistudio.model.UIAssetLibrary
import com.uiforge.utils.AppLogger
import com.uiforge.utils.LocalFileStorage
import com.uiforge.utils.asset.AssetManifestHelper
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * 批量获取素材资产详细信息与图像数据工具 (GetAssetsTool)。
 *
 * 核心契约：
 * 遵循资产唯一 Hash 驱动铁律，接收一组素材哈希 [assetHashes]，
 * 批量返回其完备规格（文件名、真实尺寸、推断角色、所属目录树路径、页面图元引用反查）
 * 以及可选的高清 Base64 图像数据（供大模型多模态视觉直接审阅材质）。
 */
class GetAssetsTool(
    private val fileStorage: LocalFileStorage = LocalFileStorage()
) : ToolDefinition {

    override val name: String = "get_assets"

    override val description: String =
        "Batch query asset metadata (fileName, dimensions, role, folder, page references) by assetHashes, with optional Base64 image data (includeImageData=true) for visual inspection."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = true,
        idempotentHint = true
    )

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("required", buildJsonArray {
            add("assetHashes")
        })
        put("properties", buildJsonObject {
            put("assetHashes", buildJsonObject {
                put("type", "array")
                put("description", "Required: List of immutable asset hashes to query.")
                put("items", buildJsonObject {
                    put("type", "string")
                })
            })
            put("includeImageData", buildJsonObject {
                put("type", "boolean")
                put("description", "Optional: Include Base64 image data for visual review, default false.")
            })
            put("projectName", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Target project name. Defaults to the active project.")
            })
        })
    }

    @OptIn(ExperimentalEncodingApi::class)
    override suspend fun execute(
        arguments: JsonObject,
        onProgress: ((progress: Float, message: String?) -> Unit)?
    ): ToolResult = withContext(Dispatchers.Default) {
        val projName = arguments["projectName"]?.jsonPrimitive?.contentOrNull?.ifBlank { null }
            ?: ConfigManager().loadKey("CURRENT_ACTIVE_PROJECT")?.ifBlank { null }
            ?: "DefaultProject"

        val sanitized = projName.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")

        val rawHashes = arguments["assetHashes"]?.jsonArray?.mapNotNull {
            it.jsonPrimitive.contentOrNull?.trim()?.ifBlank { null }
        } ?: emptyList()

        if (rawHashes.isEmpty()) {
            return@withContext ToolResult(
                isError = true,
                content = listOf(ToolContent.Text(text = "❌ 参数 'assetHashes' 为空，必须传入至少一个素材唯一 Hash。"))
            )
        }

        val targetHashSet = rawHashes.toSet()
        val includeImage = arguments["includeImageData"]?.jsonPrimitive?.booleanOrNull ?: false

        onProgress?.invoke(0.2f, "正在检索工程 [$sanitized] 的素材库账本...")

        val library = com.uiforge.service.studio.StudioAssetManagerService.loadLibrary(
            projectName = sanitized,
            storage = fileStorage,
            preferActiveMemory = true
        )
        if (library.items.isEmpty()) {
            return@withContext ToolResult(
                isError = true,
                content = listOf(ToolContent.Text(text = "❌ 工程 [$sanitized] 素材库为空或未找到 asset_library.json 素材库账本。"))
            )
        }

        onProgress?.invoke(0.5f, "正在批量匹配 ${targetHashSet.size} 个素材哈希...")

        // 尝试加载当前工程的视图页面，用于反查图元对素材的引用
        val templateRepo = TemplateRepository(fileStorage)
        val project = templateRepo.getTemplateByName(sanitized)
        val usageMap = mutableMapOf<String, MutableList<JsonObject>>()

        project?.studioPages?.forEach { page: UIStudioPage ->
            fun scanBlock(block: UIStudioBlock) {
                val blockHash = block.assetHash
                if (!blockHash.isNullOrBlank() && blockHash in targetHashSet) {
                    val list = usageMap.getOrPut(blockHash) { mutableListOf() }
                    list.add(buildJsonObject {
                        put("viewId", page.id)
                        put("id", block.id)
                    })
                }
                block.children.forEach { scanBlock(it) }
            }
            page.blocks.forEach { scanBlock(it) }
        }

        val folderMap = library.folders.associateBy { it.id }
        val matchedItems = library.items.filter { it.hash in targetHashSet }

        val assetsJsonArray = buildJsonArray {
            for (item in matchedItems) {
                val folder = item.folderId?.let { folderMap[it] }
                val folderDisplayPath = if (folder != null) library.getFolderDisplayPath(folder.id) else ""
                val role = AssetManifestHelper.inferAssetRole(item.name)
                val usedList = usageMap[item.hash] ?: emptyList()

                var imageDataUri: String? = null
                if (includeImage && item.relativePath.isNotBlank()) {
                    try {
                        val file = TemplateFile(item.relativePath)
                        val bytes = file.readBytes()
                        if (bytes != null && bytes.isNotEmpty()) {
                            val base64 = Base64.encode(bytes)
                            val mime = when {
                                item.relativePath.endsWith(".webp", ignoreCase = true) -> "image/webp"
                                item.relativePath.endsWith(".jpg", ignoreCase = true) || item.relativePath.endsWith(".jpeg", ignoreCase = true) -> "image/jpeg"
                                else -> "image/png"
                            }
                            imageDataUri = "data:$mime;base64,$base64"
                        }
                    } catch (e: Exception) {
                        AppLogger.w("GetAssetsTool", "读取素材 [${item.name}] 图像数据失败: ${e.message}")
                    }
                }

                add(buildJsonObject {
                    put("hash", item.hash)
                    put("name", item.name)
                    put("width", item.width)
                    put("height", item.height)
                    put("category", item.category)
                    if (role != null) {
                        put("role", role)
                    } else {
                        put("role", JsonNull)
                    }
                    put("folderId", item.folderId)
                    put("folderName", folder?.name ?: "根目录")
                    put("folderPath", folderDisplayPath.ifBlank { "/" })
                    put("usedInBlocks", JsonArray(usedList))
                    if (imageDataUri != null) {
                        put("imageData", imageDataUri)
                    }
                })
            }
        }

        onProgress?.invoke(1.0f, "检索完成，命中 ${matchedItems.size}/${targetHashSet.size} 个素材。")

        val notFoundHashes = targetHashSet - matchedItems.map { it.hash }.toSet()

        val resultJson = buildJsonObject {
            put("projectName", sanitized)
            put("requestedCount", targetHashSet.size)
            put("foundCount", matchedItems.size)
            put("assets", assetsJsonArray)
            if (notFoundHashes.isNotEmpty()) {
                put("notFoundHashes", buildJsonArray {
                    notFoundHashes.forEach { add(it) }
                })
            }
        }

        ToolResult(content = listOf(ToolContent.Text(text = resultJson.toString())))
    }
}
