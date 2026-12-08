package com.uiforge.service.tool.shared

import com.uiforge.data.TemplateFile
import com.uiforge.data.repository.TemplateRepository
import com.uiforge.model.ui.SerialRect
import com.uiforge.service.LocalMattingService
import com.uiforge.service.mcp.McpUiActionPipeline
import com.uiforge.service.studio.NameConflictPolicy
import com.uiforge.service.studio.StudioAssetManagerService
import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult
import com.uiforge.utils.LocalFileStorage
import com.uiforge.utils.SmartEdgeSnapper
import com.uiforge.utils.cropImage
import com.uiforge.utils.readLocalFileBytes
import com.uiforge.utils.scaleImage
import kotlinx.serialization.json.*
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.Color
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.Paint
import org.jetbrains.skia.RRect
import org.jetbrains.skia.Rect
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Pure cross-platform Skia image processing and asset optimization tool.
 * Supports both single-operation mode and batch 'items' array mode.
 */
class ProcessImageSkiaTool(
    private val repository: TemplateRepository = TemplateRepository(),
    private val storage: LocalFileStorage = LocalFileStorage()
) : ToolDefinition {

    override val name: String = "process_image_skia"

    override val description: String =
        "Cross-platform Skia image processing tool (supports single operation or batch 'items' array). Reads from local imagePath, project assetHash, or imageBase64, applies operations (crop, resize, trim_transparent, round_corners, remove_bg, convert_png), optionally trims transparent edges after crop, and saves PNGs into the project asset library."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = false,
        destructiveHint = false,
        openWorldHint = false
    )

    override val timeoutMs: Long = 120_000L

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {
            put("action", buildJsonObject {
                put("type", "string")
                put("enum", buildJsonArray {
                    add("crop")
                    add("resize")
                    add("trim_transparent")
                    add("round_corners")
                    add("remove_bg")
                    add("convert_png")
                })
                put("description", "Single-item mode (or default action in batch mode): 'crop', 'resize', 'trim_transparent', 'round_corners', 'remove_bg', or 'convert_png'.")
            })
            put("imagePath", buildJsonObject {
                put("type", "string")
                put("description", "Input source option 1 (shared across batch items if omitted per item): Absolute local path to the source image.")
            })
            put("assetHash", buildJsonObject {
                put("type", "string")
                put("description", "Input source option 2 (shared across batch items if omitted per item): Asset hash in the project asset library.")
            })
            put("imageBase64", buildJsonObject {
                put("type", "string")
                put("description", "Input source option 3 (shared across batch items if omitted per item): Base64-encoded image data.")
            })
            put("projectName", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Target project name. Defaults to the currently active workspace project.")
            })
            put("cropBounds", buildJsonObject {
                put("type", "array")
                put("items", buildJsonObject { put("type", "number") })
                put("description", "For 'crop': Pixel bounds [left, top, right, bottom].")
            })
            put("cropBox", buildJsonObject {
                put("type", "array")
                put("items", buildJsonObject { put("type", "number") })
                put("description", "Alternative for 'crop': Normalized 0..1000 box [ymin, xmin, ymax, xmax].")
            })
            put("trimAfterCrop", buildJsonObject {
                put("type", "boolean")
                put("description", "Optional for 'crop': Automatically snap/trim transparent margins after cropping, default false.")
            })
            put("width", buildJsonObject {
                put("type", "integer")
                put("description", "For 'resize': Target output width in pixels.")
            })
            put("height", buildJsonObject {
                put("type", "integer")
                put("description", "For 'resize': Target output height in pixels.")
            })
            put("cornerRadius", buildJsonObject {
                put("type", "number")
                put("description", "Optional for 'round_corners': Corner radius in pixels, default 16.0.")
            })
            put("saveToLibrary", buildJsonObject {
                put("type", "boolean")
                put("description", "Optional: Save processed PNG(s) into the project asset library, default true.")
            })
            put("fileName", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Semantic file name (without extension) when saving to the asset library.")
            })
            put("folder", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Target subfolder path inside the asset library (e.g. 'buttons', 'icons').")
            })
            put("outputPath", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Absolute local file path to also write the processed PNG bytes.")
            })
            put("items", buildJsonObject {
                put("type", "array")
                put("description", "Batch mode: Array of operation items sharing top-level defaults (imagePath/assetHash/imageBase64/action/folder/saveToLibrary). Each item can override any field.")
                put("items", buildJsonObject {
                    put("type", "object")
                    put("properties", buildJsonObject {
                        put("action", buildJsonObject { put("type", "string") })
                        put("imagePath", buildJsonObject { put("type", "string") })
                        put("assetHash", buildJsonObject { put("type", "string") })
                        put("imageBase64", buildJsonObject { put("type", "string") })
                        put("cropBounds", buildJsonObject { put("type", "array"); put("items", buildJsonObject { put("type", "number") }) })
                        put("cropBox", buildJsonObject { put("type", "array"); put("items", buildJsonObject { put("type", "number") }) })
                        put("trimAfterCrop", buildJsonObject { put("type", "boolean") })
                        put("width", buildJsonObject { put("type", "integer") })
                        put("height", buildJsonObject { put("type", "integer") })
                        put("cornerRadius", buildJsonObject { put("type", "number") })
                        put("fileName", buildJsonObject { put("type", "string") })
                        put("folder", buildJsonObject { put("type", "string") })
                        put("outputPath", buildJsonObject { put("type", "string") })
                        put("saveToLibrary", buildJsonObject { put("type", "boolean") })
                    })
                })
            })
        })
    }

    @OptIn(ExperimentalEncodingApi::class)
    override suspend fun execute(
        arguments: JsonObject,
        onProgress: ((progress: Float, message: String?) -> Unit)?
    ): ToolResult {
        val explicitProject = arguments["projectName"]?.jsonPrimitive?.contentOrNull?.trim()
        val activeProject = McpUiActionPipeline.getActiveUiStudioViewModel()?.state?.project?.projectId?.takeIf { it.isNotBlank() }
        val projectName = explicitProject?.takeIf { it.isNotBlank() } ?: activeProject ?: "_common"
        val sanitizedProject = repository.sanitizeName(projectName)

        val defaultAction = arguments["action"]?.jsonPrimitive?.contentOrNull?.trim()
        val defaultImagePath = arguments["imagePath"]?.jsonPrimitive?.contentOrNull?.trim()
        val defaultAssetHash = arguments["assetHash"]?.jsonPrimitive?.contentOrNull?.trim()
        val defaultImageBase64 = arguments["imageBase64"]?.jsonPrimitive?.contentOrNull?.trim()
        val defaultFolder = arguments["folder"]?.jsonPrimitive?.contentOrNull?.trim() ?: ""
        val defaultSaveToLib = arguments["saveToLibrary"]?.jsonPrimitive?.booleanOrNull ?: true
        val defaultTrimAfterCrop = arguments["trimAfterCrop"]?.jsonPrimitive?.booleanOrNull ?: false

        val batchItems = (arguments["items"] as? JsonArray)?.mapNotNull { it as? JsonObject }
        val jobs: List<JsonObject> = if (!batchItems.isNullOrEmpty()) batchItems else listOf(arguments)
        val isBatch = !batchItems.isNullOrEmpty()

        // 缓存同一源图的字节与 Skia Image，避免批量裁剪同一图集时重复磁盘读取与解码
        val sourceCache = mutableMapOf<String, Pair<ByteArray, Image>>()
        val resultsJson = mutableListOf<JsonObject>()
        val failedList = mutableListOf<String>()

        jobs.forEachIndexed { idx, itemArgs ->
            val label = itemArgs["fileName"]?.jsonPrimitive?.contentOrNull?.trim() ?: "item_${idx + 1}"
            val action = itemArgs["action"]?.jsonPrimitive?.contentOrNull?.trim() ?: defaultAction
                ?: return@forEachIndexed run {
                    val err = "[$label] Missing 'action'."
                    if (!isBatch) return ToolResult.error("Parameter 'action' is required.")
                    failedList.add(err)
                }

            val imagePath = itemArgs["imagePath"]?.jsonPrimitive?.contentOrNull?.trim() ?: defaultImagePath
            val assetHash = itemArgs["assetHash"]?.jsonPrimitive?.contentOrNull?.trim() ?: defaultAssetHash
            val imageBase64 = itemArgs["imageBase64"]?.jsonPrimitive?.contentOrNull?.trim() ?: defaultImageBase64

            val cacheKey = when {
                !imagePath.isNullOrBlank() -> "path:$imagePath"
                !assetHash.isNullOrBlank() -> "hash:$assetHash"
                !imageBase64.isNullOrBlank() -> "b64:${imageBase64.hashCode()}"
                else -> {
                    val err = "[$label] Missing image source: provide 'imagePath', 'assetHash', or 'imageBase64'."
                    if (!isBatch) return ToolResult.error(err)
                    failedList.add(err)
                    return@forEachIndexed
                }
            }

            val cached = sourceCache[cacheKey]
            val (sourceBytes, srcImage) = if (cached != null) {
                cached
            } else {
                val bytes = loadSourceBytes(sanitizedProject, imagePath, assetHash, imageBase64)
                    .getOrElse { e ->
                        if (!isBatch) return ToolResult.error(e.message ?: "Failed to load source image.")
                        failedList.add("[$label] ${e.message}")
                        return@forEachIndexed
                    }
                val img = try {
                    Image.makeFromEncoded(bytes)
                } catch (e: Exception) {
                    val err = "Failed to decode image with Skia: ${e.message}"
                    if (!isBatch) return ToolResult.error(err)
                    failedList.add("[$label] $err")
                    return@forEachIndexed
                }
                (bytes to img).also { sourceCache[cacheKey] = it }
            }

            onProgress?.invoke((idx.toFloat() + 0.3f) / jobs.size, "Executing Skia '$action' ($label)...")
            val trimAfterCrop = itemArgs["trimAfterCrop"]?.jsonPrimitive?.booleanOrNull ?: defaultTrimAfterCrop
            val processedBytes = executeSingleSkiaOp(
                action = action,
                args = itemArgs,
                sourceBytes = sourceBytes,
                srcImage = srcImage,
                trimAfterCrop = trimAfterCrop
            ).getOrElse { e ->
                if (!isBatch) return ToolResult.error(e.message ?: "Skia operation failed.")
                failedList.add("[$label] ${e.message}")
                return@forEachIndexed
            }

            val outImg = try {
                Image.makeFromEncoded(processedBytes)
            } catch (e: Exception) {
                val err = "Failed to decode processed PNG: ${e.message}"
                if (!isBatch) return ToolResult.error(err)
                failedList.add("[$label] $err")
                return@forEachIndexed
            }

            val outputPath = itemArgs["outputPath"]?.jsonPrimitive?.contentOrNull?.trim()
            if (!outputPath.isNullOrBlank()) {
                try {
                    storage.saveBytesToFile(outputPath, processedBytes)
                } catch (e: Exception) {
                    val err = "Failed to write outputPath '$outputPath': ${e.message}"
                    if (!isBatch) return ToolResult.error(err)
                    failedList.add("[$label] $err")
                    return@forEachIndexed
                }
            }

            val saveToLibrary = itemArgs["saveToLibrary"]?.jsonPrimitive?.booleanOrNull ?: defaultSaveToLib
            val savedItem = if (saveToLibrary) {
                val baseName = itemArgs["fileName"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
                    ?: "skia_${action}"
                val folder = itemArgs["folder"]?.jsonPrimitive?.contentOrNull?.trim() ?: defaultFolder
                val saveRes = StudioAssetManagerService.saveImageToLibrary(
                    projectName = sanitizedProject,
                    imageBytes = processedBytes,
                    fileName = baseName,
                    folderPath = folder,
                    isTransparent = true,
                    autoRemoveBg = false,
                    conflictPolicy = NameConflictPolicy.AUTO_RENAME,
                    storage = storage,
                    syncActiveWorkspace = true,
                    showToast = false
                )
                if (saveRes.isFailure) {
                    val err = "Failed to save processed image to asset library: ${saveRes.exceptionOrNull()?.message}"
                    if (!isBatch) return ToolResult.error(err)
                    failedList.add("[$label] $err")
                    return@forEachIndexed
                }
                saveRes.getOrNull()
            } else null

            resultsJson.add(buildJsonObject {
                put("success", true)
                put("action", action)
                put("width", outImg.width)
                put("height", outImg.height)
                put("byteSize", processedBytes.size)
                if (!outputPath.isNullOrBlank()) put("outputPath", outputPath)
                if (savedItem != null) {
                    put("assetHash", savedItem.hash)
                    put("fileName", savedItem.relativePath.substringAfterLast('/'))
                    put("relativePath", savedItem.relativePath)
                    put("projectName", sanitizedProject)
                }
            })
        }

        if (resultsJson.isEmpty()) {
            return ToolResult.error("All Skia operations failed: ${failedList.joinToString("; ")}")
        }

        onProgress?.invoke(1.0f, "Done")
        if (!isBatch) {
            return ToolResult.text(resultsJson[0].toString())
        }

        val batchSummary = buildJsonObject {
            put("success", true)
            put("batchMode", true)
            put("processedCount", resultsJson.size)
            put("results", JsonArray(resultsJson))
            if (failedList.isNotEmpty()) {
                put("failedItems", JsonArray(failedList.map { JsonPrimitive(it) }))
            }
        }.toString()
        return ToolResult.text(batchSummary)
    }

    @OptIn(ExperimentalEncodingApi::class)
    private suspend fun loadSourceBytes(
        sanitizedProject: String,
        imagePath: String?,
        assetHash: String?,
        imageBase64: String?
    ): Result<ByteArray> {
        return when {
            !imageBase64.isNullOrBlank() -> {
                val clean = if (imageBase64.contains(",")) imageBase64.substringAfter(",") else imageBase64
                runCatching { Base64.decode(clean) }
            }
            !imagePath.isNullOrBlank() -> {
                val bytes = readLocalFileBytes(imagePath)
                if (bytes != null) Result.success(bytes)
                else Result.failure(IllegalArgumentException("Failed to read source image at path: $imagePath"))
            }
            !assetHash.isNullOrBlank() -> {
                val lib = StudioAssetManagerService.loadLibrary(sanitizedProject, storage)
                val item = lib.items.find { it.hash.equals(assetHash, ignoreCase = true) }
                    ?: return Result.failure(IllegalArgumentException("Asset with hash '$assetHash' not found in project '$sanitizedProject'."))
                val primaryFile = TemplateFile(item.relativePath)
                if (!primaryFile.exists()) {
                    return Result.failure(IllegalArgumentException("Physical asset file missing for hash '$assetHash' (${item.relativePath})."))
                }
                val bytes = primaryFile.readBytes()
                    ?: return Result.failure(IllegalArgumentException("Failed to read asset bytes for hash '$assetHash'."))
                Result.success(bytes)
            }
            else -> Result.failure(IllegalArgumentException("Missing image source."))
        }
    }

    private suspend fun executeSingleSkiaOp(
        action: String,
        args: JsonObject,
        sourceBytes: ByteArray,
        srcImage: Image,
        trimAfterCrop: Boolean
    ): Result<ByteArray> {
        val imgW = srcImage.width.toFloat()
        val imgH = srcImage.height.toFloat()

        return when (action) {
            "crop" -> {
                val pixelArr = args["cropBounds"]?.jsonArray?.mapNotNull { it.jsonPrimitive.floatOrNull }
                val normArr = args["cropBox"]?.jsonArray?.mapNotNull { it.jsonPrimitive.floatOrNull }
                val rect = when {
                    pixelArr != null && pixelArr.size == 4 -> {
                        SerialRect(pixelArr[0], pixelArr[1], pixelArr[2], pixelArr[3])
                    }
                    normArr != null && normArr.size == 4 -> {
                        SerialRect(
                            left = (normArr[1] / 1000f) * imgW,
                            top = (normArr[0] / 1000f) * imgH,
                            right = (normArr[3] / 1000f) * imgW,
                            bottom = (normArr[2] / 1000f) * imgH
                        )
                    }
                    else -> return Result.failure(IllegalArgumentException("For 'crop', provide either 'cropBounds' [left, top, right, bottom] or 'cropBox' [ymin, xmin, ymax, xmax]."))
                }
                if (rect.width <= 0f || rect.height <= 0f) {
                    return Result.failure(IllegalArgumentException("Invalid crop region: width and height must be positive (got ${rect.width}x${rect.height})."))
                }
                val cropped = cropImage(
                    imageBytes = sourceBytes,
                    bounds = rect,
                    originalWidth = imgW,
                    originalHeight = imgH,
                    isPng = true
                ) ?: return Result.failure(IllegalStateException("Skia cropImage returned null."))

                if (!trimAfterCrop) {
                    Result.success(cropped)
                } else {
                    val cImg = runCatching { Image.makeFromEncoded(cropped) }.getOrNull()
                        ?: return Result.success(cropped)
                    val cW = cImg.width.toFloat()
                    val cH = cImg.height.toFloat()
                    val snapRes = SmartEdgeSnapper.snapBounds(cropped, SerialRect(0f, 0f, cW, cH), cW, cH)
                    val trimmed = if (snapRes != null) {
                        cropImage(cropped, snapRes.logicalRect, cW, cH, isPng = true) ?: cropped
                    } else cropped
                    Result.success(trimmed)
                }
            }
            "resize" -> {
                val targetW = args["width"]?.jsonPrimitive?.intOrNull
                val targetH = args["height"]?.jsonPrimitive?.intOrNull
                if (targetW == null || targetH == null || targetW <= 0 || targetH <= 0) {
                    return Result.failure(IllegalArgumentException("For 'resize', positive integer 'width' and 'height' are required."))
                }
                val scaled = scaleImage(sourceBytes, targetW, targetH, isPng = true)
                    ?: return Result.failure(IllegalStateException("Skia scaleImage failed for ${targetW}x$targetH."))
                Result.success(scaled)
            }
            "trim_transparent" -> {
                val fullBounds = SerialRect(0f, 0f, imgW, imgH)
                val snapRes = SmartEdgeSnapper.snapBounds(
                    imageBytes = sourceBytes,
                    logicalBounds = fullBounds,
                    canvasWidth = imgW,
                    canvasHeight = imgH
                )
                val targetRect = snapRes?.logicalRect ?: fullBounds
                val trimmed = cropImage(
                    imageBytes = sourceBytes,
                    bounds = targetRect,
                    originalWidth = imgW,
                    originalHeight = imgH,
                    isPng = true
                ) ?: return Result.failure(IllegalStateException("Skia trim_transparent failed."))
                Result.success(trimmed)
            }
            "round_corners" -> {
                val radius = args["cornerRadius"]?.jsonPrimitive?.floatOrNull ?: 16f
                val rounded = applyRoundCornersSkia(srcImage, radius)
                    ?: return Result.failure(IllegalStateException("Skia round_corners failed."))
                Result.success(rounded)
            }
            "remove_bg" -> {
                val mattingService = LocalMattingService(storage)
                val out = mattingService.removeBackground(sourceBytes)
                    ?: return Result.failure(IllegalStateException("Background removal failed. Ensure Python/rembg environment is available."))
                Result.success(out)
            }
            "convert_png" -> {
                val data = srcImage.encodeToData(EncodedImageFormat.PNG, 100)
                    ?: return Result.failure(IllegalStateException("Skia PNG encoding failed."))
                Result.success(data.bytes)
            }
            else -> Result.failure(IllegalArgumentException("Unsupported action '$action'."))
        }
    }

    private fun applyRoundCornersSkia(srcImage: Image, radius: Float): ByteArray? {
        val w = srcImage.width
        val h = srcImage.height
        if (w <= 0 || h <= 0) return null
        val bitmap = Bitmap()
        bitmap.allocN32Pixels(w, h)
        val canvas = Canvas(bitmap)
        canvas.clear(Color.TRANSPARENT)
        val r = radius.coerceAtLeast(0f)
        val rrect = RRect.makeXYWH(0f, 0f, w.toFloat(), h.toFloat(), r, r)
        canvas.save()
        canvas.clipRRect(rrect, true)
        canvas.drawImage(srcImage, 0f, 0f, Paint().apply { isAntiAlias = true })
        canvas.restore()
        val outImage = Image.makeFromBitmap(bitmap)
        return outImage.encodeToData(EncodedImageFormat.PNG, 100)?.bytes
    }
}
