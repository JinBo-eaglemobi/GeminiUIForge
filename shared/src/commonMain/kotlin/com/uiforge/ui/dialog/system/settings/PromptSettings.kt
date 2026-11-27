package com.uiforge.ui.dialog.system.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import uiforge.composeapp.generated.resources.*
import kotlinx.coroutines.launch
import com.uiforge.manager.PromptManager
import com.uiforge.manager.PromptMeta
import com.uiforge.ui.component.AppButton
import com.uiforge.ui.component.AppButtonTier
import com.uiforge.ui.component.AppButtonVariant
import com.uiforge.ui.component.SelectAllOutlinedTextField
import com.uiforge.ui.component.ToastType
import com.uiforge.ui.dialog.system.settings.component.PromptTemplateFlowRow
import com.uiforge.ui.dialog.system.settings.component.SettingGroupHeader
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.selectedBackground
import com.uiforge.ui.theme.selectedBorder
import com.uiforge.utils.Toast
import com.uiforge.viewmodel.AppViewModel
import org.jetbrains.compose.resources.stringResource

/**
 * 提示词查看模式枚举
 */
enum class PromptViewMode {
    /** 当前生效/正在编辑的版本 */
    CURRENT,
    /** 出厂内置默认预设（只读旧版对比） */
    FACTORY_DEFAULT
}

/**
 * 提示词管理设置子面板组件 (工业流线风格重塑版)。
 *
 * 核心特性：
 * 1. 集中管理系统内置全量 13 大核心 AI 提示词模板；
 * 2. 在线编辑并写入外部缓存目录 (~/.uiforge/prompts/)，大模型调用时 100% 优先读取外部缓存；
 * 3. 增强对比功能：支持随时切换查看出厂原始旧版预设（只读模式），并提供一键回填覆盖；
 * 4. 按钮统一复用标准 AppButton，编辑区采用 400dp 流线等宽字体与微边框。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PromptSettings(
    appViewModel: AppViewModel
) {
    val promptManager = remember { appViewModel.aiService.promptManager }
    val metas = remember { promptManager.promptMetas }
    var selectedMeta by remember { mutableStateOf(metas.first()) }

    var currentContent by remember(selectedMeta) { mutableStateOf("") }
    var defaultContent by remember(selectedMeta) { mutableStateOf("") }
    var initialContent by remember(selectedMeta) { mutableStateOf("") }
    var hasPhysicalFile by remember(selectedMeta) { mutableStateOf(false) }
    var isCustomized by remember(selectedMeta) { mutableStateOf(false) }
    var isLoading by remember(selectedMeta) { mutableStateOf(true) }
    var viewMode by remember(selectedMeta) { mutableStateOf(PromptViewMode.CURRENT) }

    var customizedMap by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }

    val coroutineScope = rememberCoroutineScope()
    val spacing = LocalAppSpacing.current

    fun reloadCustomizedMap() {
        coroutineScope.launch {
            customizedMap = metas.associate { it.id to promptManager.isCustomized(it.id) }
        }
    }

    LaunchedEffect(Unit) {
        reloadCustomizedMap()
    }

    val saveSuccessTip = stringResource(Res.string.prompt_settings_save_success)
    val resetSuccessTip = stringResource(Res.string.prompt_settings_reset_success)
    val saveBtnText = stringResource(Res.string.prompt_settings_save_btn)
    val resetBtnText = stringResource(Res.string.prompt_settings_reset_btn)
    val applyDefaultSuccessTip = stringResource(Res.string.prompt_apply_default_success)
    val applyDefaultBtnText = stringResource(Res.string.prompt_apply_default_btn)
    val applyDefaultTip = stringResource(Res.string.prompt_apply_default_tip)
    val tabCurrentText = stringResource(Res.string.prompt_tab_current)
    val tabDefaultText = stringResource(Res.string.prompt_tab_default)
    val badgeModifiedText = stringResource(Res.string.prompt_badge_modified)
    val readonlyNoticeText = stringResource(Res.string.prompt_readonly_notice)

    LaunchedEffect(selectedMeta) {
        isLoading = true
        viewMode = PromptViewMode.CURRENT
        val text = promptManager.getPrompt(selectedMeta.id)
        val defaultText = promptManager.getDefaultResourcePrompt(selectedMeta.id)
        currentContent = text
        defaultContent = defaultText
        initialContent = text
        hasPhysicalFile = promptManager.hasPhysicalExternalFile(selectedMeta.id)
        isCustomized = promptManager.isCustomized(selectedMeta.id)
        isLoading = false
    }

    val isModified = currentContent != initialContent
    val hasDiffFromDefault = promptManager.normalizeText(currentContent) != promptManager.normalizeText(defaultContent)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.medium)
    ) {
        // ── 1. 模板快速选择面板 ──
        val customizedCount = customizedMap.count { it.value }
        val defaultCount = metas.size - customizedCount

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f),
            shape = AppShapes.medium,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(spacing.medium)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = spacing.small),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "选择要配置的提示词功能模板:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.small),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = AppShapes.small,
                            color = MaterialTheme.colorScheme.selectedBackground,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.selectedBorder)
                        ) {
                            Text(
                                text = "已自定义: $customizedCount",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }

                        Surface(
                            shape = AppShapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Text(
                                text = "出厂预置: $defaultCount",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                PromptTemplateFlowRow(
                    metas = metas,
                    selectedMeta = selectedMeta,
                    customizedMap = customizedMap,
                    onSelect = { selectedMeta = it }
                )
            }
        }

        // ── 2. 当前选中模板编辑面板 ──
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f),
            shape = AppShapes.medium,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(spacing.medium)) {
                // 顶部元数据与版本切换
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(spacing.small))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = selectedMeta.displayNameZh,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(spacing.small))
                            Surface(
                                color = when {
                                    isModified -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                                    isCustomized -> MaterialTheme.colorScheme.selectedBackground
                                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                },
                                shape = AppShapes.small,
                                border = BorderStroke(
                                    0.8.dp,
                                    when {
                                        isModified -> MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                                        isCustomized -> MaterialTheme.colorScheme.selectedBorder
                                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = when {
                                            isModified -> "正在编辑 (未保存 *)"
                                            isCustomized -> "已自定义 (外部生效中)"
                                            else -> "出厂预置默认"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            isModified -> MaterialTheme.colorScheme.error
                                            isCustomized -> MaterialTheme.colorScheme.onSurface
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                        Text(
                            text = selectedMeta.descZh,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }

                    // 版本对比分段器
                    ButtonGroup(
                        overflowIndicator = { },
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        customItem(
                            buttonGroupContent = {
                                val leadingShape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)
                                ToggleButton(
                                    checked = viewMode == PromptViewMode.CURRENT,
                                    onCheckedChange = { viewMode = PromptViewMode.CURRENT },
                                    shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(
                                        shape = leadingShape,
                                        pressedShape = leadingShape,
                                        checkedShape = leadingShape
                                    )
                                ) {
                                    Icon(Icons.Default.Check, null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(spacing.extraSmall))
                                    Text(
                                        text = if (hasDiffFromDefault) "$tabCurrentText ($badgeModifiedText)" else tabCurrentText,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            },
                            menuContent = { }
                        )
                        customItem(
                            buttonGroupContent = {
                                val trailingShape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp)
                                ToggleButton(
                                    checked = viewMode == PromptViewMode.FACTORY_DEFAULT,
                                    onCheckedChange = { viewMode = PromptViewMode.FACTORY_DEFAULT },
                                    shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(
                                        shape = trailingShape,
                                        pressedShape = trailingShape,
                                        checkedShape = trailingShape
                                    )
                                ) {
                                    Icon(Icons.Default.History, null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(spacing.extraSmall))
                                    Text(text = tabDefaultText, style = MaterialTheme.typography.labelSmall)
                                }
                            },
                            menuContent = { }
                        )
                    }
                }

                Spacer(Modifier.height(spacing.small))

                // Prompt 400dp 流线等宽编辑区
                if (isLoading) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(400.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    }
                } else {
                    if (viewMode == PromptViewMode.FACTORY_DEFAULT) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                                shape = AppShapes.small,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth().padding(bottom = spacing.extraSmall)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = spacing.small, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.History,
                                        null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.tertiary
                                    )
                                    Spacer(Modifier.width(spacing.extraSmall))
                                    Text(
                                        text = readonlyNoticeText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }

                            SelectAllOutlinedTextField(
                                value = defaultContent,
                                onValueChange = {},
                                readOnly = true,
                                modifier = Modifier.fillMaxWidth().height(364.dp),
                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                )
                            )
                        }
                    } else {
                        SelectAllOutlinedTextField(
                            value = currentContent,
                            onValueChange = { currentContent = it },
                            modifier = Modifier.fillMaxWidth().height(400.dp),
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                        )
                    }
                }

                Spacer(Modifier.height(spacing.medium))

                // 底部操作按钮栏 (规范统一复用 AppButton)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (viewMode == PromptViewMode.FACTORY_DEFAULT) {
                        AppButton(
                            text = applyDefaultBtnText,
                            icon = Icons.Default.Restore,
                            tier = AppButtonTier.STANDARD,
                            variant = AppButtonVariant.PRIMARY,
                            tooltip = applyDefaultTip,
                            onClick = {
                                currentContent = defaultContent
                                viewMode = PromptViewMode.CURRENT
                                Toast.show(applyDefaultSuccessTip, ToastType.INFO)
                            }
                        )
                    } else {
                        AppButton(
                            text = resetBtnText,
                            icon = Icons.Default.Refresh,
                            tier = AppButtonTier.STANDARD,
                            variant = AppButtonVariant.DESTRUCTIVE_OUTLINED,
                            enabled = hasPhysicalFile || isCustomized || hasDiffFromDefault,
                            tooltip = "删除外部缓存并回滚至打包内置的出厂默认提示词",
                            onClick = {
                                coroutineScope.launch {
                                    promptManager.resetPrompt(selectedMeta.id)
                                    val defaultText = promptManager.getDefaultResourcePrompt(selectedMeta.id)
                                    currentContent = defaultText
                                    initialContent = defaultText
                                    hasPhysicalFile = false
                                    isCustomized = false
                                    reloadCustomizedMap()
                                    Toast.show(resetSuccessTip, ToastType.SUCCESS)
                                }
                            }
                        )

                        Spacer(Modifier.width(spacing.small))

                        AppButton(
                            text = saveBtnText,
                            icon = Icons.Default.Save,
                            tier = AppButtonTier.STANDARD,
                            variant = AppButtonVariant.PRIMARY,
                            enabled = isModified || !isCustomized,
                            tooltip = saveBtnText,
                            onClick = {
                                coroutineScope.launch {
                                    val ok = promptManager.savePrompt(selectedMeta.id, currentContent)
                                    if (ok) {
                                        initialContent = currentContent
                                        hasPhysicalFile = true
                                        isCustomized = promptManager.isCustomized(selectedMeta.id)
                                        reloadCustomizedMap()
                                        Toast.show(saveSuccessTip, ToastType.SUCCESS)
                                    } else {
                                        Toast.show("保存提示词失败", ToastType.ERROR)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
