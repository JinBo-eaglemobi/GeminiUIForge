package com.uiforge.ui.uistudio.dialog

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uiforge.composeapp.generated.resources.*
import com.uiforge.data.repository.TemplateRepository
import com.uiforge.extend.rememberClipboardAction
import com.uiforge.model.export.UIExportConfig
import com.uiforge.model.export.UIExportFormat
import com.uiforge.model.gameproject.GameProjectInspection
import com.uiforge.model.gameproject.GameProjectKind
import com.uiforge.ui.common.VerticalScrollbarAdapter
import com.uiforge.ui.component.AppButton
import com.uiforge.ui.component.AppButtonTier
import com.uiforge.ui.component.AppButtonVariant
import com.uiforge.ui.component.AppIconButton
import com.uiforge.ui.component.AppIconButtonTier
import com.uiforge.ui.component.InspectorPropRow
import com.uiforge.ui.component.SelectAllOutlinedTextField
import com.uiforge.ui.component.dialog.AppDraggableAlertDialog
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.pathBannerBackground
import com.uiforge.ui.theme.success
import com.uiforge.ui.theme.successContainer
import com.uiforge.ui.uistudio.UIStudioViewModel
import com.uiforge.ui.uistudio.dialog.component.ExportFormatCard
import com.uiforge.utils.rememberFilePicker
import org.jetbrains.compose.resources.stringResource

/**
 * UI Studio 游戏项目关联激活与纯代码资源导出一体化融合弹窗组件 (GameProjectActivationDialog)。
 *
 * 核心功能融合：
 * 1. 游戏项目名称与宿主机外部物理保存目录设定（含私有缓存目录拦截防呆）；
 * 2. 智能工程特征探测（完整已有项目 / 半成品源码 / 全新脚手架）；
 * 3. 纯代码 UIFactory 资源导出三维格式定制 (散装单个JSON / 单一合包JSON / 单一二进制合包)；
 * 4. 首次使用时由系统自动弹出引导，确认后持久化记忆并作为后续默认导出模式；
 * 5. 全套环境检测、自动安装、脚手架写入与流式终端日志查看。
 */
@Composable
fun GameProjectActivationDialog(
    viewModel: UIStudioViewModel,
    templateRepo: TemplateRepository,
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current
    val state = viewModel.state
    val currentProject = state.project
    val initialProjectName = currentProject?.projectId ?: "NewGameProject"

    var inputProjectName: String by remember { mutableStateOf(initialProjectName) }
    var inputParentPath: String by remember {
        val existingPath = currentProject?.gameProjectPath?.replace('\\', '/')
        val defaultParent = if (!existingPath.isNullOrBlank()) {
            val parent = existingPath.substringBeforeLast('/', "")
            if (parent.isNotBlank()) parent else existingPath
        } else {
            ""
        }
        mutableStateOf(defaultParent)
    }

    // 导出格式三态选择状态 (从工程持久化配置中恢复默认值)
    val existingExportConfig = currentProject?.exportConfig ?: UIExportConfig()
    var selectedFormat: UIExportFormat by remember { mutableStateOf(existingExportConfig.format) }

    var isConsoleFullscreen by remember { mutableStateOf(false) }
    val copyToClipboard = rememberClipboardAction()

    val finalProjectDirectory = remember(inputParentPath, inputProjectName) {
        val cleanParent = inputParentPath.trim().replace('\\', '/').trimEnd('/')
        val cleanName = inputProjectName.trim()
        if (cleanParent.isNotBlank() && cleanName.isNotBlank()) {
            "$cleanParent/$cleanName"
        } else if (cleanParent.isNotBlank()) {
            cleanParent
        } else {
            ""
        }
    }

    val pathErrorMsg = remember(inputParentPath, inputProjectName, finalProjectDirectory) {
        if (inputParentPath.isBlank()) {
            "请选择或填写游戏保存父目录"
        } else if (inputProjectName.isBlank()) {
            "游戏项目名称不能为空"
        } else {
            viewModel.scaffoldBridge.validateGamePath(finalProjectDirectory)
        }
    }
    val isPathValid = pathErrorMsg == null

    // 智能探测当前路径下是否已有成熟工程或源码
    val inspection = remember(finalProjectDirectory, isPathValid) {
        if (isPathValid && finalProjectDirectory.isNotBlank()) {
            viewModel.scaffoldBridge.inspectGameProject(finalProjectDirectory)
        } else {
            null
        }
    }

    LaunchedEffect(inspection?.detectedName) {
        val detected = inspection?.detectedName
        if (!detected.isNullOrBlank() && inputProjectName == initialProjectName) {
            inputProjectName = detected
        }
    }

    val isActivating = state.isGameActivating
    val canConfirm = isPathValid && inputProjectName.isNotBlank() && !isActivating

    val logListState = rememberLazyListState()

    val dirPicker = rememberFilePicker(
        title = stringResource(Res.string.gp_form_save_path_pick),
        isFolder = true,
        onResult = { selectedPath ->
            if (!selectedPath.isNullOrBlank()) {
                inputParentPath = selectedPath.replace('\\', '/').trimEnd('/')
            }
        }
    )

    LaunchedEffect(state.gameActivationLogs.size) {
        if (state.gameActivationLogs.isNotEmpty()) {
            logListState.animateScrollToItem(state.gameActivationLogs.size - 1)
        }
    }

    val dialogWidth = if (isConsoleFullscreen) 1200.dp else spacing.dialogLargeWidth

    AppDraggableAlertDialog(
        onDismissRequest = {
            if (!isActivating) {
                viewModel.dismissGameActivationDialog()
            }
        },
        modifier = modifier.width(dialogWidth),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.small)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = stringResource(Res.string.export_settings_dialog_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                AppIconButton(
                    imageVector = if (isConsoleFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                    onClick = { isConsoleFullscreen = !isConsoleFullscreen },
                    tier = AppIconButtonTier.STANDARD,
                    tooltip = if (isConsoleFullscreen) stringResource(Res.string.game_activation_console_exit_fullscreen)
                              else stringResource(Res.string.game_activation_console_fullscreen)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = spacing.small),
                verticalArrangement = Arrangement.spacedBy(spacing.medium)
            ) {
                if (!isConsoleFullscreen) {
                    // 顶部说明提示条（Unity / Figma 工业中性深炭灰风格）
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(spacing.small),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.small)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(Res.string.game_activation_dialog_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // ==================== 板块一：游戏工程关联物理路径 ====================
                    Text(
                        text = "项目路径与名称",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(spacing.inspectorRowSpacing)
                    ) {
                        InspectorPropRow(
                            label = "项目名称",
                            labelWidth = 84.dp,
                            tooltip = "游戏工程唯一名称"
                        ) {
                            SelectAllOutlinedTextField(
                                value = inputProjectName,
                                onValueChange = { inputProjectName = it },
                                singleLine = true,
                                enabled = !isActivating,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        InspectorPropRow(
                            label = "保存目录",
                            labelWidth = 84.dp,
                            tooltip = "项目在本地磁盘的保存父目录"
                        ) {
                            SelectAllOutlinedTextField(
                                value = inputParentPath,
                                onValueChange = { inputParentPath = it },
                                placeholder = { Text("例如 D:/WorkSpace/Idea/TypeScript", style = MaterialTheme.typography.bodySmall) },
                                singleLine = true,
                                isError = !isPathValid,
                                enabled = !isActivating,
                                trailingIcon = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall),
                                        modifier = Modifier.padding(end = spacing.extraSmall)
                                    ) {
                                        if (inputParentPath.isNotEmpty() && !isActivating) {
                                            AppIconButton(
                                                imageVector = Icons.Default.Clear,
                                                onClick = { inputParentPath = "" },
                                                tier = AppIconButtonTier.COMPACT,
                                                tooltip = "清空路径"
                                            )
                                        }
                                        AppIconButton(
                                            imageVector = Icons.Default.FolderOpen,
                                            onClick = dirPicker,
                                            tier = AppIconButtonTier.COMPACT,
                                            tooltip = stringResource(Res.string.gp_form_save_path_pick),
                                            enabled = !isActivating
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // 完整物理路径概览指示条（纯正 Unity / Figma 工业中性风格，消灭表单假外观与硬编码字号）
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.pathBannerBackground,
                            border = androidx.compose.foundation.BorderStroke(
                                0.8.dp,
                                if (!isPathValid) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = spacing.small, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Route,
                                        contentDescription = null,
                                        tint = if (!isPathValid) MaterialTheme.colorScheme.error
                                               else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "完整路径:",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    SelectionContainer(modifier = Modifier.weight(1f, fill = false)) {
                                        if (finalProjectDirectory.isNotBlank()) {
                                            val cleanParent = inputParentPath.trim().replace('\\', '/').trimEnd('/')
                                            val cleanName = inputProjectName.trim()
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (cleanParent.isNotBlank()) {
                                                    Text(
                                                        text = "$cleanParent/",
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontFamily = FontFamily.Monospace
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Text(
                                                    text = cleanName.ifBlank { "—" },
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = if (!isPathValid) MaterialTheme.colorScheme.error
                                                           else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = "—",
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontFamily = FontFamily.Monospace
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                if (finalProjectDirectory.isNotBlank()) {
                                    AppIconButton(
                                        imageVector = Icons.Default.ContentCopy,
                                        onClick = {
                                            copyToClipboard(finalProjectDirectory, "已复制工程完整物理路径")
                                        },
                                        tier = AppIconButtonTier.MICRO,
                                        tooltip = "复制完整路径"
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(spacing.small)
                    ) {
                        // 智能工程特征检测结果卡片展示
                        if (inspection != null && !isConsoleFullscreen) {
                            when (inspection.kind) {
                                GameProjectKind.COMPLETE_PROJECT -> {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.successContainer,
                                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.success.copy(alpha = 0.5f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(spacing.small),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(spacing.small)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.VerifiedUser,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.success,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = stringResource(Res.string.game_activation_kind_complete),
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = inspection.summaryText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                                GameProjectKind.PARTIAL_SOURCE_PROJECT -> {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(spacing.small),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(spacing.small)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Inventory2,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = stringResource(Res.string.game_activation_kind_source),
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = inspection.summaryText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                                GameProjectKind.EMPTY_OR_NEW -> {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(spacing.small),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(spacing.small)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = stringResource(Res.string.game_activation_kind_new),
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = inspection.summaryText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                                GameProjectKind.ALREADY_ACTIVATED -> {}
                            }
                        }

                        if (!isPathValid && !pathErrorMsg.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(start = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = pathErrorMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    // ==================== 板块二：纯代码 UIFactory 资源导出格式定制 ====================
                    Text(
                        text = stringResource(Res.string.export_settings_format_section),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.small)
                    ) {
                        ExportFormatCard(
                            title = stringResource(Res.string.export_format_separate_title),
                            description = stringResource(Res.string.export_format_separate_desc),
                            icon = Icons.Default.Description,
                            tag = "开发期推荐",
                            isSelected = selectedFormat == UIExportFormat.SEPARATE_JSON,
                            onClick = { selectedFormat = UIExportFormat.SEPARATE_JSON },
                            modifier = Modifier.weight(1f)
                        )

                        ExportFormatCard(
                            title = stringResource(Res.string.export_format_bundle_title),
                            description = stringResource(Res.string.export_format_bundle_desc),
                            icon = Icons.Default.FolderZip,
                            tag = "生产期明文",
                            isSelected = selectedFormat == UIExportFormat.BUNDLE_JSON,
                            onClick = { selectedFormat = UIExportFormat.BUNDLE_JSON },
                            modifier = Modifier.weight(1f)
                        )

                        ExportFormatCard(
                            title = stringResource(Res.string.export_format_binary_title),
                            description = stringResource(Res.string.export_format_binary_desc),
                            icon = Icons.Default.Bolt,
                            tag = "95%无损高压",
                            isSelected = selectedFormat == UIExportFormat.BINARY_BUNDLE,
                            onClick = { selectedFormat = UIExportFormat.BINARY_BUNDLE },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    // 全屏模式下展示紧凑单行状态摘要
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = spacing.medium, vertical = spacing.small),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.small),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "项目: $inputProjectName  |  目录: $finalProjectDirectory  |  格式: ${selectedFormat.name}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(
                                onClick = { isConsoleFullscreen = false },
                                contentPadding = PaddingValues(horizontal = spacing.small, vertical = 0.dp)
                            ) {
                                Icon(Icons.Default.FullscreenExit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(spacing.extraSmall))
                                Text(
                                    text = stringResource(Res.string.game_activation_console_exit_fullscreen),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }

                // 激活流水线进度与日志展示区域
                AnimatedVisibility(visible = isActivating || state.gameActivationLogs.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(spacing.small)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.small),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (isActivating) "进度 [${state.gameActivationStep}/${state.gameActivationTotalSteps}]" else "构建完成",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = state.gameActivationMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall)
                            ) {
                                if (state.gameActivationLogs.isNotEmpty()) {
                                    val copySuccessMsg = stringResource(Res.string.game_activation_console_copy_success)
                                    AppIconButton(
                                        imageVector = Icons.Default.ContentCopy,
                                        onClick = {
                                            val allLogs = state.gameActivationLogs.joinToString("\n")
                                            copyToClipboard(allLogs, copySuccessMsg)
                                        },
                                        tier = AppIconButtonTier.COMPACT,
                                        tooltip = stringResource(Res.string.game_activation_console_copy_all)
                                    )
                                }
                                AppIconButton(
                                    imageVector = if (isConsoleFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                    onClick = { isConsoleFullscreen = !isConsoleFullscreen },
                                    tier = AppIconButtonTier.COMPACT,
                                    tooltip = if (isConsoleFullscreen) stringResource(Res.string.game_activation_console_exit_fullscreen)
                                              else stringResource(Res.string.game_activation_console_fullscreen)
                                )
                            }
                        }

                        if (isActivating) {
                            LinearProgressIndicator(
                                progress = { (state.gameActivationStep.toFloat() / state.gameActivationTotalSteps.toFloat()).coerceIn(0.05f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                            )
                        }

                        val consoleHeight = if (isConsoleFullscreen) 480.dp else 200.dp
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(consoleHeight)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1E1E1E))
                                .border(1.dp, Color(0xFF333333), RoundedCornerShape(8.dp))
                        ) {
                            SelectionContainer(modifier = Modifier.fillMaxSize()) {
                                LazyColumn(
                                    state = logListState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = spacing.small, vertical = 6.dp)
                                        .padding(end = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    items(state.gameActivationLogs) { logLine ->
                                        Text(
                                            text = logLine,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.sp,
                                                lineHeight = 15.sp
                                            ),
                                            color = if (logLine.contains("ERR") || logLine.contains("失败")) Color(0xFFFF5252)
                                            else if (logLine.contains("WARN")) Color(0xFFFFD54F)
                                            else Color(0xFFCCCCCC)
                                        )
                                    }
                                }
                            }

                            VerticalScrollbarAdapter(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .fillMaxHeight(),
                                scrollState = logListState
                            )
                        }
                    }
                }

                if (!state.gameActivationError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(spacing.small),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.small)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = state.gameActivationError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            val isCompleteProject = inspection?.kind == GameProjectKind.COMPLETE_PROJECT
            val isSourceProject = inspection?.kind == GameProjectKind.PARTIAL_SOURCE_PROJECT
            val isAlreadyActivated = inspection?.kind == GameProjectKind.ALREADY_ACTIVATED ||
                (!currentProject?.gameProjectPath.isNullOrBlank() && viewModel.scaffoldBridge.isGameProjectActivated(
                    currentProject.gameProjectPath
                ))

            Row(horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
                // 操作 1：仅保存配置
                AppButton(
                    onClick = {
                        val newConfig = UIExportConfig(format = selectedFormat)
                        viewModel.updateGameProjectAndExportConfig(finalProjectDirectory, newConfig, templateRepo)
                        viewModel.dismissGameActivationDialog()
                    },
                    text = stringResource(Res.string.export_settings_btn_save),
                    tier = AppButtonTier.STANDARD,
                    variant = AppButtonVariant.OUTLINED,
                    enabled = canConfirm,
                    tooltip = "仅保存工程关联与导出格式配置"
                )

                // 操作 2：初始化并激活 / 保存并立即导出
                val confirmText = when {
                    isActivating -> stringResource(Res.string.game_activation_step_installing_deps)
                    isAlreadyActivated -> stringResource(Res.string.export_settings_btn_save_and_export)
                    isCompleteProject -> stringResource(Res.string.game_activation_btn_bind_existing)
                    isSourceProject -> stringResource(Res.string.game_activation_btn_build_existing)
                    else -> stringResource(Res.string.game_activation_btn_confirm)
                }
                val confirmIcon = when {
                    isActivating -> null
                    isAlreadyActivated -> Icons.Default.PlayArrow
                    isCompleteProject -> Icons.Default.Link
                    isSourceProject -> Icons.Default.Build
                    else -> Icons.Default.PlayArrow
                }

                AppButton(
                    onClick = {
                        val newConfig = UIExportConfig(format = selectedFormat)
                        viewModel.updateGameProjectAndExportConfig(finalProjectDirectory, newConfig, templateRepo)

                        if (isAlreadyActivated) {
                            // 已激活成熟工程：直接关闭弹窗并显式使用最新选定的格式执行导出与运行
                            viewModel.dismissGameActivationDialog()
                            viewModel.exportAndPreviewGame(finalProjectDirectory, newConfig, templateRepo)
                        } else if (isCompleteProject) {
                            viewModel.bindExistingGameProject(
                                repo = templateRepo,
                                gameProjectName = inputProjectName.trim(),
                                targetDir = finalProjectDirectory
                            )
                        } else {
                            viewModel.activateGameProject(
                                repo = templateRepo,
                                gameProjectName = inputProjectName.trim(),
                                targetDir = finalProjectDirectory
                            )
                        }
                    },
                    text = confirmText,
                    icon = confirmIcon,
                    tier = AppButtonTier.STANDARD,
                    variant = AppButtonVariant.PRIMARY,
                    enabled = canConfirm,
                    isLoading = isActivating,
                    tooltip = if (isAlreadyActivated) "保存配置并立即导出纯代码资源" else "关联工程并配置导出格式"
                )
            }
        },
        dismissButton = {
            if (!isActivating) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.small),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!currentProject?.gameProjectPath.isNullOrBlank()) {
                        AppButton(
                            onClick = { viewModel.clearGameProjectPath(templateRepo) },
                            text = "清除配置",
                            tier = AppButtonTier.STANDARD,
                            variant = AppButtonVariant.DESTRUCTIVE_OUTLINED,
                            tooltip = "解除当前绑定的游戏工程路径"
                        )
                    }
                    AppButton(
                        onClick = { viewModel.dismissGameActivationDialog() },
                        text = stringResource(Res.string.game_activation_btn_cancel),
                        tier = AppButtonTier.STANDARD,
                        variant = AppButtonVariant.GHOST
                    )
                }
            }
        }
    )
}
