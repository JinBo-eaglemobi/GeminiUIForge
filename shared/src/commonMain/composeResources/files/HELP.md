# UI Forge 帮助手册

欢迎使用 **UI Forge**！本工具利用 Google Gemini AI 与 Compose Multiplatform 打造，旨在通过 AI 能力大幅提升游戏 UI 资产与布局的设计效率。

---

## 1. 核心工作流 (Core Workflow)

### 🏠 首页工作台 (Home)
在首页，您可以总览并管理所有 UI Studio 工程与游戏项目。
- **UI Studio 工作台**：点击 UI 工程卡片直接进入多视图切片排版与 AI 智能协同工作室。
- **游戏工程管理**：新建或打开已纳管的游戏项目，进行实时预览与导出。

![首页概览](images/help/home_overview.png)

### 📐 视图与画布排版 (UI Studio Layout)
为您提供直观的可视化界面编辑体验。
- **容器独立视口**：**双击容器组件**进入独立视口标签页编辑直接子项，杜绝误触其他图层。
- **直观交互与 8 手柄变换**：直接拖拽移动图层，使用鼠标滚轮或工具栏缩放画布；选中组件后按 `T` 键激活 8 手柄边界拉伸变换，按 `Esc` 退出变换模式。
- **精准控制**：在右侧属性面板精确输入数值（X, Y, W, H）与组件专属属性。

![布局编辑界面](images/help/layout_editor.png)

### 🎨 核心资源生成 (Asset Generation)
将您的文本创意直接转化为游戏 UI 切片素材。
- **AI 对话生成**：在 UI Studio 内嵌 AI 对话面板或资产弹窗中生成美术资产，并一键存入项目素材库。
- **智能适配**：支持调用本地 Python (`rembg`) 进行透明抠图去背与九宫格安全区烘焙。

![资源生成面板](images/help/asset_generation.png)

---

## 2. 进阶 AI 能力 (Advanced AI Features)

随着版本的迭代，Forge 聚焦于 UI Studio 智能协同与素材资产管理：

### 🤖 UI Studio AI 架构师对话
通过内嵌 AI 架构师与 `UIProjectAiStudioDialog` 对话弹窗，结合 `@` 提及视图、图层与素材库文件夹，全自动编排界面布局与生成切片资源。

### ☁️ 云端资产库 (Cloud Assets)
无缝衔接云端模型产出的资产，通过云端资源对话框 (`CloudAssetDialog`) 浏览并快速引入高质量的通用组件素材。

---

## 3. 高级编辑工具 (Pro Editing Tools)

### 🪄 内置图像编辑器 (Image Editor)
无需切换到 PS！Forge 内置了图像裁剪与九宫格物理烘焙编辑功能 (`ImageEditorDialog` / `UIStudioImageEditorDialog`)：
- **区域裁剪**：轻松调整切图边界并适配目标尺寸。
- **九宫格烘焙**：精准调节四边安全区参数，保证缩放不变形。

![图像编辑器](images/help/image_editor.png)

### 📝 文本样式编辑器 (Text Style Editor)
不止于图片！对于游戏中的动态文本节点，提供丰富的排版配置。
- 调整字体大小、行高、对齐方式。
- 配置阴影、描边以及渐变色填充。

![文本样式编辑](images/help/text_style.png)

---

## 4. 环境与后台监控

### ⚙️ 环境配置与自动修复
如果您需要启用**本地背景移除（高性能抠图）**功能，请确保系统满足：
- **Python 3.9+** 安装并配置在环境变量中。
- **必要库**：`rembg`, `pillow`, `onnxruntime`。
*提示：在“设置 -> 环境检测”中，您可以一键扫描并让 Forge 自动为您安装修复缺失的依赖。*

### ⌨️ 常用快捷键 (Shortcuts)
| 快捷键 | 功能 |
| --- | --- |
| `Ctrl + Z` | 撤销操作 |
| `Ctrl + Shift + Z` / `Ctrl + Y` | 重做操作 |
| `Ctrl + S` | 手动保存当前工程 |
| `T` | 切换选中图元 8 手柄变换模式 |
| `Esc` | 退出变换模式 / 取消选中 |
| `Delete` | 删除选中图层 |

---
*更多高级技巧与最新源码，请访问 UI Forge 的 GitHub 代码仓库。*
