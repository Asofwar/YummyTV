package su.afk.yummy.tv.feature.player.ui.common.android.utils

import android.app.ActivityManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.view.Display
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import su.afk.yummy.tv.feature.player.ui.common.android.model.PlayerDiagnosticsInfo
import java.util.Locale

private const val BYTES_IN_MB = 1024L * 1024L

/** Собирает снимок диагностики по плееру и системе. Вызывать с main-потока. */
@OptIn(UnstableApi::class)
fun Player.buildDiagnosticsInfo(
    context: Context,
    droppedFrames: Int,
    bandwidthBps: Long,
    sourceSize: VideoSize,
): PlayerDiagnosticsInfo {
    val memory = ActivityManager.MemoryInfo().also {
        (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.getMemoryInfo(it)
    }
    val videoFormat = currentTracks.groups
        .firstOrNull { it.type == C.TRACK_TYPE_VIDEO && it.isSelected }
        ?.let { group -> (0 until group.length).firstOrNull { group.isTrackSelected(it) }?.let(group::getTrackFormat) }
    val display = (context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager)?.getDisplay(Display.DEFAULT_DISPLAY)
    val displayMode = display?.mode
    val maxDisplayMode = display?.supportedModes?.maxByOrNull { it.physicalWidth * it.physicalHeight }
    return PlayerDiagnosticsInfo(
        playbackState = playbackState,
        playWhenReady = playWhenReady,
        bufferedAheadMs = (bufferedPosition - currentPosition).coerceAtLeast(0L),
        totalBufferedMs = totalBufferedDuration,
        videoWidth = videoSize.width.takeIf { it > 0 } ?: videoFormat?.width?.takeIf { it > 0 } ?: 0,
        videoHeight = videoSize.height.takeIf { it > 0 } ?: videoFormat?.height?.takeIf { it > 0 } ?: 0,
        sourceWidth = sourceSize.width,
        sourceHeight = sourceSize.height,
        surfaceWidth = surfaceSize.width,
        surfaceHeight = surfaceSize.height,
        displayWidth = displayMode?.physicalWidth ?: 0,
        displayHeight = displayMode?.physicalHeight ?: 0,
        maxDisplayWidth = maxDisplayMode?.physicalWidth ?: 0,
        maxDisplayHeight = maxDisplayMode?.physicalHeight ?: 0,
        videoBitrate = videoFormat?.bitrate?.takeIf { it > 0 } ?: 0,
        videoCodec = videoFormat?.sampleMimeType,
        droppedFrames = droppedFrames,
        bandwidthBps = bandwidthBps,
        freeRamMb = memory.availMem / BYTES_IN_MB,
        totalRamMb = memory.totalMem / BYTES_IN_MB,
        network = context.networkKind(),
    )
}

private fun Context.networkKind(): String {
    val manager = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return "?"
    val caps = manager.getNetworkCapabilities(manager.activeNetwork) ?: return "none"
    return when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
        else -> "other"
    }
}

fun playbackStateName(state: Int): String = when (state) {
    Player.STATE_IDLE -> "IDLE"
    Player.STATE_BUFFERING -> "BUFFERING"
    Player.STATE_READY -> "READY"
    Player.STATE_ENDED -> "ENDED"
    else -> "?"
}

fun Long.toSecondsText(): String = String.format(Locale.US, "%.1f", this / 1000f)

fun Long.toMbpsText(): String =
    if (this <= 0L) "–" else String.format(Locale.US, "%.1f", this / 1_000_000f)

fun Int.toMbpsText(): String = toLong().toMbpsText()
