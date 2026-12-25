package su.afk.yummy.tv.feature.player.ui.common.android

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.Window
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import su.afk.yummy.tv.feature.player.ui.common.android.utils.modeFor

/**
 * Просит у системы режим экрана не меньше [bounds], пока плеер открыт. В режиме 1080p композитор сжал бы
 * 4K-поверхность обратно. Если такого режима у экрана нет, ничего не меняется. `null` — режим не трогаем.
 */
@OptIn(UnstableApi::class)
@Composable
fun PlayerDisplayModeEffect(bounds: Size?) {
    val view = LocalView.current
    DisposableEffect(view, bounds) {
        val window = view.context.findActivity()?.window
        val display = view.display
        val mode = if (bounds == null || display == null) null else display.supportedModes.asList().modeFor(bounds, display.mode)
        if (window == null || mode == null) return@DisposableEffect onDispose {}
        val previous = window.attributes.preferredDisplayModeId
        window.setDisplayMode(mode.modeId)
        onDispose { window.setDisplayMode(previous) }
    }
}

private fun Window.setDisplayMode(id: Int) {
    attributes = attributes.apply { preferredDisplayModeId = id }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
