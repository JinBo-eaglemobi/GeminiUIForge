package com.uiforge.model.sandbox

/**
 * 沙盒图元关联关系分类。
 */
enum class SandboxRelationCategory {
    /** 所属父容器 */
    PARENT,

    /** 外部子组件或子界面引用 (`src` / `targetPageId`) */
    CHILD_REF,

    /** 同页面动效关联 (`transitions`) */
    TRANSITION,

    /** 相对锚点约束关系 (`relations`) */
    ANCHOR_RELATION
}
