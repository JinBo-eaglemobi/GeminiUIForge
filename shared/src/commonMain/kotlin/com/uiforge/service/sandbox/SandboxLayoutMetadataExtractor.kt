package com.uiforge.service.sandbox

import com.uiforge.model.sandbox.SandboxControllerBinding
import com.uiforge.model.sandbox.SandboxControllerBindingRole
import com.uiforge.model.sandbox.SandboxControllerDef
import com.uiforge.model.sandbox.SandboxControllerPageDef
import com.uiforge.model.sandbox.SandboxLayoutNode
import com.uiforge.model.sandbox.SandboxRelationCategory
import com.uiforge.model.sandbox.SandboxRelationItem
import com.uiforge.model.sandbox.SandboxTransitionDef
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

/**
 * 沙盒布局控制器、动效、关联关系与结构化属性提炼器。
 *
 * 将导出 JSON 或 UI Studio 页面中的 `controllers`、`transitions`、`gears`、`relations`、`src`、
 * `relatedController` 及各类型图元业务字段转化为规范化的只读数据模型，供右侧结构化检查器呈现。
 */
object SandboxLayoutMetadataExtractor {

    fun extractControllers(rootObj: JsonObject): List<SandboxControllerDef> {
        val arr = rootObj["controllers"] as? JsonArray ?: return emptyList()
        return arr.mapIndexedNotNull { idx, elem ->
            val obj = elem as? JsonObject ?: return@mapIndexedNotNull null
            val name = obj.str("name") ?: "c$idx"
            val selectedIndex = obj.intVal("selectedIndex") ?: 0
            val rawPages = (obj["pages"] as? JsonArray).orEmpty()
            val pages = rawPages.mapIndexed { pIdx, pElem ->
                val raw = (pElem as? JsonPrimitive)?.contentOrNull ?: pIdx.toString()
                val commaIdx = raw.indexOf(',')
                if (commaIdx > 0) {
                    val parsedIndex = raw.substring(0, commaIdx).trim().toIntOrNull() ?: pIdx
                    val parsedName = raw.substring(commaIdx + 1).trim().ifBlank { parsedIndex.toString() }
                    SandboxControllerPageDef(index = parsedIndex, name = parsedName, rawEntry = raw)
                } else {
                    SandboxControllerPageDef(index = pIdx, name = raw, rawEntry = raw)
                }
            }
            SandboxControllerDef(
                name = name,
                pages = pages,
                selectedIndex = selectedIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
            )
        }
    }

    fun extractTransitions(rootObj: JsonObject): List<SandboxTransitionDef> {
        val arr = rootObj["transitions"] as? JsonArray ?: return emptyList()
        return arr.mapIndexedNotNull { idx, elem ->
            val obj = elem as? JsonObject ?: return@mapIndexedNotNull null
            val name = obj.str("name") ?: "t$idx"
            val autoPlay = obj.boolVal("autoPlay") ?: false
            val items = (obj["items"] as? JsonArray).orEmpty()
            val targets = items.mapNotNull { item ->
                (item as? JsonObject)?.let { it.str("target") ?: it.str("targetId") }
            }.distinct()
            SandboxTransitionDef(
                name = name,
                autoPlay = autoPlay,
                targetNodeIds = targets,
                itemCount = items.size
            )
        }
    }

    fun extractTypedProperties(obj: JsonObject, nodeType: String): Map<String, String> {
        val out = linkedMapOf<String, String>()
        val propsObj = (obj["properties"] as? JsonObject)

        fun putIfPresent(label: String, value: String?) {
            if (!value.isNullOrBlank()) out[label] = value
        }

        // 通用字段与导出节点字段
        putIfPresent("sizeGrid", obj.str("sizeGrid") ?: propsObj?.str("sizeGrid"))
        putIfPresent("src", obj.str("src"))
        putIfPresent("targetPageId", obj.str("targetPageId"))
        putIfPresent("layoutType", obj.str("layoutType") ?: propsObj?.str("layoutType"))
        putIfPresent("scrollType", obj.str("scrollType") ?: propsObj?.str("scrollType"))
        putIfPresent("overflow", obj.str("overflow") ?: propsObj?.str("overflow"))

        when (nodeType.lowercase()) {
            "text", "input" -> {
                val src = propsObj ?: obj
                putIfPresent("text", src.str("text"))
                putIfPresent("fontSize", src.str("fontSize"))
                putIfPresent("color", src.str("color"))
                putIfPresent("align", src.str("align") ?: src.str("horizontalAlign"))
                putIfPresent("valign", src.str("valign") ?: src.str("verticalAlign"))
                putIfPresent("strokeColor", src.str("strokeColor"))
                putIfPresent("promptText", src.str("promptText"))
                src.boolVal("isInput")?.let { if (it) out["isInput"] = "true" }
                src.boolVal("bold")?.let { if (it) out["bold"] = "true" }
                src.boolVal("italic")?.let { if (it) out["italic"] = "true" }
            }

            "button" -> {
                val src = propsObj ?: obj
                putIfPresent("mode", src.str("mode"))
                putIfPresent("downEffect", src.str("downEffect"))
                putIfPresent("downEffectValue", src.str("downEffectValue"))
                putIfPresent("text", src.str("text"))
                putIfPresent("relatedController", src.str("relatedController"))
                putIfPresent("pageId", src.str("pageId"))
            }

            "list" -> {
                val src = propsObj ?: obj
                putIfPresent("listLayout", src.str("listLayout") ?: src.str("layout"))
                putIfPresent("lineGap", src.str("lineGap"))
                putIfPresent("columnGap", src.str("columnGap"))
                putIfPresent("selectionMode", src.str("selectionMode"))
                putIfPresent("defaultItem", src.str("defaultItem"))
                putIfPresent("childrenRenderOrder", src.str("childrenRenderOrder"))
                putIfPresent("margin", src.str("margin"))
            }

            "progressbar", "slider" -> {
                val src = propsObj ?: obj
                putIfPresent("min", src.str("min"))
                putIfPresent("max", src.str("max"))
                putIfPresent("value", src.str("value"))
                putIfPresent("titleType", src.str("titleType"))
                putIfPresent("step", src.str("step"))
            }

            "combobox" -> {
                val src = propsObj ?: obj
                putIfPresent("selectedIndex", src.str("selectedIndex"))
                putIfPresent("visibleItemCount", src.str("visibleItemCount"))
                (src["items"] as? JsonArray)?.let { out["itemsCount"] = it.size.toString() }
            }

            "spine" -> {
                val src = propsObj ?: obj
                putIfPresent("animationName", src.str("animationName"))
                putIfPresent("skinName", src.str("skinName"))
                putIfPresent("timeScale", src.str("timeScale"))
                src.boolVal("loop")?.let { out["loop"] = it.toString() }
            }

            "icon", "image" -> {
                val src = propsObj ?: obj
                putIfPresent("fill", src.str("fill"))
                putIfPresent("clip", src.str("clip"))
            }
        }
        return out
    }

    fun extractNodeControllerBindings(
        obj: JsonObject,
        controllers: List<SandboxControllerDef>
    ): List<SandboxControllerBinding> {
        val bindings = mutableListOf<SandboxControllerBinding>()
        val propsObj = obj["properties"] as? JsonObject

        // 1. 触发式绑定（例如 Button 的 relatedController + pageId）
        val relCtrl = obj.str("relatedController") ?: propsObj?.str("relatedController")
        val targetPage = obj.str("pageId") ?: propsObj?.str("pageId")
        if (!relCtrl.isNullOrBlank()) {
            val controllerDef = controllers.find { it.name == relCtrl }
            val pageValues = linkedMapOf<Int, String>()
            if (controllerDef != null) {
                controllerDef.pages.forEach { p ->
                    val marker = if (p.index.toString() == targetPage || p.name == targetPage) {
                        "-> [${p.index}] ${p.name}"
                    } else {
                        p.name
                    }
                    pageValues[p.index] = marker
                }
            } else if (!targetPage.isNullOrBlank()) {
                val idx = targetPage.toIntOrNull() ?: 0
                pageValues[idx] = "-> [$targetPage]"
            }
            bindings += SandboxControllerBinding(
                role = SandboxControllerBindingRole.TRIGGER_SWITCH,
                controllerName = relCtrl,
                propertyLabel = "controller.switch",
                triggerPageId = targetPage,
                pageValues = pageValues
            )
        }

        // 2. 显式 gears 数组或映射（如 gearDisplay / gearXY / gearSize / gearLook / gearColor / gearText / gearIcon）
        val gearsElem = obj["gears"] ?: propsObj?.get("gears")
        if (gearsElem is JsonArray) {
            gearsElem.forEach { gearItem ->
                val gearObj = gearItem as? JsonObject ?: return@forEach
                val ctrlName = gearObj.str("controller") ?: gearObj.str("controllerName") ?: relCtrl ?: "c0"
                val gearType = gearObj.str("type") ?: gearObj.str("property") ?: "Display"
                val propLabel = mapGearTypeLabel(gearType)
                val controllerDef = controllers.find { it.name == ctrlName }
                val pageValues = linkedMapOf<Int, String>()

                val pagesArr = gearObj["pages"] as? JsonArray
                val valuesObj = gearObj["values"] as? JsonObject
                val valuesArr = gearObj["values"] as? JsonArray
                val defaultVal = gearObj.str("default") ?: gearObj.str("defaultValue")

                if (pagesArr != null && gearType.contains("display", ignoreCase = true)) {
                    val activePages = pagesArr.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.toSet()
                    if (controllerDef != null && controllerDef.pages.isNotEmpty()) {
                        controllerDef.pages.forEach { p ->
                            pageValues[p.index] = if (p.index.toString() in activePages || p.name in activePages) "VISIBLE" else "HIDDEN"
                        }
                    } else {
                        activePages.forEachIndexed { idx, p ->
                            pageValues[p.toIntOrNull() ?: idx] = "VISIBLE"
                        }
                    }
                } else if (valuesObj != null) {
                    valuesObj.entries.forEach { (k, v) ->
                        val pageIdx = controllerDef?.pages?.find { it.index.toString() == k || it.name == k }?.index
                            ?: k.toIntOrNull()
                            ?: return@forEach
                        pageValues[pageIdx] = formatCompactJsonVal(v)
                    }
                } else if (valuesArr != null) {
                    valuesArr.forEachIndexed { i, v ->
                        val pageIdx = controllerDef?.pages?.getOrNull(i)?.index ?: i
                        pageValues[pageIdx] = formatCompactJsonVal(v)
                    }
                } else if (pagesArr != null) {
                    pagesArr.forEachIndexed { i, p ->
                        val k = (p as? JsonPrimitive)?.contentOrNull ?: return@forEachIndexed
                        val pageIdx = controllerDef?.pages?.find { it.index.toString() == k || it.name == k }?.index
                            ?: k.toIntOrNull()
                            ?: i
                        pageValues[pageIdx] = gearObj.str("value") ?: "ACTIVE"
                    }
                }

                if (pageValues.isNotEmpty()) {
                    bindings += SandboxControllerBinding(
                        role = SandboxControllerBindingRole.CONTROLLED_BY,
                        controllerName = ctrlName,
                        propertyLabel = propLabel,
                        defaultValue = defaultVal ?: "",
                        pageValues = pageValues
                    )
                }
            }
        }

        // 3. 兼容直接挂在节点属性上的 gearDisplay / visiblePages 等简写形式
        val gearKeys = listOf(
            "gearDisplay" to "gearDisplay",
            "gearXY" to "gearXY",
            "gearSize" to "gearSize",
            "gearLook" to "gearLook",
            "gearColor" to "gearColor",
            "gearText" to "gearText",
            "gearIcon" to "gearIcon"
        )
        gearKeys.forEach { (key, propLabel) ->
            val gObj = (obj[key] ?: propsObj?.get(key)) as? JsonObject ?: return@forEach
            val ctrlName = gObj.str("controller") ?: gObj.str("controllerName") ?: relCtrl ?: "c0"
            val controllerDef = controllers.find { it.name == ctrlName }
            val pageValues = linkedMapOf<Int, String>()
            val pagesArr = gObj["pages"] as? JsonArray
            val valuesObj = gObj["values"] as? JsonObject
            if (pagesArr != null && key == "gearDisplay") {
                val activeSet = pagesArr.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.toSet()
                if (controllerDef != null && controllerDef.pages.isNotEmpty()) {
                    controllerDef.pages.forEach { p ->
                        pageValues[p.index] = if (p.index.toString() in activeSet || p.name in activeSet) "VISIBLE" else "HIDDEN"
                    }
                } else {
                    activeSet.forEachIndexed { idx, it ->
                        pageValues[it.toIntOrNull() ?: idx] = "VISIBLE"
                    }
                }
            } else if (valuesObj != null) {
                valuesObj.entries.forEach { (k, v) ->
                    val pageIdx = controllerDef?.pages?.find { it.index.toString() == k || it.name == k }?.index
                        ?: k.toIntOrNull()
                        ?: return@forEach
                    pageValues[pageIdx] = formatCompactJsonVal(v)
                }
            }
            if (pageValues.isNotEmpty()) {
                bindings += SandboxControllerBinding(
                    role = SandboxControllerBindingRole.CONTROLLED_BY,
                    controllerName = ctrlName,
                    propertyLabel = propLabel,
                    pageValues = pageValues
                )
            }
        }

        return bindings
    }

    fun extractNodeRelations(
        obj: JsonObject,
        nodeId: String,
        parentId: String?,
        externalSrc: String?,
        targetPageId: String?,
        transitions: List<SandboxTransitionDef>
    ): List<SandboxRelationItem> {
        val out = mutableListOf<SandboxRelationItem>()
        if (!parentId.isNullOrBlank()) {
            out += SandboxRelationItem(
                category = SandboxRelationCategory.PARENT,
                targetId = parentId,
                targetName = parentId,
                summary = "",
                navigableNodeId = parentId
            )
        }
        if (!externalSrc.isNullOrBlank() || !targetPageId.isNullOrBlank()) {
            val targetRef = externalSrc ?: targetPageId.orEmpty()
            out += SandboxRelationItem(
                category = SandboxRelationCategory.CHILD_REF,
                targetId = targetRef,
                targetName = targetRef,
                summary = "",
                externalSrc = externalSrc
            )
        }
        transitions.forEach { trans ->
            if (nodeId in trans.targetNodeIds) {
                out += SandboxRelationItem(
                    category = SandboxRelationCategory.TRANSITION,
                    targetId = trans.name,
                    targetName = trans.name,
                    summary = "${trans.itemCount}"
                )
            }
        }
        val relArr = obj["relations"] as? JsonArray
        relArr?.forEach { relElem ->
            val relObj = relElem as? JsonObject ?: return@forEach
            val target = relObj.str("target") ?: "parent"
            val type = relObj.str("type") ?: relObj.str("relationType") ?: "relation"
            val usePercent = relObj.boolVal("usePercent")
            val suffix = if (usePercent == true) " (%)" else ""
            out += SandboxRelationItem(
                category = SandboxRelationCategory.ANCHOR_RELATION,
                targetId = target,
                targetName = target,
                summary = "$type$suffix",
                navigableNodeId = if (target != "parent") target else parentId
            )
        }
        return out
    }

    /**
     * 当节点绑定了指定控制器且预览条切换控制器激活页时，依据 `gearDisplay` 规则计算沙盒预览可见性。
     */
    fun resolvePreviewVisibleByControllers(
        node: SandboxLayoutNode,
        activeControllerPages: Map<String, Int>
    ): Boolean {
        if (!node.isVisible) return false
        if (activeControllerPages.isEmpty() || node.controllerBindings.isEmpty()) return true
        val displayBindings = node.controllerBindings.filter {
            it.role == SandboxControllerBindingRole.CONTROLLED_BY &&
                (it.propertyLabel == "gearDisplay" || it.propertyLabel.contains("Visible", ignoreCase = true))
        }
        if (displayBindings.isEmpty()) return true
        return displayBindings.all { binding ->
            val activePageIndex = activeControllerPages[binding.controllerName] ?: return@all true
            val matchedValue = binding.pageValues[activePageIndex] ?: return@all true
            matchedValue != "HIDDEN" && !matchedValue.contains("Hidden", ignoreCase = true)
        }
    }

    private fun mapGearTypeLabel(gearType: String): String = when (gearType.lowercase()) {
        "display", "geardisplay" -> "gearDisplay"
        "xy", "gearxy" -> "gearXY"
        "size", "gearsize" -> "gearSize"
        "look", "gearlook" -> "gearLook"
        "color", "gearcolor" -> "gearColor"
        "text", "geartext" -> "gearText"
        "icon", "gearicon" -> "gearIcon"
        "animation", "gearanimation" -> "gearAnimation"
        else -> gearType
    }

    private fun formatCompactJsonVal(elem: JsonElement): String = when (elem) {
        is JsonPrimitive -> elem.contentOrNull ?: elem.toString()
        is JsonObject -> elem.entries.joinToString(", ") { (k, v) -> "$k=${(v as? JsonPrimitive)?.contentOrNull ?: v}" }
        is JsonArray -> elem.joinToString(", ") { (it as? JsonPrimitive)?.contentOrNull ?: it.toString() }
    }

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.intVal(key: String): Int? =
        (this[key] as? JsonPrimitive)?.intOrNull

    private fun JsonObject.boolVal(key: String): Boolean? =
        (this[key] as? JsonPrimitive)?.booleanOrNull
}
