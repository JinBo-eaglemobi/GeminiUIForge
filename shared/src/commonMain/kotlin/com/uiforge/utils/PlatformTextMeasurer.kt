package com.uiforge.utils

import org.jetbrains.skia.FontMgr
import org.jetbrains.skia.FontSlant
import org.jetbrains.skia.FontStyle
import org.jetbrains.skia.FontWeight
import org.jetbrains.skia.FontWidth
import org.jetbrains.skia.impl.use
import org.jetbrains.skia.paragraph.FontCollection
import org.jetbrains.skia.paragraph.ParagraphBuilder
import org.jetbrains.skia.paragraph.ParagraphStyle
import org.jetbrains.skia.paragraph.TextStyle
import kotlin.math.ceil
import kotlin.math.max

/**
 * 跨平台真实字体度量器接口
 */
object PlatformTextMeasurer {
    private val fontCollection: FontCollection by lazy {
        FontCollection().apply {
            setDefaultFontManager(FontMgr.default)
        }
    }

    fun measureText(
        text: String,
        fontSize: Int,
        letterSpacing: Int,
        leading: Int,
        isBold: Boolean,
        isItalic: Boolean,
        strokeWidth: Float,
        singleLine: Boolean,
        maxWidth: Float?
    ): Pair<Float, Float> {
        val safeText = if (text.isEmpty()) " " else text
        val effectiveFontSize = fontSize.coerceAtLeast(10).toFloat()
        val effectiveLeading = leading.coerceAtLeast(0).toFloat()
        val lineHeightRatio = (effectiveFontSize + effectiveLeading) / effectiveFontSize

        val skiaTextStyle = TextStyle().apply {
            this.fontSize = effectiveFontSize
            this.letterSpacing = letterSpacing.toFloat()
            this.fontStyle = FontStyle(
                if (isBold) FontWeight.BOLD else FontWeight.NORMAL,
                FontWidth.NORMAL,
                if (isItalic) FontSlant.ITALIC else FontSlant.UPRIGHT
            )
            this.height = lineHeightRatio
        }

        val paragraphStyle = ParagraphStyle().apply {
            if (singleLine) {
                this.maxLinesCount = 1
            }
        }

        var measuredW = 0f
        var measuredH = 0f

        try {
            ParagraphBuilder(paragraphStyle, fontCollection).use { builder ->
                builder.pushStyle(skiaTextStyle)
                builder.addText(safeText)
                builder.build().use { paragraph ->
                    val layoutConstraint = if (!singleLine && maxWidth != null && maxWidth > 0f) {
                        maxWidth.coerceAtLeast(10f)
                    } else {
                        Float.POSITIVE_INFINITY
                    }
                    paragraph.layout(layoutConstraint)
                    measuredW = if (layoutConstraint.isFinite()) {
                        paragraph.longestLine
                    } else {
                        paragraph.maxIntrinsicWidth
                    }
                    measuredH = paragraph.height
                }
            }
        } finally {
            skiaTextStyle.close()
            paragraphStyle.close()
        }

        val strokePadding = if (strokeWidth > 0f) strokeWidth * 2f else 0f
        val safeW = max(10f, ceil(measuredW + strokePadding))
        val safeH = max(effectiveFontSize, ceil(measuredH + strokePadding))
        return Pair(safeW, safeH)
    }
}
