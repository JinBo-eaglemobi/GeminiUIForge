# 05 Markdown 与 AI 对话插槽组件速查 (Markdown & AI Chat)

> **页面导航**：🏠 [返回总览目录](../README.md) · 📐 [08 全局设计系统与通用基础组件规范](../08_design_system_and_ui_components.md) · ◀ [04 布局分割线与顶栏](04_layout_scroll_and_topbar.md)

本文档聚焦全项目**Markdown 文档与代码高亮渲染组件、样式文本渲染器，以及通用 AI 对话工作室插槽（含会话内容、浮窗容器、模型/思考深度/技能选择器、@提及模糊联想面板）**。

---

## 1. Markdown 与代码块渲染 (`AppMarkdown` & `AppMarkdownCodeBlock`)

- **包名**：`com.uiforge.ui.component.markdown`
- **源码路径**：`ui/component/markdown/AppMarkdown.kt`、`AppMarkdownCodeBlock.kt`
- **核心能力**：
  - `AppMarkdown`：完整渲染标题（H1~H6）、列表、表格、引用、行内代码与围栏代码块，用于 AI 回复气泡与沙盒 `.md` 预览。
  - `AppMarkdownCodeBlock`：支持语言标签展示、一键复制、语法高亮；设置 `fillAvailableHeight = true` 时可 100% 垂直铺满可用高度（用于沙盒 JSON/代码结构双栏视图）。

```kotlin
@Composable
fun AppMarkdown(
    content: String,
    modifier: Modifier = Modifier
)

@Composable
fun AppMarkdownCodeBlock(
    code: String,
    language: String?,
    modifier: Modifier = Modifier,
    fillAvailableHeight: Boolean = false
)
```

---

## 2. 画布样式文本渲染 (`RenderStyledText`)

- **包名**：`com.uiforge.ui.component`
- **源码路径**：`shared/src/commonMain/kotlin/com/uiforge/ui/component/RenderStyledText.kt`

```kotlin
@Composable
fun RenderStyledText(
    textProperties: TextStyled,
    baseScale: Float,
    alpha: Float = 1f,
    modifier: Modifier = Modifier
)
```

---

## 3. 通用 AI 对话工作室 (`CommonChatStudioContent` / `CommonChatStudioDialog` / `CommonChatStudioConfig`)

- **包名**：`com.uiforge.ui.component.chat`
- **源码路径**：`ui/component/chat/CommonChatStudioContent.kt`、`CommonChatStudioDialog.kt`、`CommonChatConfig.kt`
- **核心能力**：项目级通用对话内核，通过 `CommonChatStudioConfig` 与丰富的 Slot Lambda（`topBarActions` / `chatNoticeContent` / `messageActions` / `inputLeadingActions` / `inputTrailingActions`）同时支持独立弹窗对话与 UI Studio 嵌入式侧栏对话。

```kotlin
@Immutable
data class CommonChatAttachment(
    val name: String,
    val localUri: String? = null,
    val bytes: ByteArray? = null,
    val mimeType: String = "image/png",
    val preferCloudUpload: Boolean = true
)

@Immutable
data class CommonChatStudioConfig(
    val title: String = "AI 智能视觉助手",
    val emptyTipText: String = "开始与 AI 助手对话，探索无限创意...",
    val inputPlaceholder: String = "输入提示词或指令... (Enter 发送，Shift+Enter 换行)",
    val defaultModel: AiModelInfo = AiModelRegistry.getDefaultModel(AiModelRole.CHAT),
    val availableModels: List<AiModelInfo> = AiModelRegistry.getModels(),
    val defaultApiFlavor: ApiFlavor = ApiFlavor.INTERACTIONS,
    val availableApiFlavors: List<ApiFlavor> = ApiFlavor.entries,
    val showModelSelector: Boolean = true,
    val showApiFlavorSelector: Boolean = true,
    val showAttachmentPicker: Boolean = true,
    val showCanvasSnapshotAction: Boolean = false,
    val showSessionSearch: Boolean = true,
    val enableNarrowModeAutoFold: Boolean = true,
    val narrowBreakpointDp: Float = 640f,
    val dialogWidth: Dp? = null,
    val dialogHeight: Dp? = null,
    val defaultImageGenModel: String? = null,
    val isAutoSwitchImageGenModelEnabled: Boolean? = null,
    val isEmbeddedMode: Boolean = false,
    val showInlineSessionSelector: Boolean = true
)
```

### 对话内容主容器 (`CommonChatStudioContent`)
```kotlin
@Composable
fun CommonChatStudioContent(
    sessions: List<VisualChatSession>,
    currentSessionId: String?,
    onSessionSelected: (String) -> Unit,
    onNewSession: () -> Unit,
    onDeleteSession: (String) -> Unit,
    messages: List<VisualChatMessage>,
    isGenerating: Boolean,
    streamingText: String = "",
    selectedModel: AiModelInfo,
    onModelSelected: (AiModelInfo) -> Unit,
    selectedApiFlavor: ApiFlavor,
    onApiFlavorSelected: (ApiFlavor) -> Unit,
    currentThinkingLevel: ThinkingLevel = ThinkingLevel.DEFAULT,
    onThinkingLevelSelected: (ThinkingLevel) -> Unit = {},
    onSendMessage: (text: String, attachments: List<CommonChatAttachment>) -> Unit,
    modifier: Modifier = Modifier,
    config: CommonChatStudioConfig = CommonChatStudioConfig(),
    // ... 支持 viewName, mentionState, mentionCandidates, activeSkills, enabledSkillIds,
    // onCaptureCanvasSnapshotRequested, topBarActions, messageActions, inputLeadingActions 等插槽
)
```

---

## 4. 模型、思考深度、技能与 @提及面板

- **模型选择菜单 (`CommonModelSelectionMenu`)**（`com.uiforge.ui.component.chat`）
  ```kotlin
  @Composable
  fun CommonModelSelectionMenu(
      expanded: Boolean,
      selectedModel: AiModelInfo,
      onModelSelected: (AiModelInfo) -> Unit,
      onDismissRequest: () -> Unit,
      anchorWidth: Dp? = null,
      offset: DpOffset = DpOffset(0.dp, (-8).dp),
      modifier: Modifier = Modifier
  )
  ```
- **思考深度选择器 (`CommonThinkingLevelSelector`)**（`com.uiforge.ui.component.chat`）
  ```kotlin
  @Composable
  fun CommonThinkingLevelSelector(
      selectedModel: AiModelInfo,
      currentLevel: ThinkingLevel,
      onLevelSelected: (ThinkingLevel) -> Unit,
      modifier: Modifier = Modifier,
      useShortLabel: Boolean = true,
      isIconOnly: Boolean = false,
      offset: DpOffset = DpOffset(0.dp, (-8).dp)
  )
  ```
- **技能选择菜单 (`CommonSkillSelectionMenu`)**（`com.uiforge.ui.component.chat.skill`）
  ```kotlin
  @Composable
  fun CommonSkillSelectionMenu(
      expanded: Boolean,
      skills: List<UiStudioSkill>,
      enabledSkillIds: Set<String>,
      onToggleSkill: (skillId: String, isEnabled: Boolean) -> Unit,
      onDismissRequest: () -> Unit,
      onRefresh: (() -> Unit)? = null,
      onOpenDirectory: (() -> Unit)? = null,
      anchorWidth: Dp? = null,
      offset: DpOffset = DpOffset(0.dp, (-8).dp),
      modifier: Modifier = Modifier
  )
  ```
- **@提及联想面板 (`MentionDropdownPanel`)**（`com.uiforge.ui.component.chat.mention`）
  ```kotlin
  @Composable
  fun MentionDropdownPanel(
      state: MentionState,
      candidates: List<MentionItem>,
      onItemSelected: (MentionItem) -> Unit,
      modifier: Modifier = Modifier,
      maxHeight: Dp = 480.dp,
      onDeleteItem: ((MentionItem) -> Unit)? = null,
      hoverPreviewConfig: MentionHoverPreviewConfig? = null
  )
  ```

---

> 📖 **组件分册导航**：[01 按钮与菜单](01_buttons_and_menus.md) · [02 输入与检查器](02_inputs_and_inspectors.md) · [03 弹窗与反馈](03_dialogs_and_feedback.md) · [04 布局分割线与顶栏](04_layout_scroll_and_topbar.md) · **05 Markdown 与 AI 对话**
