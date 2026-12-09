---
description: Compose UI 设计系统、颜色/字号/间距 Tokens、公共组件复用、单实体单文件及多语言 I18n 规范
globs: ["shared/**/*.kt", "shared/**/values*/strings.xml", "desktopApp/**/*.kt", "androidApp/**/*.kt", "webApp/**/*.kt"]
---

# UI 设计系统与代码工程标准

> **按需加载触发说明**：当新建或编辑 Kotlin 代码、Compose UI 组件、弹窗、菜单、按钮、输入框、滚动条、主题颜色/字号/间距 Token 或多语言 `strings.xml` 文案时，必须读取并遵循本规范。

## 4.1 代码组织与实现约定
- **单一实体 / 单一 Composable 单一物理文件**：
  - 每个 `class`、`data class`、`abstract class`、`interface`、`enum class`、`object` 独立保存在与其同名的 `.kt` 文件中（`companion object` 随宿主类；`sealed` 族内仅保留 1~2 行无行为纯数据分支）；
  - 每个 UI 文件仅声明 1 个具名 `@Composable fun`（Slot Lambda 参数除外），子卡片、行项与弹窗覆层拆分为独立文件并归入对应模块的 `component/` 子目录；UI 文件规模保持在 `500~1000` 行；
  - ViewModel、Manager、Service 单文件上限 `1000~1500` 行，超出后按业务子域拆分为独立 Delegate 类（参考 `ui/uistudio/delegate/CanvasEditorDelegate.kt`、`AssetLibraryDelegate.kt`）。
- **精准定位实现体**：编辑 Compose 组件前通过 `grep` 检索，确保修改落实到承载具体逻辑的组件定义体，而非外层调用点。
- **命名、导入与注释**：遵循 Kotlin 官方命名规范（UI 组件 PascalCase，变量 camelCase）；优先使用 `import` 简短类名；所有生成代码附带中文说明与中文注释。
- **多语言 I18n**：UI 文案统一注册于 `shared/src/commonMain/composeResources/values/strings.xml`（默认/英文）与 `values-zh/strings.xml`（中文）并通过 `stringResource(...)` 读取；带参数文本使用 `%1$d` / `%1$s` 标准占位符通过 `stringResource(Res.string.XXX, arg1)` 传参，不手动 `.replace()` 拼接。

## 4.2 Unity 3D / Figma 桌面工业流线设计系统（单一权威源）
全项目界面统一采用专业桌面生产力工具的紧凑工业质感（控件高度 `28~32.dp`，微圆角 `6.dp`/`8.dp`，`AppShapes.extraLarge` 收敛为 `8.dp`）：
- **色彩单一事实源 (`MaterialTheme.colorScheme.*`)**：
  所有颜色统一从 `MaterialTheme.colorScheme.*` 获取；扩展语义（如 `selectedBorder`、`selectedBackground`、`cardBackground`、`destructiveBorder`、`pathBannerBackground`、`success`、`warning`）统一定义在 `ColorSchemeExt.kt`。面板采用深炭黑/深炭灰基底（`0xFF16181D` / `0xFF20232A` / `0xFF22252C`）与细腻中性冷灰高光描边；破坏性按钮常态边框与普通线框按钮保持一致，仅文字使用内敛暗红（`0xFFEF5350`）。
- **字阶单一事实源 (`MaterialTheme.typography.*`)**：
  所有文本字号统一从 `MaterialTheme.typography.*` 获取（对齐 `CompactTypography` 与 `COMPACT_DENSITY_SCALE`）：正文/输入框/数值用 `bodyMedium`（`13.sp`）、副文本/说明/只读路径用 `bodySmall`（`11.sp`）、标准按钮用 `labelLarge`（`12.sp`）、检查器标签用 `labelMedium`（`11.sp`）、微胶囊/状态字用 `labelSmall`（`10.sp`）、分段标题用 `titleSmall`（`12.sp` 加粗）、弹窗与顶栏主标题用 `titleMedium`（`14.sp`）/`titleLarge`（`16.sp`）。
- **间距、栅格与弹窗尺寸 (`LocalAppSpacing.current`)**：
  - 间距与尺寸统一从 `LocalAppSpacing.current` / `AppSpacing.kt` 读取；表单行统一使用 `InspectorPropRow`（左侧 `68.dp` 单行标签，右侧 `50%/50%` 垂直共线栅格）。
  - 自定义 `Dialog` 显式声明 `properties = DialogProperties(usePlatformDefaultWidth = false)`，宽度严格对应标准五阶 Tokens：`dialogAlertWidth`（`440.dp`）、`dialogConfigWidth`（`520.dp`）、`dialogMediumWidth`（`720.dp`）、`dialogLargeWidth`（`960.dp`）、`dialogHugeWidth`（`1280.dp`）。

## 4.3 公共组件强制复用红线与按需检索路由

- **UI Studio 弹窗单宿主铁律**：UI Studio 内所有业务弹窗与浮动配置器 100% 集中挂载于 `UIStudioDialogHost.kt`（状态收口至 `UIStudioState`），严禁在属性面板或树节点卡片中局部挂载 `if (showDialog) ...`（详见 `docs/08_design_system_and_ui_components.md`）。
- **禁止裸调原生控件**：严禁裸用原生 `Button`/`OutlinedButton`（统一用 `AppButton`）、`IconButton`（统一用 `AppIconButton`）、`DropdownMenu` 或 `Popup + Surface`（纯下拉用 `AppDropdownSelect<T>`，自定义触发器用 `AppDropdownMenu`，浮层内核用 `AppMenu`）、手写气泡（统一用 `Toast.show`）或裸滚动容器（统一接入 `VerticalScrollbarAdapter` / `HorizontalScrollbarAdapter`）。
- **交互与操作安全红线**：PC 端可交互按钮必挂 `Modifier.tip(...)`（文案取自 `stringResource`）；剪贴板写入使用 `rememberClipboardAction()` / `Modifier.copyOnClick(...)`；破坏性/覆写操作通过 `AppConfirmDialog` + `executeConfirmedAction` 即时清理并持久化；含 2 个及以上可折叠卡片的界面顶部需提供 `UnfoldLess` / `UnfoldMore` 一键折叠按钮。

> 需要核查精确 `@Composable` 函数签名、枚举变体、尺寸默认值与典型用法时，**按业务场景按需读取 `docs/components/` 对应分册**（单一权威 API 事实源）：

| 业务需求场景 | 核心复用组件 (`com.uiforge.ui.*`) | 按需查阅分册 |
| :--- | :--- | :--- |
| 按钮、图标按钮、下拉选择框、下拉/右键/级联菜单 | `AppButton`、`AppIconButton`、`AppDropdownSelect<T>`、`AppDropdownMenu`、`AppMenu`、`AppSubMenu`、`AppMenuItemRow`、`CursorMenuAnchor` | `docs/components/01_buttons_and_menus.md` |
| 下拉输入框、数值/全选/搜索框、颜色、属性检查器、设置行 | `DropdownInputField`、`SelectAllOutlinedTextField`、`NumberOutlinedTextField`、`AppSearchField`、`ColorPickerField`、`InspectorPropRow`、`SettingItemRow` | `docs/components/02_inputs_and_inspectors.md` |
| 可拖拽弹窗、二次确认落盘、崩溃弹窗、Toast、Tooltip | `AppDraggableDialog`、`AppDialogHeader`、`AppConfirmDialog`、`executeConfirmedAction`、`AppCrashDialog`、`Toast`、`Modifier.tip` | `docs/components/03_dialogs_and_feedback.md` |
| 分割线、跨平台滚动条与首尾胶囊、顶栏管线、焦点调度 | `VerticalSplitter`、`HorizontalSplitter`、`VerticalScrollbarAdapter`、`HorizontalScrollbarAdapter`、`ScrollEdgeNavConfig`、`AppTopBar`、`AppFocusCoordinator` | `docs/components/04_layout_scroll_and_topbar.md` |
| Markdown/代码块渲染、AI 对话工作室、模型/技能/@提及面板 | `AppMarkdown`、`AppMarkdownCodeBlock`、`RenderStyledText`、`CommonChatStudioContent`、`CommonModelSelectionMenu`、`MentionDropdownPanel` | `docs/components/05_markdown_and_ai_chat.md` |
