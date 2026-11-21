package org.gemini.ui.forge.service.game

import kotlinx.serialization.json.*
import org.gemini.ui.forge.model.export.UIExportConfig
import org.gemini.ui.forge.model.export.UIExportFormat
import org.gemini.ui.forge.model.export.UIExportManifest
import org.gemini.ui.forge.model.ui.BlockProperties
import org.gemini.ui.forge.model.ui.ImageResizeMode
import org.gemini.ui.forge.model.ui.UIBlockType
import org.gemini.ui.forge.model.ui.UIStudioBlock
import org.gemini.ui.forge.model.ui.UIStudioPage
import org.gemini.ui.forge.ui.uistudio.model.UIAssetItem
import org.gemini.ui.forge.ui.uistudio.model.UIAssetLibrary
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32
import java.util.zip.Deflater

/**
 * 纯静态 UI 资源导出服务 (GameUiExportService)。
 *
 * 核心设计准则（职责纯化、绝对解耦）：
 * 1. 程序只专职负责将 UI Studio 视图树导出为纯静态 UI 资源（支持三种格式）；
 * 2. 程序只专职负责将切片图片资源物理同步到 res/gameui/ 静态目录；
 * 3. 程序同步输出 export_manifest.json 元数据清单，包含当前导出格式的标准初始化代码配置 (initCodeSnippet)，
 *    供程序内嵌入的 AI 架构师读取消费；
 * 4. 程序绝对不参与业务代码 (Main.ts) 的篡改，绝对不参与编译打包与运行调度，代码与运行完全交由嵌入式 AI 自主执行！
 */
object GameUiExportService {

    /**
     * 将当前页面或全工程页面图元树与切片资产完整导出至游戏工程目录。
     *
     * @param gameRootDir 游戏工程根目录（本地文件）
     * @param page 当前活跃页面
     * @param allPages 全工程所有平级页面列表（若为空则默认仅导出当前页面）
     * @param assetLibrary 项目切片素材库实体
     * @param exportConfig 导出格式专属配置（三态格式、相对路径等）
     * @param onLog 实时日志回调
     */
    suspend fun exportPageToGameProject(
        gameRootDir: File,
        page: UIStudioPage,
        assetLibrary: UIAssetLibrary?,
        allPages: List<UIStudioPage> = listOf(page),
        exportConfig: UIExportConfig = UIExportConfig(),
        onLog: (String) -> Unit = {}
    ): Result<Unit> = runCatching {
        if (!gameRootDir.exists() || !gameRootDir.isDirectory) {
            error("游戏项目根目录不存在: ${gameRootDir.absolutePath}")
        }

        val pagesToExport = if (allPages.isNotEmpty()) allPages else listOf(page)
        val mainPageId = pagesToExport.find { it.id.equals("Main", ignoreCase = true) }?.id ?: page.id
        onLog("🚀 开始导出 UI Studio 静态界面资源 (格式: ${exportConfig.format.name}, 页面数: ${pagesToExport.size})...")

        // 1. 确保切片输出目录与布局输出目录存在
        val outputAssetDir = File(gameRootDir, "build/${exportConfig.outputAssetDir}").apply { mkdirs() }
        val outputLayoutDir = File(gameRootDir, "build/${exportConfig.outputLayoutDir}").apply { mkdirs() }
        val userHome = System.getProperty("user.home") ?: ""
        val appDataDir = File(userHome, ".geminiuiforge")

        // 建立 Hash 到 UIAssetItem 的索引映射
        val assetHashMap = mutableMapOf<String, UIAssetItem>()
        assetLibrary?.let { collectAssetItems(it, assetHashMap) }

        // 2. 扫描图元并物理同步切片图片资源
        val copiedFiles = mutableSetOf<String>()
        val blockAssetNames = mutableMapOf<String, String>() // block.id -> fileName

        fun scanBlockAssets(block: UIStudioBlock) {
            val hash = block.assetHash
            if (!hash.isNullOrBlank()) {
                val assetItem = assetHashMap[hash]
                if (assetItem != null) {
                    val relativePath = assetItem.relativePath
                    val sourceFile = File(appDataDir, relativePath)
                    val fileName = File(relativePath).name
                    blockAssetNames[block.id] = fileName

                    val targetFile = File(outputAssetDir, fileName)
                    if (sourceFile.exists() && (!targetFile.exists() || targetFile.length() != sourceFile.length())) {
                        sourceFile.copyTo(targetFile, overwrite = true)
                        copiedFiles.add(fileName)
                        onLog("📦 同步切片: $fileName (${assetItem.width}x${assetItem.height})")
                    }
                }
            }
            for (child in block.children) {
                scanBlockAssets(child)
            }
        }

        for (p in pagesToExport) {
            for (block in p.blocks) {
                scanBlockAssets(block)
            }
        }

        if (copiedFiles.isNotEmpty()) {
            onLog("✅ 本次共同步 ${copiedFiles.size} 个切片资源至 build/${exportConfig.outputAssetDir}/")
        } else {
            onLog("ℹ️ 切片资源无需更新或已与磁盘保持一致")
        }

        // 3. 目标目录前置定点物理清理 (格式互斥输出，彻底清除异构历史产物)
        purgeLegacyExportArtifacts(
            outputLayoutDir = outputLayoutDir,
            gameRootDir = gameRootDir,
            currentFormat = exportConfig.format,
            onLog = onLog
        )

        // 4. 构建全工程页面的纯代码 JsonObject 内存字典
        val layoutMap = mutableMapOf<String, JsonObject>()
        val jsonSerializer = Json { prettyPrint = true; encodeDefaults = true }

        for (p in pagesToExport) {
            val pageJson = serializePageToJson(p, blockAssetNames, exportConfig.outputLayoutDir)
            val pathKey = "${exportConfig.outputLayoutDir}/${p.id}.json"
            layoutMap[pathKey] = pageJson
        }

        // 5. 根据用户选定的格式进行分流精准输出 (绝不跨格式产生冗余文件)
        val exportedPagePaths = mutableListOf<String>()
        when (exportConfig.format) {
            UIExportFormat.SEPARATE_JSON -> {
                // 模式 1：仅写出各页面的独立标准 JSON 文件
                for (p in pagesToExport) {
                    val pageJson = layoutMap["${exportConfig.outputLayoutDir}/${p.id}.json"] ?: continue
                    val pageFile = File(outputLayoutDir, "${p.id}.json")
                    pageFile.writeText(jsonSerializer.encodeToString(pageJson), Charsets.UTF_8)
                    val relPath = "${exportConfig.outputLayoutDir}/${p.id}.json"
                    exportedPagePaths.add(relPath)
                    onLog("📄 生成独立页面布局 JSON: build/$relPath")
                }
                onLog("✨ 模式 1 [散装单个界面 JSON] 导出完成，共输出 ${exportedPagePaths.size} 个独立页面资源。")
            }

            UIExportFormat.BUNDLE_JSON -> {
                // 模式 2：纯粹且仅输出单一合包明文 JSON (res/layout/bundle.json，绝不输出冗余单页面)
                val bundleObj = buildJsonObject {
                    put("version", "1.0")
                    put("timestamp", org.gemini.ui.forge.getCurrentTimeMillis())
                    put("layouts", JsonObject(layoutMap))
                }
                val bundleFile = File(outputLayoutDir, "bundle.json")
                bundleFile.writeText(jsonSerializer.encodeToString(bundleObj), Charsets.UTF_8)
                val bundleRelPath = "${exportConfig.outputLayoutDir}/bundle.json"
                exportedPagePaths.add(bundleRelPath)
                onLog("📦 模式 2 [单一合包 JSON] 导出成功: build/$bundleRelPath (内含 ${layoutMap.size} 个页面完整配置)")
            }

            UIExportFormat.BINARY_BUNDLE -> {
                // 模式 3：纯粹且仅输出单一二进制压缩合包 (res/ui_bundle.bin，绝不输出冗余单页面)
                val bundleObj = buildJsonObject {
                    put("version", "1.0")
                    put("timestamp", org.gemini.ui.forge.getCurrentTimeMillis())
                    put("layouts", JsonObject(layoutMap))
                }
                val rawJsonBytes = bundleObj.toString().toByteArray(Charsets.UTF_8)
                val binBytes = packBinaryBundle(rawJsonBytes)
                val resDir = File(gameRootDir, "build/res").apply { mkdirs() }
                val binFile = File(resDir, "ui_bundle.bin")
                binFile.writeBytes(binBytes)
                exportedPagePaths.add("res/ui_bundle.bin")

                val ratio = if (rawJsonBytes.isNotEmpty()) (binBytes.size.toFloat() / rawJsonBytes.size.toFloat() * 100).toInt() else 0
                onLog("⚡ 模式 3 [单一二进制合包] 导出成功: build/res/ui_bundle.bin (原始: ${rawJsonBytes.size / 1024}KB -> 压缩后: ${binBytes.size / 1024}KB, 压缩比: $ratio%)")
            }
        }

        // 6. 自动清理已废弃的历史 TypeScript 布局源码文件 (若存在)
        val oldTsFile = File(gameRootDir, "game/src/ui/layoutConfig.ts")
        if (oldTsFile.exists()) {
            oldTsFile.delete()
            onLog("🧹 已自动清理过时的旧版 TypeScript 布局配置: game/src/ui/layoutConfig.ts")
        }

        // 7. 清理 build/res/layout/ 中误放的旧 export_manifest.json (保持静态资源目录 100% 纯净)
        val legacyManifestInLayout = File(outputLayoutDir, "export_manifest.json")
        if (legacyManifestInLayout.exists()) {
            legacyManifestInLayout.delete()
        }

        // 8. 将导出元数据清单与初始化代码配置记录至工程根目录的 forge-game.json (或工程根目录)
        val initSnippet = generateInitCodeSnippet(exportConfig.format, mainPageId, exportConfig.outputLayoutDir)
        val manifest = UIExportManifest(
            format = exportConfig.format,
            timestamp = org.gemini.ui.forge.getCurrentTimeMillis(),
            mainPageId = mainPageId,
            exportedPages = exportedPagePaths,
            initCodeSnippet = initSnippet
        )
        val forgeGameFile = File(gameRootDir, "forge-game.json")
        if (forgeGameFile.exists()) {
            try {
                val oldConfig = jsonSerializer.decodeFromString<org.gemini.ui.forge.model.gameproject.ForgeGameProjectConfig>(forgeGameFile.readText(Charsets.UTF_8))
                val updatedConfig = oldConfig.copy(exportManifest = manifest, updatedAt = org.gemini.ui.forge.getCurrentTimeMillis())
                forgeGameFile.writeText(jsonSerializer.encodeToString(updatedConfig), Charsets.UTF_8)
                onLog("📋 导出清单与初始化代码已成功记录至工程根配置: forge-game.json")
            } catch (e: Exception) {
                val rootManifestFile = File(gameRootDir, "export_manifest.json")
                rootManifestFile.writeText(jsonSerializer.encodeToString(manifest), Charsets.UTF_8)
                onLog("📋 导出清单已记录至工程根目录: export_manifest.json")
            }
        } else {
            val rootManifestFile = File(gameRootDir, "export_manifest.json")
            rootManifestFile.writeText(jsonSerializer.encodeToString(manifest), Charsets.UTF_8)
            onLog("📋 导出清单已记录至工程根目录: export_manifest.json")
        }

        onLog("🎉 UI 静态资源导出完成！具体的业务逻辑代码与运行由嵌入式 AI 自主执行。")
    }

    private fun collectAssetItems(library: UIAssetLibrary, map: MutableMap<String, UIAssetItem>) {
        for (item in library.items) {
            map[item.hash] = item
        }
    }

    /**
     * 根据当前选定的导出格式，精准生成对应的 TypeScript 初始化调用代码片段
     */
    fun generateInitCodeSnippet(
        format: UIExportFormat,
        mainPageId: String = "Main",
        layoutDir: String = "res/layout"
    ): String = when (format) {
        UIExportFormat.SEPARATE_JSON -> """
// [模式 1: 散装单页面独立 JSON 加载范式]
tsCore.UIFactory.resBasePath = "res/gameui/";
const layout = await Laya.loader.load("$layoutDir/$mainPageId.json", Laya.Loader.JSON);
const mainPanel = tsCore.UIFactory.createPanel(layout, width, height);
if (mainPanel && fgui.GRoot && fgui.GRoot.inst) {
    fgui.GRoot.inst.addChild(mainPanel);
}
        """.trimIndent()

        UIExportFormat.BUNDLE_JSON -> """
// [模式 2: 单一合包明文 JSON 加载范式]
tsCore.UIFactory.resBasePath = "res/gameui/";
const bundle = await Laya.loader.load("$layoutDir/bundle.json", Laya.Loader.JSON);
tsCore.UIFactory.registerBundle(bundle);
const mainPanel = tsCore.UIFactory.createFromConfig("$layoutDir/$mainPageId.json");
if (mainPanel && fgui.GRoot && fgui.GRoot.inst) {
    fgui.GRoot.inst.addChild(mainPanel);
}
        """.trimIndent()

        UIExportFormat.BINARY_BUNDLE -> """
// [模式 3: 单一二进制高压合包加载范式]
tsCore.UIFactory.resBasePath = "res/gameui/";
await tsCore.UIFactory.loadBundle("res/ui_bundle");
const mainPanel = tsCore.UIFactory.createFromConfig("$layoutDir/$mainPageId.json");
if (mainPanel && fgui.GRoot && fgui.GRoot.inst) {
    fgui.GRoot.inst.addChild(mainPanel);
}
        """.trimIndent()
    }

    /**
     * 将单个 UIStudioPage 页面序列化为符合 UIFactory 标准的 JsonObject (IPanelConfig)
     */
    fun serializePageToJson(
        page: UIStudioPage,
        assetNameMap: Map<String, String>,
        layoutDir: String = "res/layout"
    ): JsonObject = buildJsonObject {
        put("type", "panel")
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
                add(serializeBlockToJson(block, assetNameMap, layoutDir))
            }
        }
        put("elements", elementsArray)
    }

    /**
     * 递归将单个 UIStudioBlock 序列化为符合 UIFactory 标准的 JsonObject
     */
    fun serializeBlockToJson(
        block: UIStudioBlock,
        assetNameMap: Map<String, String>,
        layoutDir: String = "res/layout"
    ): JsonObject = buildJsonObject {
        val assetFileName = assetNameMap[block.id]
        val x = block.bounds.left.toInt()
        val y = block.bounds.top.toInt()
        val w = block.bounds.width.toInt()
        val h = block.bounds.height.toInt()
        val alpha = block.opacity

        // ★ 外部组件引用解耦：若该节点为组件引用实例 (targetPageId != null)，输出 src 外部引用属性，零 children！
        if (!block.targetPageId.isNullOrBlank()) {
            put("type", "panel")
            put("name", block.id)
            put("src", "$layoutDir/${block.targetPageId}.json")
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
                            put("type", "icon")
                            put("name", "${block.id}_icon")
                            put("url", assetFileName)
                            put("x", 0)
                            put("y", 0)
                            put("width", w)
                            put("height", h)
                        })
                    }
                    for (child in block.children) {
                        if (child.isVisible) add(serializeBlockToJson(child, assetNameMap, layoutDir))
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
                            if (child.isVisible) add(serializeBlockToJson(child, assetNameMap, layoutDir))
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
                        if (child.isVisible) add(serializeBlockToJson(child, assetNameMap, layoutDir))
                    }
                }
                put("elements", childElements)
            }

            UIBlockType.TEXT -> {
                val props = block.properties as? BlockProperties.TextProperties ?: BlockProperties.TextProperties()
                val textVal = props.text.ifBlank { block.id }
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
                                put("type", "icon")
                                put("name", "${block.id}_bg")
                                put("url", assetFileName)
                                put("x", 0)
                                put("y", 0)
                                put("width", w)
                                put("height", h)
                            })
                        }
                        for (child in block.children) {
                            if (child.isVisible) add(serializeBlockToJson(child, assetNameMap, layoutDir))
                        }
                    }
                    put("elements", containerElements)
                } else if (!assetFileName.isNullOrBlank()) {
                    put("type", "icon")
                    put("name", block.id)
                    put("url", assetFileName)
                    if (imgProps != null && imgProps.resizeMode == ImageResizeMode.NINE_PATCH) {
                        val np = imgProps.ninePatchConfig
                        put("sizeGrid", "${np.left},${np.top},${np.right},${np.bottom}")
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

    /**
     * 将原始合包 JSON 字节流封包为标准的 28 字节头部 + Raw-Deflate 高压二进制文件流 (ui_bundle.bin)。
     * 遵循白皮书 §四.2 工业级封包规范。
     */
    fun packBinaryBundle(rawJsonBytes: ByteArray): ByteArray {
        val rawLen = rawJsonBytes.size
        val crc = CRC32().apply { update(rawJsonBytes) }.value
        val deflater = Deflater(Deflater.BEST_COMPRESSION, true)
        deflater.setInput(rawJsonBytes)
        deflater.finish()

        val compBuffer = ByteArray(rawLen + 1024)
        val compStream = ByteArrayOutputStream()
        while (!deflater.finished()) {
            val count = deflater.deflate(compBuffer)
            compStream.write(compBuffer, 0, count)
        }
        deflater.end()
        val compressedBytes = compStream.toByteArray()
        val compLen = compressedBytes.size

        val header = ByteBuffer.allocate(28).order(ByteOrder.BIG_ENDIAN).apply {
            put('U'.code.toByte())
            put('I'.code.toByte())
            put('F'.code.toByte())
            put('B'.code.toByte())
            putShort(1.toShort())            // HeaderVer
            put(0x01.toByte())               // Flags: Deflate 压缩
            put(0x00.toByte())               // Crypto: 无加密
            putInt(rawLen)                   // RawLength
            putInt(compLen)                  // CompLength
            putInt(crc.toInt())              // CRC32
            putLong(0L)                      // 8 字节保留
        }.array()

        return header + compressedBytes
    }

    /**
     * 前置定点物理清理非当前模式的历史异构导出产物。
     *
     * 清理契约：
     * 1. 当格式为 BUNDLE_JSON 时：自动清除全部独立单页 {pageId}.json 与 ui_bundle.bin，仅留 bundle.json 与 manifest；
     * 2. 当格式为 BINARY_BUNDLE 时：自动清除全部独立单页 {pageId}.json 与 bundle.json，仅留 ui_bundle.bin 与 manifest；
     * 3. 当格式为 SEPARATE_JSON 时：自动清除 bundle.json 与 ui_bundle.bin，保持纯净单文件散装结构。
     */
    private fun purgeLegacyExportArtifacts(
        outputLayoutDir: File,
        gameRootDir: File,
        currentFormat: UIExportFormat,
        onLog: (String) -> Unit
    ) {
        if (!outputLayoutDir.exists()) return

        var purgedCount = 0

        // 1. 清理 build/res/ui_bundle.bin (若非二进制模式)
        if (currentFormat != UIExportFormat.BINARY_BUNDLE) {
            val legacyBin = File(gameRootDir, "build/res/ui_bundle.bin")
            if (legacyBin.exists()) {
                legacyBin.delete()
                purgedCount++
                onLog("🧹 [格式切换自动净化] 已清除历史二进制合包: build/res/ui_bundle.bin")
            }
        }

        // 2. 清理 build/res/layout/bundle.json (若非合包 JSON 模式)
        if (currentFormat != UIExportFormat.BUNDLE_JSON) {
            val legacyBundleJson = File(outputLayoutDir, "bundle.json")
            if (legacyBundleJson.exists()) {
                legacyBundleJson.delete()
                purgedCount++
                onLog("🧹 [格式切换自动净化] 已清除历史合包清单: build/res/layout/bundle.json")
            }
        }

        // 3. 清理全部独立单页面 {pageId}.json (若处于合包模式 BUNDLE_JSON 或 BINARY_BUNDLE)
        if (currentFormat.isBundle) {
            val layoutFiles = outputLayoutDir.listFiles() ?: emptyArray()
            for (f in layoutFiles) {
                // 仅保留合包文件 bundle.json，其余单页面与旧 manifest 全部清理
                if (f.isFile && f.name.endsWith(".json") && f.name != "bundle.json") {
                    f.delete()
                    purgedCount++
                }
            }
            if (purgedCount > 0) {
                onLog("🧹 [格式切换自动净化] 当前为合包模式 [${currentFormat.name}]，已自动清理 $purgedCount 个历史散装单页面 JSON！")
            }
        }
    }
}
