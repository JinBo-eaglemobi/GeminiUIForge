package com.uiforge.service.tool.ai.exclusive

import kotlinx.serialization.json.*
import com.uiforge.service.tool.ToolAnnotations
import com.uiforge.service.tool.ToolDefinition
import com.uiforge.service.tool.ToolResult
import kotlin.math.round

/**
 * 高精度 UI 人机工程学几何计算器
 */
class CalculateGeometryTool : ToolDefinition {

    override val name: String = "calculate_geometry"

    override val description: String =
        "Perform deterministic UI geometry calculations: 8pt spatial grid snapping, nested concentric corner radius (R_outer = R_inner + Padding), and aspect-ratio fitting."

    override val annotations: ToolAnnotations = ToolAnnotations(
        readOnlyHint = true,
        idempotentHint = true
    )

    override val inputSchema: JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", buildJsonObject {
            put("operation", buildJsonObject {
                put("type", "string")
                put("enum", buildJsonArray {
                    add("8pt_snap")
                    add("concentric_radius")
                    add("aspect_ratio_fit")
                })
                put("description", "Calculation type: '8pt_snap', 'concentric_radius', or 'aspect_ratio_fit'.")
            })
            put("parameters", buildJsonObject {
                put("type", "object")
                put(
                    "description",
                    "Operation parameters object: '8pt_snap' -> { value }; 'concentric_radius' -> { inner_radius, padding }; 'aspect_ratio_fit' -> { target_width, target_height, max_width, max_height }."
                )
            })
        })
        put("required", buildJsonArray { add("operation"); add("parameters") })
    }

    override suspend fun execute(
        arguments: JsonObject,
        onProgress: ((progress: Float, message: String?) -> Unit)?
    ): ToolResult {
        val op = arguments["operation"]?.jsonPrimitive?.contentOrNull
            ?: return ToolResult.error("缺少必填参数 operation")
        val params = arguments["parameters"]?.jsonObject ?: buildJsonObject {}

        return when (op) {
            "concentric_radius" -> {
                val innerR = params["inner_radius"]?.jsonPrimitive?.floatOrNull ?: 8f
                val padding = params["padding"]?.jsonPrimitive?.floatOrNull ?: 8f
                val outerR = innerR + padding
                val res = buildJsonObject {
                    put("outer_radius", outerR)
                    put("inner_radius", innerR)
                    put("padding", padding)
                    put("formula", "$outerR = $innerR + $padding")
                }
                ToolResult.success(res.toString())
            }
            "8pt_snap" -> {
                val value = params["value"]?.jsonPrimitive?.floatOrNull ?: 0f
                val snapped = round(value / 8f) * 8f
                val res = buildJsonObject {
                    put("original", value)
                    put("snapped_8pt", snapped)
                }
                ToolResult.success(res.toString())
            }
            "aspect_ratio_fit" -> {
                val targetW = params["target_width"]?.jsonPrimitive?.floatOrNull ?: 100f
                val targetH = params["target_height"]?.jsonPrimitive?.floatOrNull ?: 100f
                val maxW = params["max_width"]?.jsonPrimitive?.floatOrNull ?: 800f
                val maxH = params["max_height"]?.jsonPrimitive?.floatOrNull ?: 600f
                val scale = minOf(maxW / targetW, maxH / targetH)
                val fitW = targetW * scale
                val fitH = targetH * scale
                val res = buildJsonObject {
                    put("fit_width", fitW)
                    put("fit_height", fitH)
                    put("scale_factor", scale)
                }
                ToolResult.success(res.toString())
            }
            else -> ToolResult.error("未支持的几何运算: $op")
        }
    }
}
