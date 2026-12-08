package com.uiforge.service.tool.shared

import com.uiforge.service.job.ImageJobManager
import com.uiforge.service.job.ImageJobStatus
import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolContent
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult

import kotlinx.serialization.json.*
import com.uiforge.manager.ConfigManager
import com.uiforge.model.ai.AiModelRole
import com.uiforge.service.ai.AiModelRegistry
import com.uiforge.service.mcp.McpUiActionPipeline
import com.uiforge.utils.LocalFileStorage

/**
 * 通用独立文生图工具 (Text-to-Image Tool)
 *
 * 允许大模型（如文本模型 Gemini 3.8 Flash 或生图模型）在识别出用户的生图意图时，
 * 自主通过 Function Calling 调起本工具提交异步文生图作业并获取任务 jobId。
 */
class GenerateImageTool(
    private val storage: LocalFileStorage = LocalFileStorage()
) : ToolDefinition {

    override val name: String = "generate_image"

    override val description: String =
        "Submit a text-to-image generation job. Generates high-quality images from a visual prompt and returns a jobId immediately (or waits for completion if waitSeconds > 0). Use query_image_job to poll async jobs."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = false,
        destructiveHint = false,
        openWorldHint = true
    )

    override val timeoutMs: Long = 310_000L

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {
            put("prompt", buildJsonObject {
                put("type", "string")
                put("description", "Required: Detailed visual description prompt for the image to generate (e.g. 'A cute cat sleeping on a sunny windowsill, warm lighting, high quality').")
            })
            put("projectName", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Target project name. Defaults to the currently active UI Studio project if omitted.")
            })
            putJsonObject("aspectRatio") {
                put("type", "string")
                putJsonArray("enum") {
                    add("1:1")
                    add("2:3")
                    add("3:2")
                    add("3:4")
                    add("4:3")
                    add("4:5")
                    add("5:4")
                    add("9:16")
                    add("16:9")
                    add("21:9")
                    add("1:8")
                    add("8:1")
                    add("1:4")
                    add("4:1")
                }
                put(
                    "description",
                    "Optional: Aspect ratio, default '1:1'. Supported: '1:1' (square icon/avatar), '16:9'/'21:9' (landscape backdrop), '9:16' (portrait fullscreen), '4:3'/'3:2'/'5:4' (landscape panel), '3:4'/'2:3'/'4:5' (portrait card), '8:1'/'4:1' (horizontal banner), '1:8'/'1:4' (vertical sidebar)."
                )
            }
            put("targetWidth", buildJsonObject {
                put("type", "number")
                put("description", "Optional: Exact pixel width (must be provided together with targetHeight; overrides aspectRatio). Query get_runtime_status for selected element bounds when regenerating an element.")
            })
            put("targetHeight", buildJsonObject {
                put("type", "number")
                put("description", "Optional: Exact pixel height (must be provided together with targetWidth; overrides aspectRatio).")
            })
            put("waitSeconds", buildJsonObject {
                put("type", "number")
                put("description", "Optional: Max seconds to wait synchronously for completion (default 0 = async mode returning jobId only). When > 0, blocks until finished and returns lightweight metadata without raw base64."
                )
            })
            put("isPng", buildJsonObject {
                put("type", "boolean")
                put("description", "Optional: Automatically remove background via local AI matting to produce transparent PNG, default false. Recommended true for icons, characters, and isolated sprites.")
            })
            put("modelName", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Image generation model ID. Automatically locked if a system preset model is configured.")
            })
            put("customSubPath", buildJsonObject {
                put("type", "string")
                put("description", "Optional: Subfolder path under the asset library (e.g. 'icons/buttons'). Empty saves to assets/image/ root.")
            })
            put("customFileName", buildJsonObject {
                put("type", "string")
                put("description", "Optional: File name (without extension) to persist directly into the asset library.")
            })
            put("addToView", buildJsonObject {
                put("type", "boolean")
                put("description", "Optional: Add the generated image directly as a block at the center of the active UI Studio canvas, default false.")
            })
        })
        put("required", buildJsonArray {
            add("prompt")
        })
    }

    override suspend fun execute(
        arguments: JsonObject,
        onProgress: ((progress: Float, message: String?) -> Unit)?
    ): ToolResult {
        val prompt = arguments["prompt"]?.jsonPrimitive?.contentOrNull
            ?: return ToolResult.error("Parameter 'prompt' is required.")

        val explicitProject = arguments["projectName"]?.jsonPrimitive?.contentOrNull
        val activeProject = McpUiActionPipeline.getActiveUiStudioViewModel()?.state?.project?.projectId?.takeIf { it.isNotBlank() }
        val projectName = explicitProject?.takeIf { it.isNotBlank() } ?: activeProject ?: "_common"

        val aspectRatio = arguments["aspectRatio"]?.jsonPrimitive?.contentOrNull ?: "1:1"
        val isPng = arguments["isPng"]?.jsonPrimitive?.booleanOrNull ?: false

        // 可选：调用方显式指定的精确像素尺寸（成对提供且宽高比在物理夹具范围内时优先于枚举比例）
        val explicitWidth = arguments["targetWidth"]?.jsonPrimitive?.doubleOrNull?.toFloat()
        val explicitHeight = arguments["targetHeight"]?.jsonPrimitive?.doubleOrNull?.toFloat()

        // 可选：同步等待秒数（默认 0 = 保持异步提交语义，兼容 MCP 现有调用）
        val waitSeconds = arguments["waitSeconds"]?.jsonPrimitive?.doubleOrNull?.toInt() ?: 0

        val configManager = ConfigManager()
        val presetModel = configManager.loadKey("DEFAULT_IMAGE_GEN_MODEL")?.ifBlank { null }
        val requestedModelName = arguments["modelName"]?.jsonPrimitive?.contentOrNull
        val effectiveModelName = presetModel ?: requestedModelName ?: AiModelRegistry.getDefaultModelId(AiModelRole.IMAGE)

        val targetModel = AiModelRegistry.resolveOrFallback(
            name = effectiveModelName,
            fallbackRole = AiModelRole.IMAGE
        )

        val apiKey = configManager.loadKey("GEMINI_API_KEY")
            ?: configManager.loadGlobalGeminiKey()
            ?: return ToolResult.error("No valid Gemini API Key found. Please configure it in Settings first.")

        // 尺寸决策：显式像素成对提供且宽高比在物理夹具 0.05~20 内时优先，否则回退 14 档枚举映射
        val explicitRatioValid = explicitWidth != null && explicitHeight != null &&
            explicitWidth > 0f && explicitHeight > 0f &&
            (explicitWidth / explicitHeight) in 0.05f..20f

        val (targetWidth, targetHeight) = if (explicitRatioValid) {
            explicitWidth!! to explicitHeight!!
        } else {
            when (aspectRatio) {
                "1:1" -> 1024f to 1024f
                "2:3" -> 832f to 1248f
                "3:2" -> 1248f to 832f
                "3:4" -> 768f to 1024f
                "4:3" -> 1024f to 768f
                "4:5" -> 816f to 1020f
                "5:4" -> 1020f to 816f
                "9:16" -> 720f to 1280f
                "16:9" -> 1280f to 720f
                "21:9" -> 1536f to 656f
                "1:8" -> 160f to 1280f
                "8:1" -> 1280f to 160f
                "1:4" -> 320f to 1280f
                "4:1" -> 1280f to 320f
                else -> 1024f to 1024f
            }
        }

        val customSubPath = arguments["customSubPath"]?.jsonPrimitive?.contentOrNull?.trim()?.trim('/', '\\') ?: ""
        val customFileName = arguments["customFileName"]?.jsonPrimitive?.contentOrNull?.trim()
        val addToView = arguments["addToView"]?.jsonPrimitive?.booleanOrNull ?: false

        val jobId = ImageJobManager.submitJob(
            prompt = prompt,
            projectName = projectName,
            aspectRatio = aspectRatio,
            targetWidth = targetWidth,
            targetHeight = targetHeight,
            isPng = isPng,
            targetModel = targetModel,
            effectiveModelName = effectiveModelName,
            apiKey = apiKey,
            customSubPath = customSubPath,
            customFileName = customFileName,
            addToView = addToView,
            storage = storage
        )

        // 可选同步语义：waitSeconds > 0 时阻塞等待任务终态并直接返回轻量元数据 + 图像预览内容（严禁将 base64Data 注入文本 JSON 导致 Token 爆表）
        if (waitSeconds > 0) {
            onProgress?.invoke(0.5f, "Image job submitted, waiting synchronously (up to ${waitSeconds}s)...")
            val finalRecord = try {
                ImageJobManager.awaitJobCompleted(jobId, timeoutSeconds = waitSeconds)
            } catch (e: Exception) {
                return ToolResult.error("Failed while waiting for image generation: ${e.message}")
            }

            val syncJson = buildJsonObject {
                put("status", finalRecord.status.name)
                put("jobId", jobId)
                put("prompt", prompt)
                put("aspectRatio", aspectRatio)
                put("width", finalRecord.width)
                put("height", finalRecord.height)
                if (!finalRecord.imageUri.isNullOrBlank()) put("imageUri", finalRecord.imageUri)
                if (!finalRecord.mimeType.isNullOrBlank()) put("mimeType", finalRecord.mimeType)
                if (!finalRecord.savedRelativePath.isNullOrBlank()) put("savedRelativePath", finalRecord.savedRelativePath)
                if (!finalRecord.errorMessage.isNullOrBlank()) put("errorMessage", finalRecord.errorMessage)
                put("results", buildJsonArray {
                    add(buildJsonObject {
                        put("jobId", jobId)
                        if (!finalRecord.imageUri.isNullOrBlank()) put("imageUri", finalRecord.imageUri)
                        if (!finalRecord.mimeType.isNullOrBlank()) put("mimeType", finalRecord.mimeType)
                        if (!finalRecord.savedRelativePath.isNullOrBlank()) put("savedRelativePath", finalRecord.savedRelativePath)
                    })
                })
                put(
                    "message",
                    if (finalRecord.status == ImageJobStatus.SUCCESS) {
                        "Image generation completed. Use imageUri or savedRelativePath for downstream tools (e.g. import_asset_sheet_pipeline or remove_background)."
                    } else {
                        "Image generation failed: ${finalRecord.errorMessage ?: "Unknown error"}"
                    }
                )
            }

            onProgress?.invoke(1.0f, "Image sync wait finished: ${finalRecord.status.name}")
            return if (finalRecord.status == ImageJobStatus.SUCCESS) {
                val contents = mutableListOf<ToolContent>(ToolContent.Text(syncJson.toString()))
                if (!finalRecord.base64Data.isNullOrBlank()) {
                    contents.add(ToolContent.Image(finalRecord.base64Data, finalRecord.mimeType ?: "image/png"))
                }
                ToolResult(content = contents)
            } else {
                ToolResult.error(syncJson.toString())
            }
        }

        val responseJson = buildJsonObject {
            put("status", "RUNNING")
            put("jobId", jobId)
            put("prompt", prompt)
            put("aspectRatio", aspectRatio)
            put("message", "Image generation job submitted asynchronously. Call query_image_job(jobId = '$jobId') to poll the result before running dependent tasks.")
        }

        onProgress?.invoke(1.0f, "Image job submitted asynchronously, JobId: $jobId")
        return ToolResult.text(responseJson.toString())
    }
}


