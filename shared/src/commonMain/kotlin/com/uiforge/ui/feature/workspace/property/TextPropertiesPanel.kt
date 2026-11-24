package com.uiforge.ui.feature.workspace.property

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.uiforge.model.ui.BlockProperties
import com.uiforge.model.ui.UIBlock
import com.uiforge.ui.component.ColorPickerField
import com.uiforge.ui.component.NumberOutlinedTextField
import com.uiforge.ui.component.SelectAllOutlinedTextField
import com.uiforge.ui.component.TextStyleToolbar
import com.uiforge.ui.theme.LocalAppSpacing

/**
 * 文本组件的专属属性面板
 */
@Composable
fun TextPropertiesPanel(
    selectedBlock: UIBlock,
    onPropertiesChanged: (BlockProperties) -> Unit
) {
    val props = selectedBlock.properties as? BlockProperties.TextProperties ?: BlockProperties.TextProperties()
    Text("文本配置", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
    Spacer(Modifier.height(LocalAppSpacing.current.small))
    SelectAllOutlinedTextField(
        value = props.text,
        onValueChange = { onPropertiesChanged(props.copy(text = it)) },
        label = { Text("文本内容") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
    )
    Spacer(Modifier.height(LocalAppSpacing.current.small))
    TextStyleToolbar(
        isBold = props.isBold,
        onBoldChanged = { onPropertiesChanged(props.copy(isBold = it)) },
        isItalic = props.isItalic,
        onItalicChanged = { onPropertiesChanged(props.copy(isItalic = it)) },
        horizontalAlign = props.horizontalAlign,
        onHorizontalAlignChanged = { onPropertiesChanged(props.copy(horizontalAlign = it)) },
        verticalAlign = props.verticalAlign,
        onVerticalAlignChanged = { onPropertiesChanged(props.copy(verticalAlign = it)) }
    )
    Spacer(Modifier.height(LocalAppSpacing.current.small))
    Row(horizontalArrangement = Arrangement.spacedBy(LocalAppSpacing.current.small)) {
        ColorPickerField(
            label = "文本颜色",
            hexColor = props.textColor,
            onColorChanged = { onPropertiesChanged(props.copy(textColor = it)) },
            modifier = Modifier.weight(1.5f)
        )
        NumberOutlinedTextField(
            value = props.textSize.toString(),
            onValueChange = { onPropertiesChanged(props.copy(textSize = it.toIntOrNull() ?: props.textSize)) },
            label = { Text("字号") },
            modifier = Modifier.weight(1f),
            isFloat = false
        )
    }
    Spacer(Modifier.height(LocalAppSpacing.current.small))
    Row(horizontalArrangement = Arrangement.spacedBy(LocalAppSpacing.current.small)) {
        ColorPickerField(
            label = "描边颜色",
            hexColor = props.strokeColor,
            onColorChanged = { onPropertiesChanged(props.copy(strokeColor = it)) },
            modifier = Modifier.weight(1.5f)
        )
        NumberOutlinedTextField(
            value = props.strokeWidth.toString(),
            onValueChange = { onPropertiesChanged(props.copy(strokeWidth = it.toFloatOrNull() ?: props.strokeWidth)) },
            label = { Text("描边宽度") },
            modifier = Modifier.weight(1f),
            isFloat = true
        )
    }
}
