# UI Forge - 仓库智能体指令

基于 Google Gemini AI 与 Compose Multiplatform 的跨平台游戏 UI 辅助开发工具（AI 生图、视觉重塑、布局编辑、自动抠图）。核心技术栈：Kotlin Multiplatform (KMP) + Compose Multiplatform、Ktor、kotlinx-serialization。

---

## 一、 模块边界与平台优先级

### 1.1 工程模块拓扑与代码索引
- **全库结构与行号锚点首查入口**：定位模块、配置开关或具体文件时，优先 `read("PROJECT_STRUCTURE.md", offset=1, limit=55)`（先查 `§一`/`§二`，仅冷门包按顶部「分段读取导航」局部 `read` 对应章节，不整文件通读），免去全库 `glob`/`grep` 或派发 `explore` 子代理。
- `shared` — 核心共享模块，承载几乎全部业务逻辑（`commonMain` 按 `data / event / manager / model / service / state / ui / utils / viewmodel` 分包）。
- `desktopApp` — 桌面端独立应用壳模块（application），专职 JVM 启动、内存调优与原生安装包分发，入口位于 `desktopApp/src/main/kotlin/com/uiforge/main.kt`。
- `androidApp` — Android 壳模块（application），仅依赖 `:shared`。
- `webApp` — 独立 Web 浏览器宿主壳模块（application），仅依赖 `:shared`（含 `index.html`、`styles.css` 与浏览器入口）。
- `iosApp/` — Xcode 工程，独立于 Gradle 构建；`iosMain` 源码集导出 `Shared.framework` 供 Xcode 消费。
- **Gradle 编译目标**：覆盖 `android` / `jvm` / `js(browser)`。

### 1.2 桌面端第一优先级契约
- 桌面端 (JVM) 为第一优先级平台：所有代码改动须优先保证桌面端编译通过且运行正常；多平台实现冲突时以桌面端为准，其余平台差异后续通过 `expect/actual` 补齐。
- Android / JS / iOS 的适配可延后处理，不阻塞当前交付；涉及其他平台但未在本次验证时，须在交付说明中显式标注“待适配 / 未验证”。

---

## 二、 研发、构建与调试标准流水线

非纯只读类任务遵循以下正向闭环流水线：

### 2.1 文档先锁后更 (`功能说明文档/` 与 `PROJECT_STRUCTURE.md`)
1. **修改前**：定位并阅读 `功能说明文档/` 对应分册，审查基线功能清单、跨模块联动与既有约束，并在方案中显式审计关联波及影响。
2. **修改后**：完成代码实现、热更与实机审查后，同步更新对应的功能说明文档分册，保持文档与代码一致。
3. **结构索引同步 (`PROJECT_STRUCTURE.md`)**：仅当发生结构性变更（新增/删除/重命名/移动文件或目录、调整模块边界、或变动 `§二` 已登记的锚点符号）时，交付前同步更新 `PROJECT_STRUCTURE.md` 对应段落与文件计数；纯函数体内逻辑或文案微调免改。`spec-verifier` 与 `feature-impact-verifier` 核查文件增删/迁移时一并校验索引同步状态。
4. **交付前**：激活 `feature-impact-verifier` 技能，对照修改方案与基线文档完成全维度功能回归排查与实机验证。

### 2.2 静态初筛与单通道热重载分流
代码修改完成后（纯文档或注释修改除外），按以下单通道策略推进编译与生效：

| 运行状态 | 静态初筛 | 唯一构建 / 热替换通道 |
| :--- | :--- | :--- |
| **`compose-hot-reload` 在线 (`connected == true`)** | `idea_get_file_problems(errorsOnly=true, timeout=60000)` 毫秒级 PSI 速查（`timedOut == true` 时重试，严禁跳过） | 确认 `timedOut != true` 且 0 错误后委派 `hot-reloader` 子代理（内部由 `compose-hot-reload.reload()` 增量重编与热替换） |
| **`compose-hot-reload` 离线或未启动** | `idea_get_file_problems(errorsOnly=true, timeout=60000)` | 调用 `idea_build_project(filesToRebuild = [...])` 对变动文件局部增量编译（仅验证桌面端 JVM） |

- **热重载专职子代理委派 (`hot-reloader`)**：
  - **日常热更 (`requireRestart: false`)**：UI 排版、样式、文案及函数体内逻辑修改，优先原地 HotSwap 与 `reset_ui()`：`subagent(agent: "hot-reloader", prompt: JSON.stringify({ requireRestart: false, modifiedFiles: [...] }))`。
  - **强制重启 (`requireRestart: true`) 7 大白名单**：仅当改动命中以下条目时下发重启：① 增删类/数据类字段；② 修改函数签名或返回值；③ 修改 `enum class` 条目；④ 修改 `@Serializable` 数据类；⑤ 修改类继承或接口实现；⑥ 修改 ViewModel `init` 构造块、`StateFlow` 初始值或 `LaunchedEffect(Unit)` 启动自愈逻辑；⑦ 修改 JVM 堆内存或管理员提权配置。
  - **结果处置**：`success == true` ➔ 推进实机审查；`errorType == "TOOL_UNAVAILABLE"` ➔ 断连熔断弹窗移交用户决策；`errorType == "SYNTAX_ERROR"` ➔ 按行号修复后重新委派。
- **Kotlin 守护进程健康保障**：`gradle.properties` 锁定 `kotlin.compiler.execution.strategy=daemon`。热更耗时异常（`> 20s`）或 `%TEMP%\kotlin-daemon*.log` 出现 `LastSession` 选举异常时，仅定点清理对应僵尸 `KotlinCompileDaemon` PID 与孤儿 `%LOCALAPPDATA%\kotlin\daemon\*.run` 注册文件。
- **Compose Resources (`Res.string.*`) 暂态豁免**：新增 `strings.xml` 词条在访问器生成前，`Res.string.*` 未解析报错在 PSI 速查与规范校验阶段自动豁免（重点核验双语 `values`/`values-zh` 键值一致、占位符匹配与显式 `import uiforge.composeapp.generated.resources.*`）；访问器交由后续 `hot-reloader` 或轻量 `:shared:generateResourceAccessorsForCommonMain` 增量生成。

### 2.3 `xdebug` 运行态断点取证闭环
需核验运行态内存真实数据且同时满足 **IDEA MCP 在线** 与 **目标应用处于 Debug 模式**（`tools.idea.xdebug_get_debugger_status` 存在活跃 `sessionId`；Run 模式下先提示切换或经许可 `xdebug_start_debugger_session` 拉起）时：
1. **取证**：优先非挂起日志断点（`logExpression` + `suspendPolicy = "NONE"`）配合 `xdebug_control_session(action = "DRAIN_EVENTS")` 无干扰回捞轨迹；需钻取对象或表达式求值时设行断点（推荐附 `condition`）并调用 `xdebug_get_frame_values` / `xdebug_evaluate_expression`。
2. **清理恢复**：立即调用 `tools.idea.xdebug_remove_breakpoint(owner = "agent")` 清除全部断点并执行 `xdebug_control_session(action = "RESUME")`。
3. **修复生效**：修改源码后通过局部增量编译或 `hot-reloader` 生效。

### 2.4 实机交互与局部精准截图审查
- **真实用户流程优先**：校验与复现走完整人工交互链路（选中图层、点击属性面板控件、图层树拖拽等），真实暴露事件分发、弹窗时序与状态联动。
- **动态语义检索**：每次 `click_ui_node` 或 `set_ui_input_text` 前，先调用 `ui-forge_get_semantic_tree(query = ...)` 动态获取当前节点 ID 与动作能力。
- **局部精准截图**：审查弹窗、浮层、抽屉、属性卡片或单图元时，先查询目标 Bounds 再调用 `ui-forge_capture_ui_snapshot` 携带 `targetNodeId` 或外扩 `32~48px` 呼吸边距的 `region`；仅审查整窗视口全貌或无弹窗全屏工作区全局拓扑时截取整窗大图。

---

## 三、 核心编码底线与按需加载规范索引

### 3.1 核心编码底线
- **单实体单文件与组件拆分**：每个类/接口/枚举/单例独立同名 `.kt` 文件；每个 UI 文件仅声明 1 个具名 `@Composable`（`500~1000` 行，子组件拆至 `component/`），ViewModel/Manager/Service 上限 `1000~1500` 行并按子域拆分为 Delegate。
- **多语言 I18n**：UI 文案统一注册于 `values/strings.xml` 与 `values-zh/strings.xml`，仅通过 `stringResource(Res.string.XXX, ...)` 与 `%1$d`/`%1$s` 标准占位符读取与传参。
- **设计系统与公共组件复用**：颜色、字号与间距统一取自 `MaterialTheme.colorScheme.*`、`MaterialTheme.typography.*` 与 `LocalAppSpacing.current`；优先复用公共组件注册表（`AppMenu`、`AppButton`、`AppIconButton`、`VerticalSplitter`/`HorizontalSplitter`、`VerticalScrollbarAdapter`、`NumberOutlinedTextField`、`AppSearchField`、`Modifier.tip(...)`、`Toast` 等）。
- **二次确认即时落盘**：破坏性/覆写操作须弹出 `AppConfirmDialog`（`isDestructive = true`），确认后通过 `executeConfirmedAction` 同步更新内存、后台清理物理文件并立即持久化。

### 3.2 按需加载规范索引表
命中以下场景时，先 `read` 对应规范文件再进行方案设计与编码：

| 触发场景 | 必读规范文件 |
| :--- | :--- |
| 修改或校验 UI 组件、弹窗、样式、Tokens、代码拆分 | `.opencode/rules/ui-design-contract.md` 与 `功能说明文档/08_全局设计系统与通用基础组件规范.md` |
| 修改图元树、坐标系、UI Studio 架构、素材同步、AI 对话与工具域 | `.opencode/rules/architecture-invariants.md` 与对应 `功能说明文档/03~06` |
| 修改版本生成、Gradle 依赖、打包发布 CI 或环境脚本 | `.opencode/rules/build-release-notes.md` |
| 深度排查三网 MCP 调优、Kotlin Daemon 或 `xdebug` 细则 | `功能说明文档/09_三网协同调试与MCP服务中枢.md` |

---

## 四、 物理安全红线 (Physical Safety Invariants)

以下约束涉及物理不可逆破坏、安全边界与并发死锁风险，属于硬性兜底红线：

1. **密钥与外部依赖安全**：严禁泄露任何 API Key（尤其是 Gemini/Nanobanana 配置）；方案涉及新增第三方依赖库时必须先获用户明确许可；检索依赖源码优先查阅 `~/.m2/repository` 或 `~/.gradle/caches`。
2. **破坏性操作强制二次确认**：任何涉及物理删除本地文件、清空资产库、删除项目模板或破坏性重置的操作，**必须**弹出带有清晰后果说明的二次确认弹窗（`AppConfirmDialog`，确认按钮设 `isDestructive = true`），经确认后通过 `executeConfirmedAction` 执行物理清理与持久化。
3. **物理鼠标自动化安全倒计时门禁**：凡在测试、校准或自动化中接管物理鼠标设备（OS 光标移动、Win32/Robot/UIAutomation 物理指针输入），**必须**执行三阶段置顶安全弹窗（`Always On Top`）：① 操作前显式提示移开键鼠并完成可见倒计时（如 3 秒）；② 操作中保持置顶防干扰锁；③ 操作后立即展示完成态结果并在 3 秒后自动关闭。
4. **进程与构建防死锁红线**：
   - **严禁强杀跨工程共享的 `GradleDaemon` 进程或执行 `./gradlew --stop`**，严禁在热更前后调用任何外部杀进程/体检脚本；
   - **严禁在 `compose-hot-reload` 在线或 `reloadState == "reloading"` 期间并发调用 `idea_build_project`**，杜绝双构建器争抢 `build/` 锁与拉起多 Daemon；
   - **严禁并列执行上下游模块的复合 Gradle 任务**（如 `./gradlew :shared:<task> :<appModule>:<task>`；仅在单独对 `:shared` 执行独立单测或纯库检查时允许单独执行 `:shared:compileKotlinJvm`）；自动化构建校验**一律仅执行桌面端 (JVM)**。
5. **物理事实验证与成果留痕**：
   - 外部脚本或工具修改文件后，必须以 `git diff`、`read` 或 `Get-Content` 的物理读取结果为准；执行任何 Shell 命令前须完整打印命令内容；
   - 阶段性权衡延后的已知缺陷须记录至根目录 `todo_optimizations/` 独立 Markdown 文件（含“功能概述与现状 / 遗留缺陷与待优化技术核心 / 相关代码与核心资产清单”三区块），在相关模块重启或重构前主动查阅。
