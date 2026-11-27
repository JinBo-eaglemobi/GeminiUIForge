package com.uiforge.service.atlas

import com.uiforge.model.export.AtlasMetadataFormat
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.Surface
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * [AtlasPackerService] 单元测试：验证单坐标配置多图（默认）与一图一配置双模式输出契约。
 */
class AtlasPackerServiceTest {

    private fun createDummyPng(width: Int, height: Int): ByteArray {
        val surface = Surface.makeRasterN32Premul(width, height)
        try {
            surface.canvas.clear(0xFF336699.toInt())
            surface.makeImageSnapshot().use { img ->
                val data = img.encodeToData(EncodedImageFormat.PNG) ?: error("编码测试 PNG 失败")
                data.use { return it.bytes }
            }
        } finally {
            surface.close()
        }
    }

    @Test
    fun `test singleMetadata true with JSON outputs one shared atlas json and multiple pngs`() {
        val inputs = listOf(
            AtlasSpriteInput("a.png", createDummyPng(600, 600)),
            AtlasSpriteInput("b.png", createDummyPng(600, 600)),
            AtlasSpriteInput("c.png", createDummyPng(600, 600))
        )

        val result = AtlasPackerService.packBundle(
            inputs = inputs,
            maxSize = 1024,
            padding = 0,
            powerOfTwo = false,
            metadataFormat = AtlasMetadataFormat.JSON,
            singleMetadata = true
        )

        assertTrue(result.pages.size >= 2, "超出 1024px 上限时应自动拆分为至少 2 张图集图片")
        assertEquals("atlas.json", result.sharedMetaFileName)
        val sharedJson = result.sharedMetaContent
        assertNotNull(sharedJson)
        assertTrue(sharedJson.contains("\"textures\""))
        assertTrue(sharedJson.contains("\"atlas_0.png\""))
        assertTrue(sharedJson.contains("\"atlas_1.png\""))
        assertTrue(sharedJson.contains("\"a.png\""))
        assertTrue(sharedJson.contains("\"c.png\""))
        result.pages.forEach { page ->
            val decoded = Image.makeFromEncoded(page.pngBytes)
            assertEquals(page.width, decoded.width)
            assertEquals(page.height, decoded.height)
            decoded.close()
        }
    }

    @Test
    fun `test singleMetadata true with LIBGDX_ATLAS outputs one shared atlas file`() {
        val inputs = listOf(
            AtlasSpriteInput("btn_ok.png", createDummyPng(600, 600)),
            AtlasSpriteInput("btn_cancel.png", createDummyPng(600, 600))
        )

        val result = AtlasPackerService.packBundle(
            inputs = inputs,
            maxSize = 1024,
            padding = 0,
            powerOfTwo = false,
            metadataFormat = AtlasMetadataFormat.LIBGDX_ATLAS,
            singleMetadata = true
        )

        assertEquals(2, result.pages.size)
        assertEquals("atlas.atlas", result.sharedMetaFileName)
        val sharedAtlas = result.sharedMetaContent
        assertNotNull(sharedAtlas)
        assertTrue(sharedAtlas.contains("atlas_0.png"))
        assertTrue(sharedAtlas.contains("atlas_1.png"))
        assertTrue(sharedAtlas.contains("btn_ok"))
        assertTrue(sharedAtlas.contains("btn_cancel"))
    }

    @Test
    fun `test singleMetadata false outputs one metadata file per atlas image`() {
        val inputs = listOf(
            AtlasSpriteInput("icon1.png", createDummyPng(600, 600)),
            AtlasSpriteInput("icon2.png", createDummyPng(600, 600))
        )

        val result = AtlasPackerService.packBundle(
            inputs = inputs,
            maxSize = 1024,
            padding = 0,
            powerOfTwo = false,
            metadataFormat = AtlasMetadataFormat.JSON,
            singleMetadata = false
        )

        assertEquals(2, result.pages.size)
        assertNull(result.sharedMetaFileName)
        assertNull(result.sharedMetaContent)
        assertEquals("atlas_0.json", result.pages[0].metaFileName)
        assertEquals("atlas_1.json", result.pages[1].metaFileName)
        assertTrue(result.pages[0].metaContent.contains("\"atlas_0.png\""))
        assertTrue(result.pages[1].metaContent.contains("\"atlas_1.png\""))
    }
}
