package com.uiforge.service.game

import com.uiforge.model.gameproject.ForgeGameProjectConfig

actual fun createGameScaffoldBridge(): GameScaffoldBridge = IosGameScaffoldBridge

private object IosGameScaffoldBridge : GameScaffoldBridge {
    override fun validateGamePath(pathStr: String?): String? = null

    override fun readForgeGameConfig(gameRootDirPath: String): ForgeGameProjectConfig? = null

    override fun isGameProjectActivated(gameRootDirPath: String): Boolean = false

    override fun inspectGameProject(gameRootDirPath: String): com.uiforge.model.gameproject.GameProjectInspection =
        com.uiforge.model.gameproject.GameProjectInspection(
            targetPath = gameRootDirPath,
            kind = com.uiforge.model.gameproject.GameProjectKind.EMPTY_OR_NEW
        )

    override suspend fun bindExistingGameProject(
        gameRootDirPath: String,
        projectName: String,
        canvasWidth: Int,
        canvasHeight: Int
    ): Result<ForgeGameProjectConfig> =
        Result.failure(UnsupportedOperationException("iOS does not support game scaffold binding"))

    override suspend fun activateGameProject(
        gameRootDirPath: String,
        projectName: String,
        canvasWidth: Int,
        canvasHeight: Int,
        onProgress: (step: Int, total: Int, message: String) -> Unit,
        onLog: (String) -> Unit
    ): Result<ForgeGameProjectConfig> =
        Result.failure(UnsupportedOperationException("iOS does not support game scaffold activation"))

    override fun getPreviewUrl(gameRootDirPath: String): String? = null

    override suspend fun exportCurrentPageToGame(
        gameRootDirPath: String,
        page: com.uiforge.model.ui.UIStudioPage,
        assetLibrary: com.uiforge.ui.uistudio.model.UIAssetLibrary?,
        allPages: List<com.uiforge.model.ui.UIStudioPage>,
        exportConfig: com.uiforge.model.export.UIExportConfig,
        onLog: (String) -> Unit
    ): Result<Unit> =
        Result.failure(UnsupportedOperationException("iOS does not support game scaffold activation"))
}
