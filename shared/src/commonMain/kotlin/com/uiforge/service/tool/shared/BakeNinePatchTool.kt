package com.uiforge.service.tool.shared

import com.uiforge.model.ui.ImageResizeMode
import com.uiforge.model.ui.NinePatchConfig
import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult
import com.uiforge.utils.LocalFileStorage
import com.uiforge.utils.bakeNinePatchImage
import kotlinx.serialization.json.*
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Nine-patch image baking tool (supports single image and batch items[]).
 */
class BakeNinePatchTool(
    private val storage: LocalFileStorage = LocalFileStorage()
) : ToolDefinition {

    override val name: String = "bake_nine_patch"

    override val description: String =
        "Bake one or multiple images using nine-patch stretching/tiling rules into standalone high-resolution PNGs at target dimensions. Supports single-image parameters or batch 'items' array."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = false,
        idempotentHint = true
    )

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {
            put("imagePath", buildJsonObject {
                put("type", "string")
                put("description", "Single-image mode: Absolute local file path of the source image.")
            })
            put("targetWidth", buildJsonObject {
                put("type", "integer")
                put("description", "Single-image mode: Baked target width in pixels.")
            })
            put("targetHeight", buildJsonObject {
                put("type", "integer")
                put("description", "Single-image mode: Baked target height in pixels.")
            })
            put("ninePatchConfig", buildJsonObject {
                put("type", "object")
                put("description", "Optional: Nine-patch insets { left, right, top, bottom }.")
                put("properties", buildJsonObject {
                    put("left", buildJsonObject { put("type", "integer") })
                    put("right", buildJsonObject { put("type", "integer") })
                    put("top", buildJsonObject { put("type", "integer") })
                    put("bottom", buildJsonObject { put("type", "integer") })
                })
            })
            put("items", buildJsonObject {
                put("type", "array")
                put("description", "Batch mode: Array of objects { imagePath, targetWidth, targetHeight, ninePatchConfig } to bake multiple nine-patch assets in one call.")
                put("items", buildJsonObject {
                    put("type", "object")
                    put("properties", buildJsonObject {
                        put("imagePath", buildJsonObject { put("type", "string") })
                        put("targetWidth", buildJsonObject { put("type", "integer") })
                        put("targetHeight", buildJsonObject { put("type", "integer") })
                        put("ninePatchConfig", buildJsonObject { put("type", "object") })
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
        val batchItems = (arguments["items"] as? JsonArray)?.mapNotNull { it as? JsonObject }
        val isBatch = !batchItems.isNullOrEmpty()
        val jobs: List<JsonObject> = if (isBatch) batchItems!! else listOf(arguments)

        val resultsJson = mutableListOf<JsonObject>()
        val failedList = mutableListOf<String>()
        var singleBase64: String? = null
        var singleSummaryMsg: String? = null

        jobs.forEachIndexed { idx, itemArgs ->
            val imagePath = itemArgs["imagePath"]?.jsonPrimitive?.contentOrNull?.trim()
            if (imagePath.isNullOrBlank()) {
                val err = "Parameter 'imagePath' is required."
                if (!isBatch) return ToolResult.error(err)
                failedList.add("item[$idx]: $err")
                return@forEachIndexed
            }
            val targetWidth = itemArgs["targetWidth"]?.jsonPrimitive?.intOrNull ?: 100
            val targetHeight = itemArgs["targetHeight"]?.jsonPrimitive?.intOrNull ?: 100

            val npObj = (itemArgs["ninePatchConfig"] ?: arguments["ninePatchConfig"])?.let { it as? JsonObject }
            val left = npObj?.get("left")?.jsonPrimitive?.intOrNull ?: 0
            val right = npObj?.get("right")?.jsonPrimitive?.intOrNull ?: 0
            val top = npObj?.get("top")?.jsonPrimitive?.intOrNull ?: 0
            val bottom = npObj?.get("bottom")?.jsonPrimitive?.intOrNull ?: 0
            val npConfig = NinePatchConfig(left, right, top, bottom)

            onProgress?.invoke((idx.toFloat() + 0.3f) / jobs.size, "Baking nine-patch (${idx + 1}/${jobs.size})...")
            val bakedBytes = bakeNinePatchImage(
                sourcePath = imagePath,
                targetWidth = targetWidth,
                targetHeight = targetHeight,
                contentWidth = targetWidth,
                contentHeight = targetHeight,
                resizeMode = ImageResizeMode.NINE_PATCH,
                ninePatchConfig = npConfig
            )
            if (bakedBytes == null) {
                val err = "Nine-patch baking failed for '$imagePath' (${targetWidth}x$targetHeight)."
                if (!isBatch) return ToolResult.error(err)
                failedList.add(err)
                return@forEachIndexed
            }

            val outPath = imagePath.substringBeforeLast(".") + "_baked_${targetWidth}x${targetHeight}.png"
            try {
                storage.saveBytesToFile(outPath, bakedBytes)
            } catch (_: Throwable) {}

            if (!isBatch) {
                singleBase64 = Base64.encode(bakedBytes)
                singleSummaryMsg = "Nine-patch baked to ${targetWidth}x${targetHeight}. Saved PNG to: $outPath"
            }

            resultsJson.add(buildJsonObject {
                put("success", true)
                put("sourcePath", imagePath)
                put("outputPath", outPath)
                put("width", targetWidth)
                put("height", targetHeight)
            })
        }

        if (resultsJson.isEmpty()) {
            return ToolResult.error("All nine-patch baking tasks failed: ${failedList.joinToString("; ")}")
        }

        onProgress?.invoke(1.0f, "Baking complete")
        if (!isBatch && singleBase64 != null) {
            return ToolResult.image(
                base64Data = singleBase64!!,
                mimeType = "image/png",
                message = singleSummaryMsg!!
            )
        }

        return ToolResult.text(buildJsonObject {
            put("success", true)
            put("batchMode", true)
            put("processedCount", resultsJson.size)
            put("results", JsonArray(resultsJson))
            if (failedList.isNotEmpty()) {
                put("failedItems", JsonArray(failedList.map { JsonPrimitive(it) }))
            }
        }.toString())
    }
}
