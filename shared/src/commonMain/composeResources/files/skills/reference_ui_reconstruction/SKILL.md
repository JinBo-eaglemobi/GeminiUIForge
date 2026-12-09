---
id: reference_ui_reconstruction
name: 设计参考图拆解与 UI 还原工作流
description: 跨品类通用（Slot、棋牌、RPG、活动弹窗等）的“根据设计参考整图/图集拆解切图、精修入库、结构化排版与视觉对比还原”全流程标准作业规范。
triggers:
  - 参考图
  - 原图
  - 还原界面
  - 拆解界面
  - 切图组装
  - 图集拆解
  - 根据图片生成
  - 照着图做
  - reference
  - reconstruct
---

# 设计参考图拆解与 UI 还原工作流

## 1. 核心定位与职责边界 (Scope & Responsibilities)

本规范专职于 **基于用户提供的设计参考整图或图集进行像素级拆解、批量切图入库、结构化排版组装与视觉还原** 的跨品类通用工作流（适用于 Slot、棋牌、RPG、活动弹窗等各类界面）。

- **职责范围**：既有工程与资产盘点、参考图像素边界测量、批量切图与 Skia 精修入库、`assetHash` 绑定排版、离屏渲染对比与持久化诊断。
- **职责外边界**：不定义特定游戏品类的业务命名契约（特定品类规范按需叠加加载对应品类技能），亦不默认承担无参考图的从零美术创作。

---

## 2. 输入输出与确定性契约 (Contract & Invariants)

1. **确定性输入源契约**：
   - 参考原图以 `<attached_local_images>` 注入的本地物理路径为唯一确定性输入源（例如 `chat_attachments/xxx.jpg`），所有像素测量、切图与视觉比对均直接消费该物理路径。
   - 当且仅当用户明确要求重新生成或替换新美术资源时，方触发图像生成分支。
2. **批处理工具集契约**：
   - **批量切图入库 (`import_asset_sheet_pipeline`)**：显式传入 `imagePath`、`jsonContent`/`jsonPath` 与 `coordinateFormat`（`"pixel_ltrb"` | `"xywh"` | `"normalized_1000_yx"`），多图集使用 `sheets` 数组一次处理，仅产出切片素材并归档返回 `assetHash` 清单。
   - **批量 Skia 精修 (`process_image_skia` / `remove_background` / `bake_nine_patch`)**：使用 `items` 数组批量完成二次裁剪、去透明边（`trimAfterCrop: true`）、圆角、去背（`saveToLibrary: true`）与九宫格烘焙，统一汇总 `assetHash` 与实际像素宽高映射表。
3. **合法图元、列表复用与动态文本契约**：
   - 排版组装时图元 `type` 仅使用合法集合：`BUTTON`, `VIEW`, `TEXT`, `IMAGE`, `LIST`, `SPINE`, `COMBO_BOX`, `PROGRESS_BAR`, `POPUP_MENU`, `LOADER`, `SCROLL_BAR`, `SLIDER`, `INPUT`。
   - 图片图元绑定唯一 `assetHash`，可复用子界面通过 `type: "VIEW"` 配合 `targetPageId` 引用；动态数字与可配置文案使用 `TEXT` 图元独立呈现，与底图分离。
   - **单模板复用与临时页面清理铁律**：`SlotItem`、`SlotListItem` 等可复用子项仅建唯一 1 份模板页面，多实例预览通过 `LIST.properties.listItems`（填入 `url`/`title`/`icon`）驱动画布与截图展开；若为特定截图效果临时创建了辅助页面，**截图完成后必须调用 `edit_view_layout(mode="DELETE_PAGE", viewName="...")` 清理删除，严禁残留在工程内**。
4. **外部参考缺省自主推断契约**：
   - 特定游戏品类的规范文档（如 `slot_game_ui_spec`）仅在实际存在且可读时作为增强约束按需加载；缺失时直接依据参考图结构特征与通用游戏 UI 分层架构自主推断节点层级与命名并推进闭环。

---

## 3. 标准流水线与处理模型 (Lifecycle & Workflow Pipeline)

1. **Phase 1 — 盘点工程与定位原图**：调用 `get_template` 与 `list_assets` 盘点已有页面、画布基准尺寸及已入库 `assetHash`，并从 `<attached_local_images>` 提取参考图物理路径。
2. **Phase 2 — 精准像素边界测量**：优先调用 `execute_script`（`language: "auto"`）获取参考图真实物理宽高，并基于连通域/边缘轮廓或网格分析输出各独立控件的像素包围盒 JSON；若结构极简则直接基于真实宽高精确计算坐标。
3. **Phase 3 — 批量切图与 Skia 精修入库**：调用 `import_asset_sheet_pipeline`、`process_image_skia`、`remove_background` 与 `bake_nine_patch` 批量入库，产出完整的 `assetHash` 与尺寸映射表。
4. **Phase 4 — 品类规范叠加与自底向上组装**：按需读取对应品类规范后，调用 `edit_view_layout`（及 `add_block`/`update_block`）自底向上装配子组件与主场景。
5. **Phase 5 — 离屏渲染对比与临时页面清理**：调用 `compose_page_screenshot` 渲染成品页面，并结合 `compare_with_reference` 比对位置、比例与遮挡，通过 `update_block` 精准微调；若为特定截图效果创建了临时辅助页面，务必在保存前使用 `edit_view_layout(mode="DELETE_PAGE", viewName="...")` 清理删除。
6. **Phase 6 — 原子落盘与健康诊断**：调用 `save_project` 原子保存工程，并调用 `diagnose_view_data` 断言 `isHealthy == true`（零孤儿节点、零悬空引用）。

---

## 4. 架构物理红线 (Physical Invariants)

- 未经用户显式授权或确认弹窗放行，不得擅自调用 `generate_image` 覆盖或重绘美术资源，亦不得破坏性覆盖工程中既有非目标页面。
