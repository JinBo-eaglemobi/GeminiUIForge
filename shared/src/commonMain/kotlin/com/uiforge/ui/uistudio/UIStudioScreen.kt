package com.uiforge.ui.uistudio

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import com.uiforge.data.repository.TemplateRepository
import com.uiforge.model.app.AppScreen
import com.uiforge.model.app.ShortcutAction
import com.uiforge.ui.component.AppTopBar
import com.uiforge.ui.component.VerticalSplitter
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.uistudio.component.*
import com.uiforge.ui.uistudio.model.UIStudioFocusArea
import com.uiforge.viewmodel.AppViewModel
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.skiko.OS
import org.jetbrains.skiko.hostOs
import uiforge.composeapp.generated.resources.Res
import uiforge.composeapp.generated.resources.screen_ui_studio

/**
 * 全新独立的 UI Studio 主工作台容器界面。
 *
 * 遵循一文件一 Composable 规范，聚合三栏双向自由拖拽工作台布局：
 * - 顶部 TopBar 控制条
 * - 左侧复合面板 LeftSidebar（上：视图界面列表 Views | 中：水平手柄 | 下：素材库 Assets）
 * - 左侧纵向拖拽分割线 VerticalSplitter（支持自由拖拽左侧宽度）
 * - 中部核心交互画布 CanvasArea（自适应占据剩余空间，默认自适应居中，悬浮 AI Chat 按钮）
 * - 右侧纵向拖拽分割线 VerticalSplitter（支持自由拖拽右侧宽度）
 * - 右侧图元属性 Inspector 面板 PropertyPanel
 */
@Composable
fun UIStudioScreen(
    appViewModel: AppViewModel,
    templateRepository: TemplateRepository = remember { TemplateRepository() },
    onMcpClicked: () -> Unit = {},
    onHelpClicked: () -> Unit = {},
    onSettingsClicked: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val projectState = appViewModel.state.value.project
    val viewModel = remember(projectState.projectId) {
        UIStudioViewModel()
    }
    val state = viewModel.state
    var containerCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val focusRequester = remember { FocusRequester() }

    DisposableEffect(viewModel) {
        com.uiforge.service.mcp.McpUiActionPipeline.registerActiveUiStudioViewModel(viewModel)
        onDispose {
            com.uiforge.service.mcp.McpUiActionPipeline.unregisterActiveUiStudioViewModel(viewModel)
        }
    }

    LaunchedEffect(projectState) {
        viewModel.loadProject(projectState)
        viewModel.checkDraft()
        viewModel.canvasEditor.updateMaxHistorySteps(appViewModel.state.value.globalState.maxHistorySteps)
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {}
    }

    val globalMaxHistorySteps = appViewModel.state.collectAsState().value.globalState.maxHistorySteps
    LaunchedEffect(globalMaxHistorySteps) {
        viewModel.canvasEditor.updateMaxHistorySteps(globalMaxHistorySteps)
    }

    // 收集全局快捷键中枢分发的事件
    LaunchedEffect(Unit) {
        appViewModel.shortcutEvent.collect { action ->
            when (action) {
                ShortcutAction.UNDO -> viewModel.canvasEditor.undo()
                ShortcutAction.REDO -> viewModel.canvasEditor.redo()
                ShortcutAction.SAVE -> viewModel.saveProject(templateRepository)
                ShortcutAction.COPY -> viewModel.canvasEditor.copySelectedBlock()
                ShortcutAction.PASTE -> viewModel.canvasEditor.pasteBlock(templateRepository)
                ShortcutAction.CUT -> viewModel.canvasEditor.cutSelectedBlock(templateRepository)
                ShortcutAction.DELETE -> {
                    val s = viewModel.state
                    val isSafe = s.renamingBlockId == null && s.renamingView == null && s.renamingViewFolder == null &&
                        s.deletingView == null && s.deletingViewFolder == null
                    if (isSafe) {
                        when (s.activeFocusArea) {
                            UIStudioFocusArea.VIEWS_PANEL -> {
                                s.currentView?.let { viewModel.pageManager.requestDeleteView(it) }
                            }
                            UIStudioFocusArea.CANVAS_OR_HIERARCHY -> {
                                s.selectedBlockId?.let { viewModel.canvasEditor.deleteSelectedBlock(it, templateRepository) }
                            }
                            UIStudioFocusArea.ASSET_PANEL -> {
                                // 素材面板由其自身 Key.Delete 监听或批量删除逻辑处理
                            }
                        }
                    }
                }
                ShortcutAction.MOVE_UP -> viewModel.canvasEditor.nudgeSelectedBlock(0f, -1f)
                ShortcutAction.MOVE_UP_FAST -> viewModel.canvasEditor.nudgeSelectedBlock(0f, -10f)
                ShortcutAction.MOVE_DOWN -> viewModel.canvasEditor.nudgeSelectedBlock(0f, 1f)
                ShortcutAction.MOVE_DOWN_FAST -> viewModel.canvasEditor.nudgeSelectedBlock(0f, 10f)
                ShortcutAction.MOVE_LEFT -> viewModel.canvasEditor.nudgeSelectedBlock(-1f, 0f)
                ShortcutAction.MOVE_LEFT_FAST -> viewModel.canvasEditor.nudgeSelectedBlock(-10f, 0f)
                ShortcutAction.MOVE_RIGHT -> viewModel.canvasEditor.nudgeSelectedBlock(1f, 0f)
                ShortcutAction.MOVE_RIGHT_FAST -> viewModel.canvasEditor.nudgeSelectedBlock(10f, 0f)
                ShortcutAction.RENAME -> {
                    val selId = viewModel.state.selectedBlockId
                    if (selId != null) viewModel.canvasEditor.startRenameBlock(selId)
                }
            }
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                modeBadge = stringResource(Res.string.screen_ui_studio),
                showBackButton = true,
                onNavigateBack = {
                    viewModel.requestExit(onDirectExit = {
                        appViewModel.navigateTo(AppScreen.HOME)
                    })
                },
                showBreadcrumbSlash = true,
                leftTrailingContent = {
                    UIStudioTopBarBreadcrumb(state = state)
                },
                leadingRightItems = uiStudioTopBarItems(
                    viewModel = viewModel,
                    templateRepo = templateRepository
                ),
                onMcpClicked = onMcpClicked,
                onHelpClicked = onHelpClicked,
                onSettingsClicked = onSettingsClicked
            )
        },
        modifier = modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val isCtrl = event.isCtrlPressed || event.isMetaPressed
                val isShift = event.isShiftPressed
                val isMac = hostOs.isMacOS || hostOs == OS.Ios
                val isDeleteKey = if (isMac) event.key == Key.Delete || event.key == Key.Backspace else event.key == Key.Delete

                when {
                    // Ctrl+Z / Cmd+Z: 撤销
                    isCtrl && !isShift && event.key == Key.Z -> {
                        viewModel.canvasEditor.undo()
                        true
                    }
                    // Ctrl+Y / Ctrl+Shift+Z / Cmd+Shift+Z: 重做
                    (isCtrl && event.key == Key.Y) || (isCtrl && isShift && event.key == Key.Z) -> {
                        viewModel.canvasEditor.redo()
                        true
                    }
                    // Ctrl+S / Cmd+S: 保存
                    isCtrl && event.key == Key.S -> {
                        viewModel.saveProject(templateRepository)
                        true
                    }
                    // Ctrl+C: 复制组件
                    isCtrl && event.key == Key.C -> {
                        viewModel.canvasEditor.copySelectedBlock()
                        true
                    }
                    // Ctrl+V: 粘贴组件
                    isCtrl && event.key == Key.V -> {
                        viewModel.canvasEditor.pasteBlock(templateRepository)
                        true
                    }
                    // Ctrl+X: 剪切组件
                    isCtrl && event.key == Key.X -> {
                        viewModel.canvasEditor.cutSelectedBlock(templateRepository)
                        true
                    }
                    // Ctrl+D: 快速克隆组件
                    isCtrl && event.key == Key.D -> {
                        viewModel.canvasEditor.duplicateSelectedBlock(templateRepository)
                        true
                    }
                    // F2: 重命名组件
                    event.key == Key.F2 -> {
                        val selId = viewModel.state.selectedBlockId
                        if (selId != null) {
                            viewModel.canvasEditor.startRenameBlock(selId)
                            true
                        } else false
                    }
                    // Delete: 删除图元或视图（冒泡到此处说明无文本输入框消费此按键）
                    isDeleteKey && !isCtrl -> {
                        val s = viewModel.state
                        val isSafe = s.renamingBlockId == null && s.renamingView == null && s.renamingViewFolder == null &&
                            s.deletingView == null && s.deletingViewFolder == null
                        if (!isSafe) {
                            false
                        } else when (s.activeFocusArea) {
                            UIStudioFocusArea.VIEWS_PANEL -> {
                                val cv = s.currentView
                                if (cv != null) {
                                    viewModel.pageManager.requestDeleteView(cv)
                                    true
                                } else false
                            }
                            UIStudioFocusArea.CANVAS_OR_HIERARCHY -> {
                                val selId = s.selectedBlockId
                                if (selId != null) {
                                    viewModel.canvasEditor.deleteSelectedBlock(selId, templateRepository)
                                    true
                                } else false
                            }
                            UIStudioFocusArea.ASSET_PANEL -> false
                        }
                    }
                    // 方向键平移组件
                    event.key == Key.DirectionUp -> {
                        if (viewModel.state.selectedBlockId != null) {
                            viewModel.canvasEditor.nudgeSelectedBlock(0f, if (isShift) -10f else -1f)
                            true
                        } else false
                    }
                    event.key == Key.DirectionDown -> {
                        if (viewModel.state.selectedBlockId != null) {
                            viewModel.canvasEditor.nudgeSelectedBlock(0f, if (isShift) 10f else 1f)
                            true
                        } else false
                    }
                    event.key == Key.DirectionLeft -> {
                        if (viewModel.state.selectedBlockId != null) {
                            viewModel.canvasEditor.nudgeSelectedBlock(if (isShift) -10f else -1f, 0f)
                            true
                        } else false
                    }
                    event.key == Key.DirectionRight -> {
                        if (viewModel.state.selectedBlockId != null) {
                            viewModel.canvasEditor.nudgeSelectedBlock(if (isShift) 10f else 1f, 0f)
                            true
                        } else false
                    }
                    else -> false
                }
            }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val density = LocalDensity.current
            val totalContainerWidth = maxWidth

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { containerCoords = it }
            ) {
                // 左侧复合侧栏（上：视图 Views | 下：素材库 Assets，可上下拖拽高度）
                if (state.isAssetPanelVisible) {
                    UIStudioLeftSidebar(
                        viewModel = viewModel,
                        templateRepo = templateRepository,
                        modifier = Modifier
                            .width(state.leftPanelWidth)
                            .fillMaxHeight()
                    )

                    // 左侧纵向拖拽分割线（官方 draggable 封装，毫秒级无损平滑响应）
                    VerticalSplitter(
                        onDrag = { deltaPx ->
                            val deltaDp = with(density) { deltaPx.toDp() }
                            viewModel.viewport.updateLeftPanelWidth(
                                viewModel.state.leftPanelWidth + deltaDp,
                                totalContainerWidth = totalContainerWidth
                            )
                        },
                        onDragEnd = {
                            viewModel.viewport.saveWorkspaceLayout()
                        }
                    )
                }

                // 中部核心交互画布与顶部多标签页
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    // 顶部多页面标签栏
                    UIStudioPageTabBar(
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 核心交互画布
                    UIStudioCanvasArea(
                        viewModel = viewModel,
                        assetPathResolver = { hash -> viewModel.assetLibrary.findAssetByHash(hash)?.relativePath },
                        assetUpdatedAtResolver = { hash -> viewModel.assetLibrary.findAssetByHash(hash)?.updatedAt },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }

                // 右侧纵向拖拽分割线与右侧边栏（受 isRightSidebarVisible 状态控制）
                if (state.isRightSidebarVisible) {
                    VerticalSplitter(
                        onDrag = { deltaPx ->
                            val deltaDp = with(density) { deltaPx.toDp() }
                            viewModel.viewport.updateRightPanelWidth(
                                viewModel.state.rightPanelWidth - deltaDp,
                                totalContainerWidth = totalContainerWidth
                            )
                        },
                        onDragEnd = {
                            viewModel.viewport.saveWorkspaceLayout()
                        }
                    )

                    // 右侧复合边栏（属性检查面板 / AI 对话面板，可自由拖拽宽度与上下高度）
                    UIStudioRightSidebar(
                        viewModel = viewModel,
                        templateRepo = templateRepository,
                        modifier = Modifier
                            .width(state.rightPanelWidth)
                            .fillMaxHeight()
                    )
                }
            }
        }

        UIStudioDialogHost(
            viewModel = viewModel,
            appViewModel = appViewModel,
            templateRepository = templateRepository
        )
    }
}
