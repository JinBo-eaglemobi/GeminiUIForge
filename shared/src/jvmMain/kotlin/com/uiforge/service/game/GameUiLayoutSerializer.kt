package com.uiforge.service.game

import kotlinx.serialization.json.*
import com.uiforge.model.ui.BlockProperties
import com.uiforge.model.ui.ImageResizeMode
import com.uiforge.model.ui.UIBlockType
import com.uiforge.model.ui.UIStudioBlock
import com.uiforge.model.ui.UIStudioPage

/**
 * UI Studio 静态布局 JSON 序列化协作者：
 * 专职将 [UIStudioPage] 与递归 [UIStudioBlock] 图元树转换为符合 `tsCore.UIFactory` 标准的配置 JSON。
 */
internal object GameUiLayoutSerializer {

    /**
     * 将单个 [UIStudioPage] 页面序列化为符合 UIFactory 标准的 JsonObject (IPanelConfig)
     */
    fun serializePageToJson(
        page: UIStudioPage,
        assetNameMap: Map<String, String>,
        layoutDir: String = "res/layout",
        bundledPageIds: Set<String> = emptySet()
    ): JsonObject = buildJsonObject {
        put("type", page.extensionType.exportType)
        put("name", page.id.ifBlank { "MainView" })
        put("x", 0)
        put("y", 0)
        put("width", page.width.toInt())
        put("height", page.height.toInt())

        if (page.controllers.isNotEmpty()) {
            put("controllers", JsonArray(page.controllers))
        }

        if (page.transitions.isNotEmpty()) {
            put("transitions", JsonArray(page.transitions))
        }

        val elementsArray = buildJsonArray {
            for (block in page.blocks) {
                if (!block.isVisible) continue
                add(serializeBlockToJson(block, assetNameMap, layoutDir, bundledPageIds))
            }
        }
        put("elements", elementsArray)
    }

    /**
     * 递归将单个 [UIStudioBlock] 序列化为符合 UIFactory 标准的 JsonObject
     */
    fun serializeBlockToJson(
        block: UIStudioBlock,
        assetNameMap: Map<String, String>,
        layoutDir: String = "res/layout",
        bundledPageIds: Set<String> = emptySet()
    ): JsonObject = buildJsonObject {
        val assetFileName = assetNameMap[block.id]
        val x = block.bounds.left.toInt()
        val y = block.bounds.top.toInt()
        val w = block.bounds.width.toInt()
        val h = block.bounds.height.toInt()
        val alpha = block.opacity

        // 外部组件引用解耦：合包内页面在 UIFactory 中以纯 pageId 注册，独立页面以路径键注册
        if (!block.targetPageId.isNullOrBlank()) {
            val targetId = block.targetPageId
            val srcKey = if (targetId in bundledPageIds) targetId else "$layoutDir/$targetId.json"
            put("type", "panel")
            put("name", block.id)
            put("src", srcKey)
            put("x", x)
            put("y", y)
            put("width", w)
            put("height", h)
            if (alpha < 1.0f) put("alpha", alpha)
            return@buildJsonObject
        }

        when (block.type) {
            UIBlockType.BUTTON -> {
                val props = block.properties as? BlockProperties.ButtonProperties ?: BlockProperties.ButtonProperties()
                put("type", "button")
                put("name", block.id)
                put("x", x)
                put("y", y)
                put("width", w)
                put("height", h)
                if (alpha < 1.0f) put("alpha", alpha)
                put("downEffect", props.downEffect)
                put("downEffectValue", props.downEffectValue)
                if (props.mode != "Common") put("mode", props.mode)
                if (props.relatedController.isNotBlank()) put("relatedController", props.relatedController)
                if (props.pageId.isNotBlank()) put("pageId", props.pageId)
                if (props.text.isNotBlank()) put("text", props.text)

                val btnElements = buildJsonArray {
                    if (!assetFileName.isNullOrBlank()) {
                        add(buildJsonObject {
                            put("type", "image")
                            put("name", "${block.id}_icon")
                            put("url", assetFileName)
                            put("x", 0)
                            put("y", 0)
                            put("width", w)
                            put("height", h)
                        })
                    }
                    for (child in block.children) {
                        if (child.isVisible) add(serializeBlockToJson(child, assetNameMap, layoutDir, bundledPageIds))
                    }
                }
                put("elements", btnElements)
            }

            UIBlockType.LIST -> {
                val props = block.properties as? BlockProperties.ListProperties ?: BlockProperties.ListProperties()
                put("type", "list")
                put("name", block.id)
                put("x", x)
                put("y", y)
                put("width", w)
                put("height", h)
                if (alpha < 1.0f) put("alpha", alpha)
                put("listLayout", props.listLayout)
                put("lineGap", props.safeLineGap)
                put("columnGap", props.safeColumnGap)
                if (props.safeItemWidth > 0) put("itemWidth", props.safeItemWidth)
                if (props.safeItemHeight > 0) put("itemHeight", props.safeItemHeight)
                put("align", props.align)
                put("verticalAlign", props.verticalAlign)
                if (props.scrollType >= 0) {
                    put("scrollType", props.scrollType)
                    put("overflow", props.overflow)
                }
                if (props.safeLineCount > 0) put("lineCount", props.safeLineCount)
                if (props.safeColumnCount > 0) put("columnCount", props.safeColumnCount)
                if (props.autoResizeItem) put("autoResizeItem", true)
                if (props.selectionMode != "None") put("selectionMode", props.selectionMode)
                if (props.defaultItem.isNotBlank()) {
                    put("defaultItem", props.defaultItem)
                }
                if (block.children.isNotEmpty()) {
                    val listElements = buildJsonArray {
                        for (child in block.children) {
                            if (child.isVisible) add(serializeBlockToJson(child, assetNameMap, layoutDir, bundledPageIds))
                        }
                    }
                    put("elements", listElements)
                }
            }

            UIBlockType.PROGRESS_BAR -> {
                val props = block.properties as? BlockProperties.ProgressBarProperties ?: BlockProperties.ProgressBarProperties()
                put("type", "progressBar")
                put("name", block.id)
                put("x", x)
                put("y", y)
                put("width", w)
                put("height", h)
                if (alpha < 1.0f) put("alpha", alpha)
                put("max", props.max)
                put("value", props.value)
                put("titleType", props.titleType)
            }

            UIBlockType.SLIDER -> {
                val props = block.properties as? BlockProperties.SliderProperties ?: BlockProperties.SliderProperties()
                put("type", "slider")
                put("name", block.id)
                put("x", x)
                put("y", y)
                put("width", w)
                put("height", h)
                if (alpha < 1.0f) put("alpha", alpha)
                put("min", props.min)
                put("max", props.max)
                put("value", props.value)
                put("step", props.step)
                put("wholeNumbers", props.wholeNumbers)
            }

            UIBlockType.COMBO_BOX, UIBlockType.POPUP_MENU -> {
                val props = block.properties as? BlockProperties.ComboBoxProperties ?: BlockProperties.ComboBoxProperties()
                put("type", "comboBox")
                put("name", block.id)
                put("x", x)
                put("y", y)
                put("width", w)
                put("height", h)
                if (alpha < 1.0f) put("alpha", alpha)
                put("items", JsonArray(props.items.map { JsonPrimitive(it) }))
                put("selectedIndex", props.selectedIndex)
                put("visibleItemCount", props.visibleItemCount)
            }

            UIBlockType.LOADER -> {
                val props = block.properties as? BlockProperties.LoaderProperties ?: BlockProperties.LoaderProperties()
                val url = props.url.ifBlank { assetFileName ?: "" }
                put("type", "icon")
                put("name", block.id)
                put("url", url)
                put("x", x)
                put("y", y)
                put("width", w)
                put("height", h)
                if (alpha < 1.0f) put("alpha", alpha)
                put("fill", props.fill)
                if (props.clip) put("clip", true)
                put("align", props.align)
                put("valign", props.verticalAlign)
            }

            UIBlockType.SPINE -> {
                val props = block.properties as? BlockProperties.SpineProperties ?: BlockProperties.SpineProperties()
                put("type", "spine")
                put("name", block.id)
                put("x", x)
                put("y", y)
                put("width", w)
                put("height", h)
                if (alpha < 1.0f) put("alpha", alpha)
                put("animationName", props.animationName)
                put("skinName", props.skinName)
                put("loop", props.loop)
                put("timeScale", props.timeScale)
            }

            UIBlockType.SCROLL_BAR -> {
                val props = block.properties as? BlockProperties.ScrollBarProperties ?: BlockProperties.ScrollBarProperties()
                put("type", "scrollBar")
                put("name", block.id)
                put("x", x)
                put("y", y)
                put("width", w)
                put("height", h)
                if (alpha < 1.0f) put("alpha", alpha)
                put("fixedGripSize", props.fixedGripSize)
                put("arrowButton", props.arrowButton)
            }

            UIBlockType.COMPONENT -> {
                val props = block.properties as? BlockProperties.ViewProperties ?: BlockProperties.ViewProperties()
                put("type", "panel")
                put("name", block.id)
                put("x", x)
                put("y", y)
                put("width", w)
                put("height", h)
                if (alpha < 1.0f) put("alpha", alpha)
                if (props.layoutType != "none") {
                    put("layoutType", props.layoutType)
                    put("gap", props.gap)
                    if (props.flexWrap) put("flexWrap", true)
                    if (props.alignItems != "flex-start") put("alignItems", props.alignItems)
                    if (props.justifyContent != "flex-start") put("justifyContent", props.justifyContent)
                }
                if (props.scrollType >= 0) {
                    put("scrollType", props.scrollType)
                    put("overflow", props.overflow)
                }
                if (props.backgroundColor.isNotBlank()) {
                    put("background", buildJsonObject {
                        put("type", "graph")
                        put("fillColor", props.backgroundColor)
                    })
                }
                val childElements = buildJsonArray {
                    for (child in block.children) {
                        if (child.isVisible) add(serializeBlockToJson(child, assetNameMap, layoutDir, bundledPageIds))
                    }
                }
                put("elements", childElements)
            }

            UIBlockType.TEXT -> {
                val props = block.properties as? BlockProperties.TextProperties ?: BlockProperties.TextProperties()
                val textVal = props.text
                val hAlign = props.horizontalAlign.lowercase()
                val vAlign = if (props.verticalAlign.equals("CENTER", true)) "middle" else props.verticalAlign.lowercase()
                put("type", "text")
                put("name", block.id)
                put("text", textVal)
                put("fontSize", props.textSize)
                put("color", props.textColor)
                put("align", hAlign)
                put("valign", vAlign)
                if (props.isUbb) put("isUbb", true)
                if (props.isBold) put("bold", true)
                if (props.isItalic) put("italic", true)
                if (props.underline) put("underline", true)
                if (props.singleLine) put("singleLine", true)
                if (props.strokeWidth > 0 && props.strokeColor.isNotBlank()) {
                    put("stroke", props.strokeWidth)
                    put("strokeColor", props.strokeColor)
                }
                if (props.leading != 4) put("leading", props.leading)
                if (props.letterSpacing != 0) put("letterSpacing", props.letterSpacing)
                if (props.autoSize != "both") put("autoSize", props.autoSize)
                put("x", x)
                put("y", y)
                put("width", w)
                put("height", h)
                if (alpha < 1.0f) put("alpha", alpha)
            }

            UIBlockType.INPUT -> {
                val props = block.properties as? BlockProperties.InputProperties ?: BlockProperties.InputProperties()
                put("type", "text")
                put("isInput", true)
                put("name", block.id)
                if (props.hintText.isNotBlank()) put("promptText", props.hintText)
                put("fontSize", props.textSize)
                put("color", props.textColor)
                if (props.maxLength > 0) put("maxLength", props.maxLength)
                if (props.isPassword) put("isPassword", true)
                put("singleLine", props.singleLine)
                put("x", x)
                put("y", y)
                put("width", w)
                put("height", h)
                if (alpha < 1.0f) put("alpha", alpha)
            }

            else -> {
                val imgProps = block.properties as? BlockProperties.ImageProperties
                if (block.children.isNotEmpty()) {
                    put("type", "panel")
                    put("name", block.id)
                    put("x", x)
                    put("y", y)
                    put("width", w)
                    put("height", h)
                    if (alpha < 1.0f) put("alpha", alpha)
                    val containerElements = buildJsonArray {
                        if (!assetFileName.isNullOrBlank()) {
                            add(buildJsonObject {
                                put("type", "image")
                                put("name", "${block.id}_bg")
                                put("url", assetFileName)
                                put("x", 0)
                                put("y", 0)
                                put("width", w)
                                put("height", h)
                            })
                        }
                        for (child in block.children) {
                            if (child.isVisible) add(serializeBlockToJson(child, assetNameMap, layoutDir, bundledPageIds))
                        }
                    }
                    put("elements", containerElements)
                } else if (!assetFileName.isNullOrBlank()) {
                    put("type", "image")
                    put("name", block.id)
                    put("url", assetFileName)
                    if (imgProps != null && imgProps.resizeMode == ImageResizeMode.NINE_PATCH) {
                        val np = imgProps.ninePatchConfig
                        put("scale9Grid", "${np.left},${np.top},${np.right},${np.bottom}")
                    }
                    put("x", x)
                    put("y", y)
                    put("width", w)
                    put("height", h)
                    if (alpha < 1.0f) put("alpha", alpha)
                } else {
                    put("type", "panel")
                    put("name", block.id)
                    put("x", x)
                    put("y", y)
                    put("width", w)
                    put("height", h)
                    if (alpha < 1.0f) put("alpha", alpha)
                }
            }
        }
    }
}
