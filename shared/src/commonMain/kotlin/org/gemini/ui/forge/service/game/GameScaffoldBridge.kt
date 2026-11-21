package org.gemini.ui.forge.service.game

import org.gemini.ui.forge.model.export.UIExportConfig
import org.gemini.ui.forge.model.gameproject.ForgeGameProjectConfig
import org.gemini.ui.forge.model.gameproject.GameProjectInspection
import org.gemini.ui.forge.model.ui.UIStudioPage
import org.gemini.ui.forge.ui.uistudio.model.UIAssetLibrary

/**
 * UI Studio 游戏项目脚手架与激活服务跨平台契约接口。
 */
interface GameScaffoldBridge {

    /** 校验路径合法性（严禁私有缓存目录），返回错误信息（合法则返回 null） */
    fun validateGamePath(pathStr: String?): String?

    /** 读取指定根目录下的 forge-game.json 配置 */
    fun readForgeGameConfig(gameRootDirPath: String): ForgeGameProjectConfig?

    /** 判断项目是否已成功完成初次脚手架与构建激活 */
    fun isGameProjectActivated(gameRootDirPath: String): Boolean

    /** 智能探测目标目录的游戏工程特征（是否为完整已有项目、半成品源码或空白目录） */
    fun inspectGameProject(gameRootDirPath: String): GameProjectInspection

    /**
     * 将目标成熟游戏工程直接无损关联接入（绝对保护现有代码与依赖，无需重复初始化）
     */
    suspend fun bindExistingGameProject(
        gameRootDirPath: String,
        projectName: String,
        canvasWidth: Int,
        canvasHeight: Int
    ): Result<ForgeGameProjectConfig>

    /** 执行全套环境自愈、脚手架写入、pnpm install 与 rollup 打包流水线 */
    suspend fun activateGameProject(
        gameRootDirPath: String,
        projectName: String,
        canvasWidth: Int,
        canvasHeight: Int,
        onProgress: (step: Int, total: Int, message: String) -> Unit = { _, _, _ -> },
        onLog: (String) -> Unit = {}
    ): Result<ForgeGameProjectConfig>

    /** 获取可用于在浏览器中运行 index.html 的本地服务 URL 地址 */
    fun getPreviewUrl(gameRootDirPath: String): String?

    /**
     * 将当前 UI Studio 页面图元树与切片资产导出到游戏项目，并执行一次 rollup 极速编译打包
     */
    suspend fun exportCurrentPageToGame(
        gameRootDirPath: String,
        page: UIStudioPage,
        assetLibrary: UIAssetLibrary?,
        allPages: List<UIStudioPage> = listOf(page),
        exportConfig: UIExportConfig = UIExportConfig(),
        onLog: (String) -> Unit = {}
    ): Result<Unit>
}

expect fun createGameScaffoldBridge(): GameScaffoldBridge
