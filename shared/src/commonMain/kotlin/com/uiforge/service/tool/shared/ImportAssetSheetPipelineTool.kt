package com.uiforge.service.tool.shared

import kotlinx.serialization.json.*
import com.uiforge.data.repository.TemplateRepository
import com.uiforge.model.assetsheet.NormalizedAssetItem
import com.uiforge.model.assetsheet.AssetSheetParseResult
import com.uiforge.model.ui.SerialRect
import com.uiforge.service.assetsheet.AssetSheetNormalizer
import com.uiforge.service.mcp.McpJobManager
import com.uiforge.service.mcp.McpUiActionPipeline
import com.uiforge.service.studio.NameConflictPolicy
import com.uiforge.service.studio.StudioAssetManagerService
import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult
import com.uiforge.utils.AppLogger
import com.uiforge.utils.LocalFileStorage
import com.uiforge.utils.SmartEdgeSnapper
import com.uiforge.utils.cropImage
import com.uiforge.utils.readLocalFileBytes
import org.jetbrains.skia.Image
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * AI sprite-sheet slicer tool (supports single sheet and batch sheets[]).
 * Requires explicit coordinate JSON (jsonContent or jsonPath) and slices source images
 * directly into the project asset library without modifying UI pages.
 */
class ImportAssetSheetPipelineTool(
    private val repository: TemplateRepository = TemplateRepository(),
    private val storage: LocalFileStorage = LocalFileStorage()
) : ToolDefinition {

    override val name: String = "import_asset_sheet_pipeline"

    override val description: String =
        "Slice one or multiple sprite sheets into transparent PNG assets and save them to the project asset library. Supports single-sheet arguments or batch 'sheets' array. Requires image source ('imagePath' or 'imageBase64') and explicit coordinates ('jsonContent' or 'jsonPath'). Does NOT create or overwrite UI pages."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = false,
        destructiveHint = false,
        openWorldHint = false
    )

    override val timeoutMs: Long = 180_000L

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {
            put("projectName", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Target project name. Defaults to the currently active workspace project.")
            })
            put("imagePath", buildJsonObject {
                put("type", "string")
                put("description", "Single-sheet mode: Absolute local path to the source image (provide either 'imagePath' or 'imageBase64').")
            })
            put("imageBase64", buildJsonObject {
                put("type", "string")
                put("description", "Single-sheet mode: Base64-encoded image data (raw or with 'data:image/...;base64,' prefix).")
            })
            put("jsonContent", buildJsonObject {
                put("type", "string")
                put("description", "Single-sheet mode: Raw JSON string describing slice boxes, e.g. [{\"id\":\"btn_spin\",\"bounds\":[left,top,right,bottom]}] or {\"items\":[...]}.")
            })
            put("jsonPath", buildJsonObject {
                put("type", "string")
                put("description", "Single-sheet mode: Absolute path to coordinate JSON file.")
            })
            put("coordinateFormat", buildJsonObject {
                put("type", "string")
                put("enum", buildJsonArray {
                    add("auto")
                    add("pixel_ltrb")
                    add("normalized_1000_yx")
                    add("xywh")
                })
                put("description", "Optional: Coordinate format of the input JSON ('auto' | 'pixel_ltrb' | 'normalized_1000_yx' | 'xywh'). Defaults to 'auto'. Use 'normalized_1000_yx' for Gemini 0..1000 [ymin, xmin, ymax, xmax] boxes, 'pixel_ltrb' for exact [left, top, right, bottom] pixels, or 'xywh' for [x, y, width, height].")
            })
            put("folder", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Relative subfolder inside the asset library to store sliced PNGs (e.g. 'sliced_ui').")
            })
            put("autoSnap", buildJsonObject {
                put("type", "boolean")
                put("description", "Optional: Snap crop bounds using alpha/contrast edges before slicing, default true.")
            })
            put("sheets", buildJsonObject {
                put("type", "array")
                put("description", "Batch mode: Array of sheet jobs to process in a single call. Each element accepts { imagePath, imageBase64, jsonContent, jsonPath, coordinateFormat, folder, autoSnap }.")
                put("items", buildJsonObject {
                    put("type", "object")
                    put("properties", buildJsonObject {
                        put("imagePath", buildJsonObject { put("type", "string") })
                        put("imageBase64", buildJsonObject { put("type", "string") })
                        put("jsonContent", buildJsonObject { put("type", "string") })
                        put("jsonPath", buildJsonObject { put("type", "string") })
                        put("coordinateFormat", buildJsonObject { put("type", "string") })
                        put("folder", buildJsonObject { put("type", "string") })
                        put("autoSnap", buildJsonObject { put("type", "boolean") })
                    })
                })
            })
            put("async", buildJsonObject {
                put("type", "boolean")
                put("description", "Optional: Run asynchronously and return jobId, default true.")
            })
        })
        put("required", buildJsonArray { })
    }

    override suspend fun execute(
        arguments: JsonObject,
        onProgress: ((progress: Float, message: String?) -> Unit)?
    ): ToolResult {
        val isAsync = arguments["async"]?.jsonPrimitive?.booleanOrNull ?: true
        if (isAsync) {
            val jobId = McpJobManager.submitJob(name) { progressReporter ->
                executeInternal(arguments, progressReporter)
            }
            val initialJson = buildJsonObject {
                put("success", true)
                put("jobId", jobId)
                put("status", "PENDING")
                put("message", "Job submitted asynchronously. Call 'get_job_status' with waitSeconds to poll for completion.")
            }.toString()
            return ToolResult.text(initialJson)
        }
        return executeInternal(arguments, onProgress)
    }

    @OptIn(ExperimentalEncodingApi::class)
    private suspend fun executeInternal(
        arguments: JsonObject,
        onProgress: ((progress: Float, message: String?) -> Unit)?
    ): ToolResult {
        val explicitProject = arguments["projectName"]?.jsonPrimitive?.contentOrNull?.trim()
        val activeProject = McpUiActionPipeline.getActiveUiStudioViewModel()?.state?.project?.projectId?.takeIf { it.isNotBlank() }
        val projectName = explicitProject?.takeIf { it.isNotBlank() } ?: activeProject
            ?: return ToolResult.error("Missing 'projectName' and no active workspace project is open.")
        val sanitizedName = repository.sanitizeName(projectName)

        val defaultFolder = arguments["folder"]?.jsonPrimitive?.contentOrNull?.trim() ?: ""
        val defaultAutoSnap = arguments["autoSnap"]?.jsonPrimitive?.booleanOrNull ?: true
        val defaultFormat = arguments["coordinateFormat"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase() ?: "auto"

        val batchSheets = (arguments["sheets"] as? JsonArray)?.mapNotNull { it as? JsonObject }
        val jobs: List<JsonObject> = if (!batchSheets.isNullOrEmpty()) batchSheets else listOf(arguments)

        val sheetSummaries = mutableListOf<JsonObject>()
        val allSavedAssets = mutableListOf<JsonObject>()
        val allFailed = mutableListOf<String>()

        jobs.forEachIndexed { jobIdx, jobArgs ->
            val jobPrefix = if (jobs.size > 1) "sheet[${jobIdx + 1}/${jobs.size}] " else ""
            val imagePath = jobArgs["imagePath"]?.jsonPrimitive?.contentOrNull?.trim()
            val imageBase64 = jobArgs["imageBase64"]?.jsonPrimitive?.contentOrNull?.trim()
            val jsonPath = jobArgs["jsonPath"]?.jsonPrimitive?.contentOrNull?.trim()
            val jsonContent = jobArgs["jsonContent"]?.jsonPrimitive?.contentOrNull?.trim()
            val folder = jobArgs["folder"]?.jsonPrimitive?.contentOrNull?.trim() ?: defaultFolder
            val autoSnap = jobArgs["autoSnap"]?.jsonPrimitive?.booleanOrNull ?: defaultAutoSnap
            val coordFormat = jobArgs["coordinateFormat"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase() ?: defaultFormat

            if (jsonContent.isNullOrBlank() && jsonPath.isNullOrBlank()) {
                val err = "${jobPrefix}Missing slicing coordinates: either 'jsonContent' or 'jsonPath' is required."
                if (jobs.size == 1) return ToolResult.error(err)
                allFailed.add(err)
                return@forEachIndexed
            }

            onProgress?.invoke(0.05f + 0.9f * (jobIdx.toFloat() / jobs.size), "${jobPrefix}Loading source image...")
            val imageBytes: ByteArray = when {
                !imageBase64.isNullOrBlank() -> {
                    val clean = if (imageBase64.contains(",")) imageBase64.substringAfter(",") else imageBase64
                    try {
                        Base64.decode(clean)
                    } catch (e: Exception) {
                        val err = "${jobPrefix}Failed to decode 'imageBase64': ${e.message}"
                        if (jobs.size == 1) return ToolResult.error(err)
                        allFailed.add(err)
                        return@forEachIndexed
                    }
                }
                !imagePath.isNullOrBlank() -> {
                    readLocalFileBytes(imagePath) ?: run {
                        val err = "${jobPrefix}Failed to read source image at path: $imagePath"
                        if (jobs.size == 1) return ToolResult.error(err)
                        allFailed.add(err)
                        return@forEachIndexed
                    }
                }
                else -> {
                    val err = "${jobPrefix}Missing image source: either 'imagePath' or 'imageBase64' is required."
                    if (jobs.size == 1) return ToolResult.error(err)
                    allFailed.add(err)
                    return@forEachIndexed
                }
            }

            val skiaImage = try {
                Image.makeFromEncoded(imageBytes)
            } catch (e: Exception) {
                val err = "${jobPrefix}Failed to decode image with Skia: ${e.message}"
                if (jobs.size == 1) return ToolResult.error(err)
                allFailed.add(err)
                return@forEachIndexed
            }
            val imgWidth = skiaImage.width.toFloat()
            val imgHeight = skiaImage.height.toFloat()

            val rawJson = if (!jsonContent.isNullOrBlank()) {
                jsonContent
            } else {
                readLocalFileBytes(jsonPath!!)?.decodeToString() ?: run {
                    val err = "${jobPrefix}Failed to read coordinate JSON file: $jsonPath"
                    if (jobs.size == 1) return ToolResult.error(err)
                    allFailed.add(err)
                    return@forEachIndexed
                }
            }

            val parseResult: AssetSheetParseResult = AssetSheetNormalizer.normalizeJsonOffline(rawJson)
            if (parseResult.items.isEmpty()) {
                val err = "${jobPrefix}No valid slice items parsed from coordinate JSON."
                if (jobs.size == 1) return ToolResult.error(err)
                allFailed.add(err)
                return@forEachIndexed
            }

            // 仅当输入 JSON 显式声明了 canvas 尺寸时才采用它作为基准；否则严格使用真实图片像素尺寸
            val hasExplicitCanvas = rawJsonHasExplicitCanvas(rawJson)
            val logicalCanvasW = if (hasExplicitCanvas && parseResult.canvasWidth > 0f) parseResult.canvasWidth else imgWidth
            val logicalCanvasH = if (hasExplicitCanvas && parseResult.canvasHeight > 0f) parseResult.canvasHeight else imgHeight

            var finalItems = normalizeItemsByCoordinateFormat(
                items = parseResult.items,
                rawJson = rawJson,
                format = coordFormat,
                canvasW = logicalCanvasW,
                canvasH = logicalCanvasH
            )

            if (autoSnap) {
                finalItems = finalItems.map { item ->
                    try {
                        val snapRes = SmartEdgeSnapper.snapBounds(
                            imageBytes = imageBytes,
                            logicalBounds = item.bounds,
                            canvasWidth = logicalCanvasW,
                            canvasHeight = logicalCanvasH
                        )
                        if (snapRes != null) item.copy(bounds = snapRes.logicalRect) else item
                    } catch (e: Exception) {
                        AppLogger.w("ImportAssetSheetPipelineTool", "Snap error [${item.id}]: ${e.message}")
                        item
                    }
                }
            }

            val sheetAssets = mutableListOf<JsonObject>()
            for ((idx, item) in finalItems.withIndex()) {
                val sliceProgress = (jobIdx.toFloat() + (idx + 1).toFloat() / finalItems.size.coerceAtLeast(1)) / jobs.size
                onProgress?.invoke(0.1f + 0.85f * sliceProgress, "${jobPrefix}Saving slice ${idx + 1}/${finalItems.size}: ${item.id}")

                val sliceBytes = cropImage(
                    imageBytes = imageBytes,
                    bounds = item.bounds,
                    originalWidth = logicalCanvasW,
                    originalHeight = logicalCanvasH,
                    isPng = true
                )
                if (sliceBytes == null || sliceBytes.isEmpty()) {
                    allFailed.add("${jobPrefix}${item.id} (crop returned empty)")
                    continue
                }

                val saveRes = StudioAssetManagerService.saveImageToLibrary(
                    projectName = sanitizedName,
                    imageBytes = sliceBytes,
                    fileName = item.id,
                    folderPath = folder,
                    isTransparent = true,
                    autoRemoveBg = false,
                    conflictPolicy = NameConflictPolicy.AUTO_RENAME,
                    storage = storage,
                    syncActiveWorkspace = true,
                    showToast = false
                )
                val savedItem = saveRes.getOrNull()
                if (savedItem != null) {
                    val assetObj = buildJsonObject {
                        put("id", item.id)
                        put("fileName", savedItem.relativePath.substringAfterLast('/'))
                        put("relativePath", savedItem.relativePath)
                        put("assetHash", savedItem.hash)
                        put("width", savedItem.width)
                        put("height", savedItem.height)
                    }
                    sheetAssets.add(assetObj)
                    allSavedAssets.add(assetObj)
                } else {
                    allFailed.add("${jobPrefix}${item.id} (${saveRes.exceptionOrNull()?.message ?: "save failed"})")
                }
            }

            sheetSummaries.add(buildJsonObject {
                put("sheetIndex", jobIdx)
                put("sourceWidth", skiaImage.width)
                put("sourceHeight", skiaImage.height)
                put("savedCount", sheetAssets.size)
                put("assets", JsonArray(sheetAssets))
            })
        }

        if (allSavedAssets.isEmpty()) {
            return ToolResult.error("All slices failed to process: ${allFailed.joinToString("; ")}")
        }

        onProgress?.invoke(1.0f, "Slicing complete.")
        val resultJson = buildJsonObject {
            put("success", true)
            put("projectName", sanitizedName)
            put("batchMode", jobs.size > 1)
            put("sheetCount", sheetSummaries.size)
            if (sheetSummaries.size == 1) {
                put("sourceWidth", sheetSummaries[0]["sourceWidth"]!!)
                put("sourceHeight", sheetSummaries[0]["sourceHeight"]!!)
            } else {
                put("sheets", JsonArray(sheetSummaries))
            }
            put("savedCount", allSavedAssets.size)
            put("assets", JsonArray(allSavedAssets))
            if (allFailed.isNotEmpty()) {
                put("failedSlices", JsonArray(allFailed.map { JsonPrimitive(it) }))
            }
        }.toString()

        return ToolResult.text(resultJson)
    }

    private fun rawJsonHasExplicitCanvas(rawJson: String): Boolean {
        return runCatching {
            val el = Json.parseToJsonElement(rawJson)
            el is JsonObject && (el.containsKey("canvas") || el.containsKey("canvasWidth"))
        }.getOrDefault(false)
    }

    private fun normalizeItemsByCoordinateFormat(
        items: List<NormalizedAssetItem>,
        rawJson: String,
        format: String,
        canvasW: Float,
        canvasH: Float
    ): List<NormalizedAssetItem> {
        val effectiveFormat = if (format == "auto") {
            val looksLikeBox2d = rawJson.contains("\"box_2d\"") || rawJson.contains("\"box2d\"")
            if (looksLikeBox2d) "normalized_1000_yx" else "pixel_ltrb"
        } else format

        return when (effectiveFormat) {
            "normalized_1000_yx" -> items.map { item ->
                // 如果 normalizeJsonOffline 已经将 box_2d 按 [ymin, xmin, ymax, xmax] 读入了 bounds(left=ymin, top=xmin, right=ymax, bottom=xmax)
                // 或传入标准 bounds=[ymin, xmin, ymax, xmax]，这里检查是否全在 0..1000 内并转换
                val b = item.bounds
                if (rawJson.contains("\"box_2d\"")) {
                    // AssetSheetNormalizer 已识别 box_2d 字段并完成解析，仅按 canvas 映射即可
                    item
                } else {
                    val left = (b.top / 1000f) * canvasW
                    val top = (b.left / 1000f) * canvasH
                    val right = (b.bottom / 1000f) * canvasW
                    val bottom = (b.right / 1000f) * canvasH
                    item.copy(bounds = SerialRect(left, top, right, bottom))
                }
            }
            "xywh" -> items.map { item ->
                val b = item.bounds
                // 将 [x, y, w, h] 解析成的 (left=x, top=y, right=w, bottom=h) 转为 (x, y, x+w, y+h)
                item.copy(bounds = SerialRect(b.left, b.top, b.left + b.right, b.top + b.bottom))
            }
            else -> items
        }
    }
}
