package com.uiforge.ui.dialog.system.settings

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.uiforge.model.app.ShortcutAction
import com.uiforge.ui.dialog.system.settings.component.SettingGroupHeader
import com.uiforge.ui.dialog.system.settings.component.ShortcutSettingRow

/**
 * 快捷键配置设置区块 (工业流线高密度重塑版)。
 *
 * 允许用户查看并修改应用内各项核心操作绑定的全局快捷键。
 * 严格遵循 28dp 行高、2dp 极小间距与 120dp 紧凑键盘录入胶囊规范，一屏全览。
 */
@Composable
fun ShortcutSettings(
    globalState: com.uiforge.state.app.AppGlobalState,
    appViewModel: com.uiforge.viewmodel.AppViewModel,
    settingsViewModel: com.uiforge.viewmodel.AppSettingsViewModel
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // ── 1. 历史操作分组 ──
        SettingGroupHeader("历史撤销与重做")

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            listOf(ShortcutAction.UNDO, ShortcutAction.REDO).forEach { action ->
                ShortcutSettingRow(
                    action = action,
                    globalShortcuts = globalState.shortcuts,
                    onSave = { key ->
                        settingsViewModel.saveShortcut(action, key)
                        appViewModel.updateShortcutState(action, key)
                    }
                )
            }
        }

        // ── 2. 工程与文件分组 ──
        SettingGroupHeader("工程与文件")

        ShortcutSettingRow(
            action = ShortcutAction.SAVE,
            globalShortcuts = globalState.shortcuts,
            onSave = { key ->
                settingsViewModel.saveShortcut(ShortcutAction.SAVE, key)
                appViewModel.updateShortcutState(ShortcutAction.SAVE, key)
            }
        )

        // ── 3. 图层编辑分组 ──
        SettingGroupHeader("图层编辑")

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            listOf(
                ShortcutAction.COPY, ShortcutAction.PASTE, ShortcutAction.CUT,
                ShortcutAction.RENAME, ShortcutAction.DELETE
            ).forEach { action ->
                ShortcutSettingRow(
                    action = action,
                    globalShortcuts = globalState.shortcuts,
                    onSave = { key ->
                        settingsViewModel.saveShortcut(action, key)
                        appViewModel.updateShortcutState(action, key)
                    }
                )
            }
        }
    }
}
