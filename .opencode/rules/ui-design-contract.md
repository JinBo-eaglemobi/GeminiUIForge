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

## 4.3 强制复用公共组件注册表
以下基础交互组件与调度器已收口统一封装，业务层直接复用对应公共入口：

| 场景类别 | 标准组件 / 入口 (`com.uiforge.*`) | 核心契约与尺寸规范 |
| :--- | :--- | :--- |
| **菜单与级联浮层** | `AppMenu`、`AppSubMenu`、`AppMenuItemRow`、`AppMenuSectionHeader` (`ui.component`) | 覆盖下拉、枚举、右键菜单、级联二级菜单与多组选择器；`AppMenuTier.COMPACT`（保底 `280.dp`）/ `WIDE`（保底 `320.dp`，按视口 `85%` 弹性舒展）自适应尺寸与定位全内置，保持 `AppMenuTier` 默认宽高不被业务覆写；未经用户明确允许不退化为裸 `DropdownMenu` 或 `Popup + Surface` 充当菜单 |
| **标准操作按钮** | `AppButton`、`AppButtonTier`、`AppButtonVariant` (`ui.component`) | 三阶成对守恒：`COMPACT`（高 `28.dp` / 字 `11.sp` / 图标 `14.dp` / 圆角 `6.dp`）、`STANDARD`（`32.dp` / `12.sp` / `16.dp` / `8.dp`）、`LARGE`（`36.dp` / `13.sp` / `18.dp` / `8.dp`）；六类变体（`PRIMARY` / `TONAL` / `OUTLINED` / `GHOST` / `DESTRUCTIVE_OUTLINED` / `DESTRUCTIVE`）与内置 `isLoading` |
| **图标按钮** | `AppIconButton`、`AppIconButtonTier`、`AppIconButtonVariant` (`ui.component`) | 四阶成对守恒：`MICRO`（`20.dp`/`12.dp`/`4.dp`）、`COMPACT`（`28.dp`/`16.dp`/`6.dp`）、`STANDARD`（`32.dp`/`18.dp`/`6.dp`）、`LARGE`（`36.dp`/`20.dp`/`8.dp`）；尺寸由 `tier` 全权接管，通过 `tooltip` 挂载提示，支持 `GHOST`/`FILLED_TONAL`/`OUTLINED`/`FILLED` 与 `isLoading` |
| **面板分割拖拽** | `VerticalSplitter`、`HorizontalSplitter` (`ui.component`) | 基于 `Modifier.draggable` + `rememberDraggableState`（`startDragImmediately = true`）与 `rememberUpdatedState` 保活，`onDragStopped` 确保释放状态 |
| **滚动条与首尾直达** | `VerticalScrollbarAdapter`、`HorizontalScrollbarAdapter` (`ui.common`) | 覆盖所有滚动容器（`Box` 包裹，内容侧预留 `8~16.dp` 边距，滚动条作兄弟节点）；支持 `edgeNav: ScrollEdgeNavConfig?` 开启一键直达首尾胶囊；Android/JS 自动降级 |
| **数值输入** | `NumberOutlinedTextField` | 内置悬停滚轮调值、范围自动 Clamp、非法文本过滤与自适应步长 |
| **搜索过滤栏** | `AppSearchField` | 统一 `34.dp` 紧凑高度、搜索图标与一键清除 |
| **交互悬停提示** | `Modifier.tip(...)` + `GlobalTooltipHost` (`AppTooltip.kt`) | PC 端所有可交互按钮必挂，文案来自 `stringResource(...)`，内置视口下/右边缘防遮挡自动翻转 |
| **剪贴板写入** | `rememberClipboardAction()`、`Modifier.copyOnClick(...)` (`extend.ClipboardExtend`) | 自动处理 Windows 剪贴板独占重试、跨端封装与成功 Toast |
| **轻量气泡通知** | `Toast.show(message, type, durationMillis)` (`utils.Toast`) | 全局统一提示入口，支持 `SUCCESS` / `INFO` / `ERROR` |
| **二次确认即时落盘** | `executeConfirmedAction` (`utils.ConfirmedActionHelper`) | 破坏性/覆写操作确认后同步更新内存、后台清理物理文件并立即持久化刷盘 |
| **多卡片一键折叠** | `Icons.Default.UnfoldLess` / `UnfoldMore` 按钮 | 凡含 2 个及以上可折叠卡片的界面，在顶部 Header 配备全局一键折叠/展开切换 |
