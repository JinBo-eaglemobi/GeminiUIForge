package com.uiforge.service.game

import com.uiforge.model.gameproject.ForgeGameProjectConfig
import com.uiforge.model.gameproject.GameProjectInspection
import com.uiforge.model.export.UIExportConfig
import com.uiforge.model.ui.UIStudioPage
import com.uiforge.model.ui.UIViewFolder
import com.uiforge.ui.uistudio.model.UIAssetLibrary
import java.io.File

/**
 * JVM 平台的 GameScaffoldBridge 实现。
 * 委托至单例 GameScaffoldService。
 */
class JvmGameScaffoldBridge : GameScaffoldBridge {

    override fun validateGamePath(pathStr: String?): String? =
        GameScaffoldService.validateGamePath(pathStr)

    override fun readForgeGameConfig(gameRootDirPath: String): ForgeGameProjectConfig? =
        GameScaffoldService.readForgeGameConfig(File(gameRootDirPath))

    override fun isGameProjectActivated(gameRootDirPath: String): Boolean =
        GameScaffoldService.isGameProjectActivated(File(gameRootDirPath))

    override fun inspectGameProject(gameRootDirPath: String): GameProjectInspection =
        GameScaffoldService.inspectGameProject(File(gameRootDirPath))

    override suspend fun bindExistingGameProject(
        gameRootDirPath: String,
        projectName: String,
        canvasWidth: Int,
        canvasHeight: Int
    ): Result<ForgeGameProjectConfig> =
        GameScaffoldService.bindExistingGameProject(
            gameRootDir = File(gameRootDirPath),
            projectName = projectName,
            canvasWidth = canvasWidth,
            canvasHeight = canvasHeight
        )

    override suspend fun activateGameProject(
        gameRootDirPath: String,
        projectName: String,
        canvasWidth: Int,
        canvasHeight: Int,
        resBasePath: String,
        subPageKeys: List<String>,
        onProgress: (step: Int, total: Int, message: String) -> Unit,
        onLog: (String) -> Unit
    ): Result<ForgeGameProjectConfig> =
        GameScaffoldService.activateGameProject(
            gameRootDir = File(gameRootDirPath),
            projectName = projectName,
            canvasWidth = canvasWidth,
            canvasHeight = canvasHeight,
            resBasePath = resBasePath,
            subPageKeys = subPageKeys,
            onProgress = onProgress,
            onLog = onLog
        )

    override suspend fun isExportUpToDate(
        gameRootDirPath: String,
        projectId: String,
        projectUpdatedAt: Long,
        pages: List<UIStudioPage>,
        exportConfig: UIExportConfig
    ): Boolean =
        GameUiExportService.isExportUpToDate(
            gameRootDir = File(gameRootDirPath),
            projectId = projectId,
            projectUpdatedAt = projectUpdatedAt,
            pages = pages,
            exportConfig = exportConfig
        )

    override suspend fun compileGameSourceIfNeeded(
        gameRootDirPath: String,
        onLog: (String) -> Unit
    ): Result<Boolean> =
        GameScaffoldService.compileGameSourceIfNeeded(
            gameRootDir = File(gameRootDirPath),
            onLog = onLog
        )

    override fun getPreviewUrl(gameRootDirPath: String): String? {
        val rootDir = File(gameRootDirPath)
        val config = GameScaffoldService.readForgeGameConfig(rootDir)
        val runDirName = config?.runDir ?: "build"
        val entryHtmlName = config?.entryHtml ?: "index.html"
        val htmlFile = File(rootDir, "$runDirName/$entryHtmlName")
        if (!htmlFile.exists()) return null

        val absPath = htmlFile.absolutePath.replace("\\", "/")
        val driveMatch = Regex("^([a-zA-Z]):/(.*)$").find(absPath)
        return if (driveMatch != null) {
            val drive = driveMatch.groupValues[1].uppercase()
            val rest = driveMatch.groupValues[2]
            "http://localhost:1234/$drive/$rest"
        } else {
            "http://localhost:1234/${absPath.trimStart('/')}"
        }
    }

    override suspend fun exportCurrentPageToGame(
        gameRootDirPath: String,
        page: UIStudioPage,
        assetLibrary: UIAssetLibrary?,
        allPages: List<UIStudioPage>,
        viewFolders: List<UIViewFolder>,
        exportConfig: UIExportConfig,
        onLog: (String) -> Unit
    ): Result<Unit> =
        GameUiExportService.exportPageToGameProject(
            gameRootDir = File(gameRootDirPath),
            page = page,
            assetLibrary = assetLibrary,
            allPages = allPages,
            viewFolders = viewFolders,
            exportConfig = exportConfig,
            onLog = onLog
        )
}

actual fun createGameScaffoldBridge(): GameScaffoldBridge = JvmGameScaffoldBridge()
