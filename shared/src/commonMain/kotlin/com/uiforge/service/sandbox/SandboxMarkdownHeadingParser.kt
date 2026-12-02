package com.uiforge.service.sandbox

import com.uiforge.model.sandbox.MarkdownHeadingItem

/**
 * Markdown 标题大纲静态解析器。
 *
 * 支持标准 ATX 标题（`#` ~ `######`）及 Setext 二级标题（`===` / `---`），
 * 自动跳过围栏代码块（```` ``` ```` / `~~~`）中的注释行（例如 `# Python comment`），
 * 并按行号计算归一化位置比，供右侧大纲列表联动跳转。
 */
object SandboxMarkdownHeadingParser {

    private val atxRegex = Regex("""^\s{0,3}(#{1,6})(?:\s+(.*?))?\s*#*\s*$""")

    fun parseHeadings(markdown: String): List<MarkdownHeadingItem> {
        if (markdown.isBlank()) return emptyList()
        val lines = markdown.lines()
        val totalLines = lines.size.coerceAtLeast(1)
        val result = mutableListOf<MarkdownHeadingItem>()

        var activeFenceChar: Char? = null
        var activeFenceLen = 0
        var headingSeq = 0

        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            val trimmedStart = line.trimStart()

            // 检测围栏代码块开关状态
            val fenceMatch = detectFence(trimmedStart)
            if (fenceMatch != null) {
                val (ch, len) = fenceMatch
                if (activeFenceChar == null) {
                    activeFenceChar = ch
                    activeFenceLen = len
                } else if (activeFenceChar == ch && len >= activeFenceLen && trimmedStart.drop(len).isBlank()) {
                    activeFenceChar = null
                    activeFenceLen = 0
                }
                i++
                continue
            }

            if (activeFenceChar != null) {
                i++
                continue
            }

            // 1. 优先匹配 ATX 标题（# ... ######）
            val atx = atxRegex.matchEntire(line)
            if (atx != null) {
                val level = atx.groupValues[1].length
                val rawTitle = atx.groupValues[2].trim()
                val cleanTitle = cleanMarkdownInlineSyntax(rawTitle)
                if (cleanTitle.isNotBlank()) {
                    headingSeq++
                    result += MarkdownHeadingItem(
                        id = "h_${headingSeq}_$i",
                        level = level,
                        title = cleanTitle,
                        lineIndex = i,
                        scrollRatio = (i.toFloat() / totalLines.toFloat()).coerceIn(0f, 1f)
                    )
                }
                i++
                continue
            }

            // 2. 兼容 Setext 标题（下一行为 === 或 ---）
            if (i + 1 < lines.size) {
                val curTrimmed = line.trim()
                val nextTrimmed = lines[i + 1].trim()
                if (curTrimmed.isNotBlank() && !curTrimmed.startsWith(">") && !curTrimmed.startsWith("- ") && !curTrimmed.startsWith("* ")) {
                    val isH1Underline = nextTrimmed.length >= 2 && nextTrimmed.all { it == '=' }
                    val isH2Underline = nextTrimmed.length >= 2 && nextTrimmed.all { it == '-' }
                    if (isH1Underline || isH2Underline) {
                        val cleanTitle = cleanMarkdownInlineSyntax(curTrimmed)
                        if (cleanTitle.isNotBlank()) {
                            headingSeq++
                            result += MarkdownHeadingItem(
                                id = "h_${headingSeq}_$i",
                                level = if (isH1Underline) 1 else 2,
                                title = cleanTitle,
                                lineIndex = i,
                                scrollRatio = (i.toFloat() / totalLines.toFloat()).coerceIn(0f, 1f)
                            )
                        }
                        i += 2
                        continue
                    }
                }
            }

            i++
        }

        return result
    }

    private fun detectFence(trimmedStart: String): Pair<Char, Int>? {
        if (trimmedStart.startsWith("```")) {
            val len = trimmedStart.takeWhile { it == '`' }.length
            return '`' to len
        }
        if (trimmedStart.startsWith("~~~")) {
            val len = trimmedStart.takeWhile { it == '~' }.length
            return '~' to len
        }
        return null
    }

    /**
     * 剥离标题内的 Markdown 行内修饰符号（加粗、斜体、行内代码、链接文字保留），提升大纲可读性。
     */
    private fun cleanMarkdownInlineSyntax(raw: String): String {
        return raw
            .replace(Regex("""!\[([^\]]*)]\([^)]*\)"""), "$1")
            .replace(Regex("""\[([^\]]+)]\([^)]*\)"""), "$1")
            .replace(Regex("""`([^`]*)`"""), "$1")
            .replace("**", "")
            .replace("__", "")
            .replace("~~", "")
            .trim()
    }
}
