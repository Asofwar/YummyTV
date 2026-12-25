package su.afk.yummy.tv.feature.player.ui.common.android.utils

import android.view.Display
import androidx.annotation.OptIn
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import su.afk.yummy.tv.core.testing.BaseUnitTest

@OptIn(UnstableApi::class)
class PlayerDisplayModeUtilsTest : BaseUnitTest() {
    private val uhd = Size(3840, 2160)
    private val fhd60 = mode(1920, 1080, 60f)
    private val uhd24 = mode(3840, 2160, 24f)
    private val uhd60 = mode(3840, 2160, 59.94f)
    private val dci60 = mode(4096, 2160, 60f)

    @Test
    fun `smallest fitting mode with the closest refresh rate is chosen`() {
        assertSame(uhd60, listOf(fhd60, dci60, uhd24, uhd60).modeFor(uhd, fhd60))
    }

    @Test
    fun `nothing is requested without a fitting mode`() {
        assertNull(listOf(fhd60).modeFor(uhd, fhd60))
    }

    @Test
    fun `current mode that already fits is kept`() {
        assertNull(listOf(fhd60, uhd24, uhd60).modeFor(uhd, uhd24))
    }

    private fun mode(width: Int, height: Int, rate: Float) = mockk<Display.Mode> {
        every { physicalWidth } returns width
        every { physicalHeight } returns height
        every { refreshRate } returns rate
    }
}
