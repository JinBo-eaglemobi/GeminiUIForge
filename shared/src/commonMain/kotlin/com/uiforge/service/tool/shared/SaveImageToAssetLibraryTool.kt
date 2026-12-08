package com.uiforge.service.tool.shared

import kotlinx.serialization.json.*
import com.uiforge.service.mcp.McpUiActionPipeline
import com.uiforge.service.studio.NameConflictPolicy
import com.uiforge.service.studio.StudioAssetManagerService
import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult
import com.uiforge.utils.LocalFileStorage
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Base64 图片受控落盘素材库专用工具（100% 复用公用服务 StudioAssetManagerService.saveImageToLibrary）
 */
class SaveImageToAssetLibraryTool(
    private val storage: LocalFileStorage = LocalFileStorage()
) : ToolDefinition {

    override val name: String = "save_image_to_asset_library"

    override val description: String =
        "Persist Base64 image data into the project asset library and register it in the asset ledger. Supports subfolder organization, semantic naming, and optional offline background removal (PNG). Obtain user approval before calling; returns assetHash and layout binding guidance."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = false,
        destructiveHint = false,
        openWorldHint = false
    )

    override val timeoutMs: Long = 60_000L

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {
            put("base64Data", buildJsonObject {
                put("type", "string")
                put("description", "Base64-encoded image data (raw Base64 or with 'data:image/...;base64,' prefix).")
            })
            put("fileName", buildJsonObject {
                put("type", "string")
                put("description", "Semantic file name without extension based on the image's UI role (e.g. 'bg_beach_soccer' or 'btn_spin_normal').")
            })
            put("folder", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Relative subfolder path inside the asset library (e.g. 'backgrounds', 'icons/buttons'). Defaults to root 'assets/image/'.")
            })
            put("isTransparent", buildJsonObject {
                put("type", "boolean")
                put("description", "Optional: Whether transparency is required. Defaults to false (saves high-quality JPG). If true, runs offline background removal and saves as PNG.")
            })
            put("projectName", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Target project name. Defaults to the currently active workspace project.")
            })
        })
        put("required", buildJsonArray {
            add("base64Data")
            add("fileName")
        })
    }

    @OptIn(ExperimentalEncodingApi::class)
    override suspend fun execute(
        arguments: JsonObject,
        onProgress: ((progress: Float, message: String?) -> Unit)?
    ): ToolResult {
        val rawBase64 = arguments["base64Data"]?.jsonPrimitive?.contentOrNull
            ?: return ToolResult.error("参数 'base64Data' 不能为空")
        val fileName = arguments["fileName"]?.jsonPrimitive?.contentOrNull?.trim()
            ?: return ToolResult.error("参数 'fileName' 不能为空")

        val folder = arguments["folder"]?.jsonPrimitive?.contentOrNull?.trim() ?: ""
        val isTransparent = arguments["isTransparent"]?.jsonPrimitive?.booleanOrNull ?: false

        val explicitProject = arguments["projectName"]?.jsonPrimitive?.contentOrNull?.trim()
        val activeProject = McpUiActionPipeline.getActiveUiStudioViewModel()?.state?.project?.projectId?.takeIf { it.isNotBlank() }
        val projectName = explicitProject?.takeIf { it.isNotBlank() } ?: activeProject ?: "_common"

        onProgress?.invoke(0.1f, "正在解析图片数据...")
        val cleanBase64 = if (rawBase64.contains(",")) rawBase64.substringAfter(",") else rawBase64
        val rawBytes = try {
            Base64.decode(cleanBase64.trim())
        } catch (e: Exception) {
            return ToolResult.error("Base64 数据解码失败: ${e.message}")
        }

        val saveRes = StudioAssetManagerService.saveImageToLibrary(
            projectName = projectName,
            imageBytes = rawBytes,
            fileName = fileName,
            folderPath = folder,
            isTransparent = isTransparent,
            autoRemoveBg = isTransparent,
            conflictPolicy = NameConflictPolicy.AUTO_RENAME,
            storage = storage,
            syncActiveWorkspace = true,
            showToast = false,
            onProgress = onProgress
        )

        return saveRes.fold(
            onSuccess = { assetItem ->
                val diskAbsPath = storage.getFilePath(assetItem.relativePath)
                val resultJson = buildJsonObject {
                    put("success", true)
                    put("assetHash", assetItem.hash)
                    put("assetFileName", assetItem.relativePath.substringAfterLast('/'))
                    put("relativePath", assetItem.relativePath)
                    put("fullPath", diskAbsPath)
                    put("width", assetItem.width)
                    put("height", assetItem.height)
                    put("isTransparent", isTransparent)
                    put(
                        "message",
                        "✅ 图片已成功落盘至素材库并登记资产 Hash: ${assetItem.hash}。\n" +
                            "【⚠️ 严格操作门禁】：本步骤仅完成了素材入库。若需要将该素材装配应用到界面画布，严禁擅自直接调用 edit_view_layout！" +
                            "你必须首先基于当前图元树进行人机工程学与层级分析，向用户输出完整的【装配方案卡片】，并在获得用户明确同意后方可执行装配！"
                    )
                }
                ToolResult.text(resultJson.toString())
            },
            onFailure = { err ->
                ToolResult.error(err.message ?: "保存图片至素材库失败")
            }
        )
    }
}
