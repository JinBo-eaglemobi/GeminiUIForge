package com.uiforge.model.sandbox

/**
 * 沙盒图元的控制器绑定及各状态页操控属性变化明细。
 */
data class SandboxControllerBinding(
    val controllerName: String,
    val role: SandboxControllerBindingRole,
    val propertyLabel: String,
    val defaultValue: String = "",
    val pageValues: Map<Int, String> = emptyMap(),
    val triggerPageId: String? = null
)
