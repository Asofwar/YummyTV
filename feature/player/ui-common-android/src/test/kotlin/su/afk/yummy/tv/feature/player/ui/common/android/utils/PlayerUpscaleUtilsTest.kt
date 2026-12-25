package su.afk.yummy.tv.feature.player.ui.common.android.utils

import androidx.annotation.OptIn
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import su.afk.yummy.tv.core.model.settings.VideoEnhancementMode
import su.afk.yummy.tv.core.testing.BaseUnitTest

@OptIn(UnstableApi::class)
class PlayerUpscaleUtilsTest : BaseUnitTest() {
    private val fhd = Size(1920, 1080)
    private val uhd = Size(3840, 2160)

    @Test
    fun `widescreen frame fills the bounds`() {
        assertEquals(fhd, Size(1280, 720).upscaledTo(fhd))
        assertEquals(uhd, Size(1920, 1080).upscaledTo(uhd))
    }

    @Test
    fun `aspect ratio is kept for 4 to 3 and wide frames`() {
        assertEquals(Size(1440, 1080), Size(640, 480).upscaledTo(fhd))
        assertEquals(Size(3840, 1608), Size(1920, 804).upscaledTo(uhd))
    }

    @Test
    fun `sides are even`() {
        val size = Size(854, 480).upscaledTo(fhd)
        assertEquals(0, size.width % 2)
        assertEquals(0, size.height % 2)
    }

    @Test
    fun `frame is never downscaled`() {
        assertEquals(uhd, uhd.upscaledTo(fhd))
        assertEquals(fhd, fhd.upscaledTo(fhd))
        assertEquals(Size(0, 0), Size(0, 0).upscaledTo(fhd))
    }

    @Test
    fun `only upscale modes have bounds`() {
        assertEquals(fhd, VideoEnhancementMode.UPSCALE_FHD.upscaleBounds())
        assertEquals(uhd, VideoEnhancementMode.UPSCALE_UHD.upscaleBounds())
        assertNull(VideoEnhancementMode.OFF.upscaleBounds())
        assertNull(VideoEnhancementMode.QUALITY.upscaleBounds())
    }

    @Test
    fun `texture gather needs GLES 3_1`() {
        assertTrue("OpenGL ES 3.2 v1.r32p1".supportsTextureGather())
        assertTrue("OpenGL ES 3.1".supportsTextureGather())
        assertFalse("OpenGL ES 3.0 build 1".supportsTextureGather())
        assertFalse("OpenGL ES 2.0".supportsTextureGather())
        assertFalse((null as String?).supportsTextureGather())
    }
}
