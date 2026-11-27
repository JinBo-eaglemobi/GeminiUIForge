package com.uiforge.service.atlas

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * [MaxRectsBinPacker] 跨平台二维矩形装箱算法单元测试。
 */
class MaxRectsBinPackerTest {

    @Test
    fun `empty input returns empty pages`() {
        val pages = MaxRectsBinPacker.pack(emptyList())
        assertTrue(pages.isEmpty())
    }

    @Test
    fun `npot mode computes tight bounding box without overlaps`() {
        val items = listOf(
            AtlasSizeItem("a", 100, 60),
            AtlasSizeItem("b", 80, 120),
            AtlasSizeItem("c", 50, 50),
            AtlasSizeItem("d", 140, 40)
        )
        val pages = MaxRectsBinPacker.pack(
            items = items,
            maxWidth = 512,
            maxHeight = 512,
            padding = 2,
            powerOfTwo = false
        )
        assertEquals(1, pages.size)
        val page = pages.first()
        assertEquals(items.size, page.frames.size)
        // 验证紧凑 NPOT 尺寸小于上限，且不强制为 2 的幂次方
        assertTrue(page.width <= 512 && page.height <= 512)
        assertNoOverlaps(page.frames, padding = 2)
    }

    @Test
    fun `pot mode rounds dimensions up to power of two`() {
        val items = listOf(
            AtlasSizeItem("a", 100, 100),
            AtlasSizeItem("b", 100, 100)
        )
        val pages = MaxRectsBinPacker.pack(
            items = items,
            maxWidth = 512,
            maxHeight = 512,
            padding = 2,
            powerOfTwo = true
        )
        assertEquals(1, pages.size)
        val page = pages.first()
        assertTrue(isPowerOfTwo(page.width))
        assertTrue(isPowerOfTwo(page.height))
    }

    @Test
    fun `splits into multiple pages when exceeding max dimensions`() {
        val items = (1..5).map { idx -> AtlasSizeItem("sprite_$idx", 128, 128) }
        val pages = MaxRectsBinPacker.pack(
            items = items,
            maxWidth = 256,
            maxHeight = 256,
            padding = 4,
            powerOfTwo = false
        )
        // 带 4px padding 时 256x256 最多容纳 1~2 个 128x128，必然分页
        assertTrue(pages.size > 1)
        assertEquals(items.size, pages.sumOf { it.frames.size })
        pages.forEach { assertNoOverlaps(it.frames, padding = 4) }
    }

    @Test
    fun `single atlas mode packs all sprites into one page with zero padding by default`() {
        val items = (1..12).map { idx -> AtlasSizeItem("sprite_$idx", 512, 512) }
        val pages = MaxRectsBinPacker.pack(
            items = items,
            maxWidth = 0,
            maxHeight = 0,
            padding = 0,
            powerOfTwo = false
        )
        assertEquals(1, pages.size)
        val page = pages.first()
        assertEquals(items.size, page.frames.size)
        assertNoOverlaps(page.frames, padding = 0)
    }

    private fun isPowerOfTwo(v: Int): Boolean = v > 0 && (v and (v - 1)) == 0

    private fun assertNoOverlaps(frames: List<AtlasPackedFrame>, padding: Int) {
        for (i in frames.indices) {
            for (j in i + 1 until frames.size) {
                val a = frames[i]
                val b = frames[j]
                val separatedX = (a.x + a.width + padding <= b.x) || (b.x + b.width + padding <= a.x)
                val separatedY = (a.y + a.height + padding <= b.y) || (b.y + b.height + padding <= a.y)
                assertTrue(separatedX || separatedY, "切片 ${a.name} 与 ${b.name} 存在重叠或间距不足")
            }
        }
    }
}
