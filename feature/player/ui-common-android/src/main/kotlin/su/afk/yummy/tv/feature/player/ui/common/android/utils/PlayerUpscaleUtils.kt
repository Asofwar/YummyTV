package su.afk.yummy.tv.feature.player.ui.common.android.utils

import androidx.annotation.OptIn
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import su.afk.yummy.tv.core.model.settings.VideoEnhancementMode
import kotlin.math.min
import kotlin.math.roundToInt

private val glesVersionRegex = Regex("""OpenGL ES (\d+)\.(\d+)""")

/** Рамка, до которой режим увеличивает кадр; `null` — режим разрешение не меняет. */
@OptIn(UnstableApi::class)
fun VideoEnhancementMode.upscaleBounds(): Size? = when (this) {
    VideoEnhancementMode.UPSCALE_FHD -> Size(1920, 1080)
    VideoEnhancementMode.UPSCALE_UHD -> Size(3840, 2160)
    VideoEnhancementMode.OFF, VideoEnhancementMode.SHARPEN, VideoEnhancementMode.QUALITY -> null
}

/** Наибольший размер с пропорциями исходного внутри [bounds], стороны чётные; уменьшать не умеет — вернёт исходный. */
@OptIn(UnstableApi::class)
internal fun Size.upscaledTo(bounds: Size): Size {
    if (width <= 0 || height <= 0) return this
    val scale = min(bounds.width.toFloat() / width, bounds.height.toFloat() / height)
    if (scale <= 1f) return this
    return Size((width * scale / 2f).roundToInt() * 2, (height * scale / 2f).roundToInt() * 2)
}

/** Есть ли `textureGather` (OpenGL ES 3.1+) по строке `GL_VERSION`. */
internal fun String?.supportsTextureGather(): Boolean {
    val (major, minor) = this?.let { glesVersionRegex.find(it) }?.destructured ?: return false
    return major.toInt() > 3 || (major.toInt() == 3 && minor.toInt() >= 1)
}
