package su.afk.yummy.tv.feature.player.ui.common.android.utils

import android.view.Display
import androidx.annotation.OptIn
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import kotlin.math.abs

/**
 * Наименьший режим экрана, вмещающий [bounds], с частотой, ближайшей к [current]; `null` — такого режима нет или
 * он уже включён.
 */
@OptIn(UnstableApi::class)
internal fun List<Display.Mode>.modeFor(bounds: Size, current: Display.Mode): Display.Mode? {
    if (current.fits(bounds)) return null
    return filter { it.fits(bounds) }
        .minWithOrNull(compareBy({ it.physicalWidth * it.physicalHeight }, { abs(it.refreshRate - current.refreshRate) }))
}

@OptIn(UnstableApi::class)
private fun Display.Mode.fits(bounds: Size): Boolean = physicalWidth >= bounds.width && physicalHeight >= bounds.height
