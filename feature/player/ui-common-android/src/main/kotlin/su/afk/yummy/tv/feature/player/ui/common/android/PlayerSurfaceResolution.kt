package su.afk.yummy.tv.feature.player.ui.common.android

import android.view.SurfaceView
import android.view.View
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import su.afk.yummy.tv.feature.player.ui.common.android.utils.upscaledTo

/**
 * Плеер для `ContentFrame`, у поверхности которого буфер увеличен до [bounds] с сохранением пропорций.
 *
 * Интерфейс 4K-телевизоров обычно рисуется в 1080p, и буфер `SurfaceView` получает размер вью: увеличенный до 4K
 * кадр GL-конвейер сжал бы обратно. `null` — размер буфера по вью, как обычно.
 */
@OptIn(UnstableApi::class)
@Composable
fun rememberSurfaceResolutionPlayer(player: Player, bounds: Size?): Player {
    val trackingPlayer = remember(player) { SurfaceTrackingPlayer(player) }
    val surfaceView = trackingPlayer.surfaceView
    DisposableEffect(surfaceView, bounds) {
        if (surfaceView == null || bounds == null) return@DisposableEffect onDispose {}
        val applySize = Runnable {
            if (surfaceView.width > 0 && surfaceView.height > 0) {
                val size = Size(surfaceView.width, surfaceView.height).upscaledTo(bounds)
                surfaceView.holder.setFixedSize(size.width, size.height)
            }
        }
        // setFixedSize запрашивает новую раскладку, поэтому изнутри текущей его вызывать нельзя.
        val listener = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> surfaceView.post(applySize) }
        surfaceView.addOnLayoutChangeListener(listener)
        applySize.run()
        onDispose {
            surfaceView.removeOnLayoutChangeListener(listener)
            surfaceView.removeCallbacks(applySize)
            surfaceView.holder.setSizeFromLayout()
        }
    }
    return trackingPlayer
}

/** Запоминает `SurfaceView`, который создал `ContentFrame`: сам он его наружу не отдаёт. */
@OptIn(UnstableApi::class)
private class SurfaceTrackingPlayer(player: Player) : ForwardingPlayer(player) {
    var surfaceView: SurfaceView? by mutableStateOf(null)
        private set

    override fun setVideoSurfaceView(surfaceView: SurfaceView?) {
        this.surfaceView = surfaceView
        super.setVideoSurfaceView(surfaceView)
    }

    override fun clearVideoSurfaceView(surfaceView: SurfaceView?) {
        if (surfaceView === this.surfaceView) this.surfaceView = null
        super.clearVideoSurfaceView(surfaceView)
    }
}
