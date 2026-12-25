package su.afk.yummy.tv.feature.player.ui.common.android.utils

import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.util.UnstableApi
import su.afk.yummy.tv.core.model.settings.VideoEnhancementMode
import su.afk.yummy.tv.feature.player.ui.common.android.service.Anime4kRestoreGlEffect
import su.afk.yummy.tv.feature.player.ui.common.android.service.DeblurDogGlEffect
import su.afk.yummy.tv.feature.player.ui.common.android.service.SgsrUpscaleGlEffect

/**
 * Эффекты режима улучшения видео; для [VideoEnhancementMode.OFF] — пусто. «Резкость» и «Апскейл» работают на
 * исходном разрешении кадра, до размера экрана его растягивает аппаратный скейлер вывода. Разрешение поднимают только
 * режимы UPSCALE_*. Бикубик на 4K-кадре (16 выборок на пиксель) GPU ТВ-приставок не тянули, картинка отставала от
 * звука, поэтому здесь однопроходный SGSR с полным фильтром только на контурах.
 */
@OptIn(UnstableApi::class)
internal fun VideoEnhancementMode.videoEffects(): List<Effect> = when (this) {
    VideoEnhancementMode.OFF -> emptyList()
    VideoEnhancementMode.SHARPEN -> listOf(DeblurDogGlEffect())
    VideoEnhancementMode.QUALITY -> listOf(Anime4kRestoreGlEffect())
    VideoEnhancementMode.UPSCALE_FHD, VideoEnhancementMode.UPSCALE_UHD -> listOfNotNull(upscaleBounds()?.let(::SgsrUpscaleGlEffect))
}
