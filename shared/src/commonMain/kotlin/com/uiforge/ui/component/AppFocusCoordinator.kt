package com.uiforge.ui.component

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.KeyEvent

/**
 * 全局焦点与画布平移快捷键协同调度器。
 *
 * 用于解决应用根容器防文本框残留焦点抢夺与工作台画布「按住空格 / H 键抓手模式 + 左键/触控板双击拖动」之间的焦点冲突：
 * 1. 非文本工作区（如画布、视图列表、素材库）持焦或被按下时登记非文本持焦令牌，根容器仅在无活跃非文本持焦者时才主动收回焦点，避免瞬时焦点跳变打断按压与抹除空格状态；
 * 2. 通过全局平台输入法拦截跟踪活跃的文本输入会话计数（`isTextInputActive`），在无文本框输入时允许安全响应抓手快捷键并在根容器兜底转发 `Spacebar` / `H` / `V` / `Escape`；
 * 3. 当任意文本输入框处于活跃输入态时，`isTextInputActive` 为 `true`，相关按键会直接留给输入框编辑文字，绝不误触发画布平移。
 */
class AppFocusCoordinator {
    /** 当前持有焦点的非文本工作区令牌（null 表示根容器自身持焦或由文本框/弹窗等其他组件持焦） */
    var activeNonTextFocusOwner by mutableStateOf<Any?>(null)

    /** 当前活跃画布注册的抓手平移按键回调（处理 Spacebar / H / V / Escape，返回 true 表示已消费） */
    var spacebarHandler: ((KeyEvent) -> Boolean)? = null

    /** 当前活跃工作区注册的 Esc 取消选择兜底回调（仅在非文本输入且子面板与抓手模式均未消费 Escape 时由根容器触发） */
    var escapeFallbackHandler: ((KeyEvent) -> Boolean)? = null

    /** 当前活跃的文本输入会话计数（大于 0 表示任意文本框正处于编辑持焦态） */
    private var activeTextInputCount by mutableStateOf(0)

    /** 当前是否有任意文本输入框正在接收输入（此时空格键必须留给文本框输入空格） */
    val isTextInputActive: Boolean
        get() = activeTextInputCount > 0

    /** 当前是否处于允许响应空格平移的安全上下文（只要无活跃文本输入即允许，避免按钮/标签持焦吞掉空格） */
    val isSafeForSpacebarPan: Boolean
        get() = !isTextInputActive

    /** 登记文本输入会话开始 */
    fun beginTextInputSession() {
        activeTextInputCount += 1
    }

    /** 登记文本输入会话结束 */
    fun endTextInputSession() {
        if (activeTextInputCount > 0) {
            activeTextInputCount -= 1
        }
    }
}

/**
 * 全局焦点与空格平移协同调度器 CompositionLocal
 */
val LocalAppFocusCoordinator = compositionLocalOf<AppFocusCoordinator?> { null }
