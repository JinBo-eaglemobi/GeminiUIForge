package com.uiforge.service.tool.shared

import com.uiforge.service.LocalMattingService
import com.uiforge.service.mcp.McpJobManager
import com.uiforge.service.mcp.McpUiActionPipeline
import com.uiforge.service.studio.NameConflictPolicy
import com.uiforge.service.studio.StudioAssetManagerService
import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult
import com.uiforge.utils.LocalFileStorage
import com.uiforge.utils.readLocalFileBytes
import kotlinx.serialization.json.*
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Local offline background removal tool (supports single image and batch items[]).
 */
class RemoveBackgroundTool(
    private val storage: LocalFileStorage = LocalFileStorage()
) : ToolDefinition {

    override val name: String = "remove_background"

    override val description: String =
        "Invoke the local Python offline background removal engine (rembg/pillow) to remove backgrounds and output transparent PNGs. Supports single-image mode ('imagePath') or batch mode ('items' array), and optional saving to the project asset library."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = false,
        idempotentHint = true
    )

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {
            put("imagePath", buildJsonObject {
                put("type", "string")
                put("description", "Single-image mode: Absolute local path to the source image file.")
            })
            put("saveToLibrary", buildJsonObject {
                put("type", "boolean")
                put("description", "Optional: Save the transparent PNG into the active project's asset library and return its assetHash (default false).")
            })
            put("projectName", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Target project name when saveToLibrary is true.")
            })
            put("folder", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Subfolder inside the asset library when saveToLibrary is true.")
            })
            put("items", buildJsonObject {
                put("type", "array")
                put("description", "Batch mode: Array of objects { imagePath, fileName, folder, saveToLibrary } to remove backgrounds from multiple images in one call.")
                put("items", buildJsonObject {
                    put("type", "object")
                    put("properties", buildJsonObject {
                        put("imagePath", buildJsonObject { put("type", "string") })
                        put("fileName", buildJsonObject { put("type", "string") })
                        put("folder", buildJsonObject { put("type", "string") })
                        put("saveToLibrary", buildJsonObject { put("type", "boolean") })
                    })
                })
            })
            put("async", buildJsonObject {
                put("type", "boolean")
                put("description", "Optional: Execute asynchronously (defaults to true, returning a jobId for get_job_status polling). Pass false to block synchronously.")
            })
        })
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
        val batchItems = (arguments["items"] as? JsonArray)?.mapNotNull { it as? JsonObject }
        val isBatch = !batchItems.isNullOrEmpty()
        val jobs: List<JsonObject> = if (isBatch) batchItems!! else listOf(arguments)

        val defaultSaveToLib = arguments["saveToLibrary"]?.jsonPrimitive?.booleanOrNull ?: false
        val defaultFolder = arguments["folder"]?.jsonPrimitive?.contentOrNull?.trim() ?: ""
        val activeProject = McpUiActionPipeline.getActiveUiStudioViewModel()?.state?.project?.projectId?.takeIf { it.isNotBlank() }
        val projectName = arguments["projectName"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            ?: activeProject ?: "_common"

        val mattingService = LocalMattingService(storage)
        val resultsJson = mutableListOf<JsonObject>()
        val failedList = mutableListOf<String>()
        var singleBase64: String? = null
        var singleOutPath: String? = null

        jobs.forEachIndexed { idx, itemArgs ->
            val imagePath = itemArgs["imagePath"]?.jsonPrimitive?.contentOrNull?.trim()
            if (imagePath.isNullOrBlank()) {
                val err = "Parameter 'imagePath' is required."
                if (!isBatch) return ToolResult.error(err)
                failedList.add("item[$idx]: $err")
                return@forEachIndexed
            }

            onProgress?.invoke((idx.toFloat() + 0.2f) / jobs.size, "Removing background (${idx + 1}/${jobs.size})...")
            val rawBytes = readLocalFileBytes(imagePath)
            if (rawBytes == null) {
                val err = "Cannot read source image file: $imagePath"
                if (!isBatch) return ToolResult.error(err)
                failedList.add("$imagePath: $err")
                return@forEachIndexed
            }

            val noBgBytes = mattingService.removeBackground(rawBytes)
            if (noBgBytes == null) {
                val err = "Background removal failed for $imagePath. Ensure Python and rembg are installed."
                if (!isBatch) return ToolResult.error(err)
                failedList.add(err)
                return@forEachIndexed
            }

            val outPath = imagePath.substringBeforeLast(".") + "_nobg.png"
            try {
                storage.saveBytesToFile(outPath, noBgBytes)
            } catch (_: Throwable) {}

            val saveToLib = itemArgs["saveToLibrary"]?.jsonPrimitive?.booleanOrNull ?: defaultSaveToLib
            val savedItem = if (saveToLib) {
                val fileName = itemArgs["fileName"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
                    ?: imagePath.substringAfterLast('/').substringAfterLast('\\').substringBeforeLast('.') + "_nobg"
                val folder = itemArgs["folder"]?.jsonPrimitive?.contentOrNull?.trim() ?: defaultFolder
                StudioAssetManagerService.saveImageToLibrary(
                    projectName = projectName,
                    imageBytes = noBgBytes,
                    fileName = fileName,
                    folderPath = folder,
                    isTransparent = true,
                    autoRemoveBg = false,
                    conflictPolicy = NameConflictPolicy.AUTO_RENAME,
                    storage = storage,
                    syncActiveWorkspace = true,
                    showToast = false
                ).getOrNull()
            } else null

            if (!isBatch) {
                singleBase64 = Base64.encode(noBgBytes)
                singleOutPath = outPath
            }

            resultsJson.add(buildJsonObject {
                put("success", true)
                put("sourcePath", imagePath)
                put("outputPath", outPath)
                if (savedItem != null) {
                    put("assetHash", savedItem.hash)
                    put("relativePath", savedItem.relativePath)
                }
            })
        }

        if (resultsJson.isEmpty()) {
            return ToolResult.error("All background removal tasks failed: ${failedList.joinToString("; ")}")
        }

        onProgress?.invoke(1.0f, "Background removal complete")
        if (!isBatch && singleBase64 != null) {
            return ToolResult.image(
                base64Data = singleBase64!!,
                mimeType = "image/png",
                message = "Background removed successfully. Saved transparent PNG to: $singleOutPath"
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
