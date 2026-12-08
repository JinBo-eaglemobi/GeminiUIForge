package com.uiforge.service.tool.shared

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import com.uiforge.data.repository.TemplateRepository
import com.uiforge.manager.ConfigManager
import com.uiforge.service.mcp.McpUiActionPipeline
import com.uiforge.service.studio.StudioAssetManagerService
import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolContent
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult
import com.uiforge.utils.LocalFileStorage

/**
 * 通用素材库管理工具 (ManageAssetLibraryTool)。
 *
 * 100% 委托调用公用服务 [StudioAssetManagerService]，与界面手动操作共用同一套底层物理同步实现。
 */
class ManageAssetLibraryTool(
    private val fileStorage: LocalFileStorage = LocalFileStorage(),
    private val repository: TemplateRepository = TemplateRepository()
) : ToolDefinition {

    override val name: String = "manage_asset_library"

    override val description: String =
        "Full-lifecycle asset library manager for UI Studio projects. Supports 9 actions:\n" +
            "1. list_assets: List folder structure and assets, optionally filtered by folderId or category.\n" +
            "2. search_assets: Fuzzy search assets by keyword across display names and categories.\n" +
            "3. create_folder: Create a new asset folder on disk (optionally under parentFolderId).\n" +
            "4. rename_folder: Rename a folder (requires folderId and newName; updates disk path).\n" +
            "5. delete_folder: Delete a folder recursively (destructive; requires confirmDestructive=true).\n" +
            "6. rename_asset: Rename an asset slice (requires assetHash and newName).\n" +
            "7. move_asset: Move an asset to targetFolderId (empty or null moves to root).\n" +
            "8. delete_asset: Delete a specific asset (destructive; requires confirmDestructive=true).\n" +
            "9. bind_to_block: Bind an asset slice to a target UI block by assetHash or assetFileName."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = false,
        idempotentHint = false
    )

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("required", buildJsonArray {
            add("projectName")
            add("action")
        })
        put("properties", buildJsonObject {
            put("projectName", buildJsonObject {
                put("type", "string")
                put("description", "Target project name (e.g. 'New_UI_Project').")
            })
            put("action", buildJsonObject {
                put("type", "string")
                put("description", "Asset library management action to execute.")
                put("enum", buildJsonArray {
                    add("list_assets")
                    add("get_assets")
                    add("search_assets")
                    add("create_folder")
                    add("rename_folder")
                    add("delete_folder")
                    add("rename_asset")
                    add("move_asset")
                    add("delete_asset")
                    add("bind_to_block")
                })
            })
            put("folderId", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Folder ID (for list_assets filtering, rename_folder, or delete_folder). Use 'root' or empty string for root.")
            })
            put("folderName", buildJsonObject {
                put("type", "string")
                put("description", "Optional: New folder name for create_folder (or use newName).")
            })
            put("parentFolderId", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Parent folder ID for create_folder. Omit or pass empty string for top-level folder.")
            })
            put("assetHash", buildJsonObject {
                put("type", "string")
                put("description", "Optional: 16-char asset content hash used to identify an asset or for bind_to_block.")
            })
            put("assetHashes", buildJsonObject {
                put("type", "array")
                put("description", "Optional: Array of asset hashes for batch retrieval in get_assets.")
                put("items", buildJsonObject { put("type", "string") })
            })
            put("newName", buildJsonObject {
                put("type", "string")
                put("description", "Optional: New name (used by create_folder, rename_folder, rename_asset).")
            })
            put("targetFolderId", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Destination folder ID for move_asset. Empty string or null moves to root.")
            })
            put("id", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Target UI block id for bind_to_block.")
            })
            put("assetFileName", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Asset filename or display name for lookup in bind_to_block.")
            })
            put("keyword", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Search keyword for search_assets.")
            })
            put("category", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Business category tag filter (e.g. 'button', 'icon', 'symbol', 'default').")
            })
            put("confirmDestructive", buildJsonObject {
                put("type", "boolean")
                put("description", "Optional: Explicit confirmation flag for destructive actions (delete_asset, delete_folder). Blocked if false.")
            })
        })
    }

    override suspend fun execute(
        arguments: JsonObject,
        onProgress: ((progress: Float, message: String?) -> Unit)?
    ): ToolResult = withContext(Dispatchers.Default) {
        val rawProj = arguments["projectName"]?.jsonPrimitive?.contentOrNull?.trim()
        val activeProj = McpUiActionPipeline.getActiveUiStudioViewModel()?.state?.project?.projectId
        val projectName = if (!rawProj.isNullOrBlank()) rawProj else {
            activeProj ?: ConfigManager().loadKey("CURRENT_ACTIVE_PROJECT")?.ifBlank { null } ?: "DefaultProject"
        }
        val sanitized = projectName.trim().replace(" ", "_")

        val action = arguments["action"]?.jsonPrimitive?.contentOrNull?.trim()
            ?: return@withContext ToolResult.error("❌ 缺少必填参数 'action'。")

        val currentLib = StudioAssetManagerService.loadLibrary(sanitized, fileStorage)

        when (action) {
            "list_assets" -> {
                val folderFilter = arguments["folderId"]?.jsonPrimitive?.contentOrNull?.trim()
                val categoryFilter = arguments["category"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase()

                val filteredItems = currentLib.items.filter { item ->
                    val folderMatch = when {
                        folderFilter == null -> true
                        folderFilter.isEmpty() || folderFilter.equals("root", ignoreCase = true) || folderFilter.equals("null", ignoreCase = true) -> item.folderId == null
                        else -> item.folderId == folderFilter
                    }
                    val catMatch = if (categoryFilter.isNullOrBlank()) true else item.category.lowercase() == categoryFilter
                    folderMatch && catMatch
                }

                val folderAssetCount = currentLib.items.groupingBy { it.folderId }.eachCount()
                val folderListJson = currentLib.folders.map { folder ->
                    buildJsonObject {
                        put("id", folder.id)
                        put("name", folder.name)
                        put("path", currentLib.getFolderDisplayPath(folder.id))
                        put("parentFolderId", folder.parentFolderId)
                        put("assetCount", folderAssetCount[folder.id] ?: 0)
                    }
                }

                val assetListJson = filteredItems.map { item ->
                    buildJsonObject {
                        put("hash", item.hash)
                        put("name", item.name)
                        put("width", item.width)
                        put("height", item.height)
                        put("category", item.category)
                        put("folderId", item.folderId)
                        put("updatedAt", item.updatedAt)
                    }
                }

                val resultObj = buildJsonObject {
                    put("projectName", sanitized)
                    put("totalFolders", currentLib.folders.size)
                    put("totalAssets", currentLib.items.size)
                    put("filteredAssetsCount", filteredItems.size)
                    put("folders", JsonArray(folderListJson))
                    put("assets", JsonArray(assetListJson))
                }
                ToolResult.text(resultObj.toString())
            }

            "get_assets" -> {
                val hashesArray = arguments["assetHashes"]?.jsonArray
                val singleHash = arguments["assetHash"]?.jsonPrimitive?.contentOrNull?.trim()
                val targetHashes = when {
                    hashesArray != null -> hashesArray.mapNotNull { it.jsonPrimitive.contentOrNull?.trim()?.ifBlank { null } }
                    !singleHash.isNullOrBlank() -> listOf(singleHash)
                    else -> emptyList()
                }
                if (targetHashes.isEmpty()) {
                    return@withContext ToolResult.error("❌ 'get_assets' 动作缺少必填参数 'assetHashes' 或 'assetHash'。")
                }
                val delegateArgs = buildJsonObject {
                    put("projectName", sanitized)
                    put("assetHashes", buildJsonArray { targetHashes.forEach { add(it) } })
                    arguments["includeImageData"]?.let { put("includeImageData", it) }
                }
                GetAssetsTool(fileStorage).execute(delegateArgs, onProgress)
            }

            "search_assets" -> {
                val keyword = arguments["keyword"]?.jsonPrimitive?.contentOrNull?.trim()
                    ?: return@withContext ToolResult.error("❌ 'search_assets' 动作缺少必填参数 'keyword'。")

                val kwLower = keyword.lowercase()
                val matched = currentLib.items.filter {
                    it.name.lowercase().contains(kwLower) ||
                        it.category.lowercase().contains(kwLower) ||
                        it.hash.lowercase().contains(kwLower)
                }

                val matchedJson = matched.map { item ->
                    buildJsonObject {
                        put("hash", item.hash)
                        put("name", item.name)
                        put("width", item.width)
                        put("height", item.height)
                        put("category", item.category)
                        put("folderId", item.folderId)
                        put("folderPath", item.folderId?.let { currentLib.getFolderDisplayPath(it) })
                    }
                }

                val resultObj = buildJsonObject {
                    put("projectName", sanitized)
                    put("keyword", keyword)
                    put("matchCount", matched.size)
                    put("matches", JsonArray(matchedJson))
                }
                ToolResult.text(resultObj.toString())
            }

            "create_folder" -> {
                val folderName = arguments["folderName"]?.jsonPrimitive?.contentOrNull?.trim()
                    ?: arguments["newName"]?.jsonPrimitive?.contentOrNull?.trim()
                    ?: return@withContext ToolResult.error("❌ 'create_folder' 缺少必填参数 'folderName' 或 'newName'。")
                val parentFolderId = arguments["parentFolderId"]?.jsonPrimitive?.contentOrNull

                val res = StudioAssetManagerService.createFolder(
                    projectName = sanitized,
                    folderName = folderName,
                    parentFolderId = parentFolderId,
                    storage = fileStorage,
                    syncActiveWorkspace = true,
                    showToast = false
                )
                res.fold(
                    onSuccess = { folder ->
                        ToolResult.text(buildJsonObject {
                            put("status", "success")
                            put("message", "文件夹 '${folder.name}' 创建成功（已同步创建物理目录）")
                            put("folderId", folder.id)
                            put("name", folder.name)
                            put("parentFolderId", folder.parentFolderId)
                        }.toString())
                    },
                    onFailure = { err -> ToolResult.error("❌ ${err.message}") }
                )
            }

            "rename_folder" -> {
                val folderId = arguments["folderId"]?.jsonPrimitive?.contentOrNull?.trim()
                    ?: return@withContext ToolResult.error("❌ 'rename_folder' 缺少必填参数 'folderId'。")
                val newName = arguments["newName"]?.jsonPrimitive?.contentOrNull?.trim()
                    ?: return@withContext ToolResult.error("❌ 'rename_folder' 缺少必填参数 'newName'。")

                val res = StudioAssetManagerService.renameFolder(
                    projectName = sanitized,
                    folderId = folderId,
                    newName = newName,
                    storage = fileStorage,
                    syncActiveWorkspace = true,
                    showToast = false
                )
                res.fold(
                    onSuccess = { folder ->
                        ToolResult.text(buildJsonObject {
                            put("status", "success")
                            put("message", "文件夹已成功重命名为 '${folder.name}'（物理目录与子素材路径已同步更新）")
                            put("folderId", folder.id)
                            put("newName", folder.name)
                        }.toString())
                    },
                    onFailure = { err -> ToolResult.error("❌ ${err.message}") }
                )
            }

            "delete_folder" -> {
                val confirmDestructive = arguments["confirmDestructive"]?.jsonPrimitive?.booleanOrNull ?: false
                if (!confirmDestructive) {
                    return@withContext ToolResult.error("⚠️【破坏性操作警示】删除文件夹将永久物理删除该目录及内部全部素材。如确认删除，请显式传入 confirmDestructive: true。")
                }
                val folderId = arguments["folderId"]?.jsonPrimitive?.contentOrNull?.trim()
                    ?: return@withContext ToolResult.error("❌ 'delete_folder' 缺少必填参数 'folderId'。")

                val res = StudioAssetManagerService.deleteFolder(
                    projectName = sanitized,
                    folderId = folderId,
                    storage = fileStorage,
                    syncActiveWorkspace = true,
                    showToast = false
                )
                res.fold(
                    onSuccess = { deletedAssetCount ->
                        ToolResult.text(buildJsonObject {
                            put("status", "success")
                            put("message", "文件夹 (ID: $folderId) 及其内部 $deletedAssetCount 个素材已从磁盘彻底物理删除")
                            put("deletedFolderId", folderId)
                            put("deletedAssetCount", deletedAssetCount)
                        }.toString())
                    },
                    onFailure = { err -> ToolResult.error("❌ ${err.message}") }
                )
            }

            "rename_asset" -> {
                val assetHash = arguments["assetHash"]?.jsonPrimitive?.contentOrNull?.trim()
                    ?: return@withContext ToolResult.error("❌ 'rename_asset' 缺少必填参数 'assetHash'。")
                val newName = arguments["newName"]?.jsonPrimitive?.contentOrNull?.trim()
                    ?: return@withContext ToolResult.error("❌ 'rename_asset' 缺少必填参数 'newName'。")

                val res = StudioAssetManagerService.renameAsset(
                    projectName = sanitized,
                    assetHash = assetHash,
                    newName = newName,
                    storage = fileStorage,
                    syncActiveWorkspace = true,
                    showToast = false
                )
                res.fold(
                    onSuccess = { item ->
                        ToolResult.text(buildJsonObject {
                            put("status", "success")
                            put("message", "素材已成功重命名为 '${item.name}'")
                            put("assetHash", item.hash)
                            put("newName", item.name)
                        }.toString())
                    },
                    onFailure = { err -> ToolResult.error("❌ ${err.message}") }
                )
            }

            "move_asset" -> {
                val assetHash = arguments["assetHash"]?.jsonPrimitive?.contentOrNull?.trim()
                    ?: return@withContext ToolResult.error("❌ 'move_asset' 缺少必填参数 'assetHash'。")
                val targetFolderId = arguments["targetFolderId"]?.jsonPrimitive?.contentOrNull

                val res = StudioAssetManagerService.moveAssets(
                    projectName = sanitized,
                    assetHashes = setOf(assetHash),
                    targetFolderId = targetFolderId,
                    storage = fileStorage,
                    syncActiveWorkspace = true,
                    showToast = false
                )
                res.fold(
                    onSuccess = {
                        ToolResult.text(buildJsonObject {
                            put("status", "success")
                            put("message", "素材 (hash: $assetHash) 已成功移动并更新物理路径")
                            put("assetHash", assetHash)
                            put("targetFolderId", targetFolderId)
                        }.toString())
                    },
                    onFailure = { err -> ToolResult.error("❌ ${err.message}") }
                )
            }

            "delete_asset" -> {
                val confirmDestructive = arguments["confirmDestructive"]?.jsonPrimitive?.booleanOrNull ?: false
                if (!confirmDestructive) {
                    return@withContext ToolResult.error("⚠️【破坏性操作警示】删除素材将永久删除对应本地物理切片文件。如确认删除，请显式传入 confirmDestructive: true。")
                }
                val assetHash = arguments["assetHash"]?.jsonPrimitive?.contentOrNull?.trim()
                    ?: return@withContext ToolResult.error("❌ 'delete_asset' 缺少必填参数 'assetHash'。")

                val res = StudioAssetManagerService.deleteAssets(
                    projectName = sanitized,
                    targetHashes = setOf(assetHash),
                    storage = fileStorage,
                    syncActiveWorkspace = true,
                    showToast = false
                )
                res.fold(
                    onSuccess = {
                        ToolResult.text(buildJsonObject {
                            put("status", "success")
                            put("message", "素材 (Hash: $assetHash) 已成功物理删除")
                            put("deletedAssetHash", assetHash)
                        }.toString())
                    },
                    onFailure = { err -> ToolResult.error("❌ ${err.message}") }
                )
            }

            "bind_to_block" -> {
                val targetId = arguments["id"]?.jsonPrimitive?.contentOrNull?.trim()
                    ?: return@withContext ToolResult.error("❌ 'bind_to_block' 缺少必填参数 'id'。")
                val assetHash = arguments["assetHash"]?.jsonPrimitive?.contentOrNull?.trim()
                val assetFileName = arguments["assetFileName"]?.jsonPrimitive?.contentOrNull?.trim()
                    ?: arguments["newName"]?.jsonPrimitive?.contentOrNull?.trim()

                val updateArgs = buildJsonObject {
                    put("projectName", sanitized)
                    put("id", targetId)
                    if (!assetHash.isNullOrBlank()) put("assetHash", assetHash)
                    if (!assetFileName.isNullOrBlank()) put("assetFileName", assetFileName)
                }
                UpdateBlockTool(repository = repository, fileStorage = fileStorage).execute(updateArgs, onProgress)
            }

            else -> ToolResult.error("❌ 未知的 action '$action'。")
        }
    }
}
