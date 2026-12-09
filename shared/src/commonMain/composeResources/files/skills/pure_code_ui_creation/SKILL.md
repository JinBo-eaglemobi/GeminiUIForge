---
id: pure_code_ui_creation
name: 纯代码创建 UI 规则 (UIFactory)
description: 基于 TSCore UIFactory 的纯代码 FGUI 游戏界面构建规范。涵盖权威指南两级获取契约、元素多态路由（panel/icon/text/graph/button/list）、流式响应式排版、切片资源加载与生命周期挂载。
triggers:
  - 纯代码UI
  - UIFactory
  - 生成UI代码
  - 导出UI
  - 创建UI
  - pure-code-ui
---

# 纯代码 FGUI 界面构建规范 (UIFactory)

## 1. 核心定位与职责边界 (Scope & Responsibilities)

本规范专职于 **TSCore 框架下纯代码实现的 FGUI 游戏界面构建**（通过 `tsCore.UIFactory` 声明式装配界面），适用于不依赖 FGUI 编辑器导出二进制包、直接以 TypeScript 代码组织节点树与响应式布局的场景。

- **职责范围**：权威指南拉取确认、组件技术选型决策、声明式 UI 配置装配与容器挂载。
- **职责外边界**：不直接替代可视化画布 JSON 编辑（画布 JSON 编辑由 `edit_view_layout` 工具体系承载）。

---

## 2. 输入输出与确定性契约 (Contract & Invariants)

1. **权威指南两级获取契约**：
   - **一级本地读取**：优先通过 `read_project_file` 读取 `skills/pure_code_ui_creation/UIFactory_AI_UI_Creation_Guide.md`。
   - **二级网络直取（本地缺失时）**：若本地路径不存在，直接使用 `web_fetch` 从官方地址下载完整指南并确认全部字段 Schema 与约束后再生成代码：
     ```text
     https://raw.githubusercontent.com/boge-mvp/TypeScriptLib/refs/heads/master/AIGuideKit/UIFactory_AI_UI_Creation_Guide.md
     ```
2. **外部参考缺省自主推断契约**：
   - 上述外部指南仅在实际存在或网络下载成功并可读时作为增强约束加载；当本地与网络均不可达时，直接依据自身工程语义、`tsCore.UIFactory` 类型定义及通用 FGUI/TypeScript 架构常识自主思考推断并推进闭环。
3. **技术选型分级契约**：
   - **首选层**：使用 `UIFactory` 配置化工厂构建标准元素（`text` / `icon` / `graph` / `panel` / `list` / `button` 等）。
   - **兜底层**：对于工厂未封装的专用控件（如 `GProgressBar`、`GSlider`、`GComboBox`），使用原生 `fgui` 组件实例（`new fgui.XXX()`）并统一纳入 FGUI 显示树管理，保持单一渲染管线。

---

## 3. 标准流水线与处理模型 (Lifecycle & Workflow Pipeline)

1. **Phase 1 — 指南加载与确认**：按两级获取契约读取或下载 `UIFactory_AI_UI_Creation_Guide.md`，解析元素多态路由表、响应式参数与 Spine 挂接约定。
2. **Phase 2 — 声明式结构建模**：依据页面职责划分容器与子控件，按选型分级契约确定各节点的工厂配置 Schema 与切片资源引用。
3. **Phase 3 — 代码装配与挂载**：生成符合 TSCore 规范的 TypeScript 构建代码，确保所有子组件按流式/相对布局挂载至目标 `Main` 容器并完成静态语法校验。

---

## 4. 架构物理红线 (Physical Invariants)

- 未经用户明确授权或确认，不得覆盖或删除工程中已有的手写业务脚本与资源文件。
