package su.afk.yummy.tv.feature.player.ui.common.android.service

import android.content.Context
import android.opengl.GLES20
import androidx.annotation.OptIn
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import su.afk.yummy.tv.feature.player.ui.common.android.utils.supportsTextureGather
import su.afk.yummy.tv.feature.player.ui.common.android.utils.upscaledTo

/**
 * Увеличивает кадр до [bounds] за один проход Snapdragon GSR 1 (Qualcomm, BSD-3-Clause): ланцош по 12 выборкам
 * только на контурах, на ровных местах — обычная билинейная выборка. Если кадр уже не меньше рамки, размер
 * сохраняется, и шейдер лишь слегка усиливает контуры.
 *
 * На OpenGL ES 3.1+ выборки берутся через `textureGather`, на 3.0 — по одной. На GLES2 программа не соберётся,
 * и сервис плеера отключит режим сам.
 */
@OptIn(UnstableApi::class)
internal class SgsrUpscaleGlEffect(private val bounds: Size) : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram =
        SgsrUpscaleShaderProgram(context, useHdr, bounds)
}

@OptIn(UnstableApi::class)
private class SgsrUpscaleShaderProgram(
    context: Context,
    useHdr: Boolean,
    private val bounds: Size,
) : BaseGlShaderProgram(useHdr, TEXTURE_POOL_CAPACITY) {
    private val program: GlProgram = try {
        val gather = GLES20.glGetString(GLES20.GL_VERSION).supportsTextureGather()
        val version = if (gather) "#version 310 es\n" else "#version 300 es\n"
        val define = if (gather) "#define USE_TEXTURE_GATHER\n" else ""
        GlProgram(
            version + context.readShader(VERTEX_SHADER),
            version + define + context.readShader(FRAGMENT_SHADER),
        ).apply {
            setBufferAttribute(
                "aFramePosition",
                GlUtil.getNormalizedCoordinateBounds(),
                GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE,
            )
        }
    } catch (e: GlUtil.GlException) {
        throw VideoFrameProcessingException(e)
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        program.setFloatsUniform("uInputSize", floatArrayOf(inputWidth.toFloat(), inputHeight.toFloat()))
        return Size(inputWidth, inputHeight).upscaledTo(bounds)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        try {
            program.use()
            program.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            program.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GlUtil.checkGlError()
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e, presentationTimeUs)
        }
    }

    override fun release() {
        super.release()
        try {
            program.delete()
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e)
        }
    }

    private companion object {
        const val TEXTURE_POOL_CAPACITY = 1
        const val VERTEX_SHADER = "sgsr_upscale.vert"
        const val FRAGMENT_SHADER = "sgsr_upscale.frag"

        fun Context.readShader(name: String): String =
            assets.open("video-enhancement/$name").bufferedReader().use { it.readText() }
    }
}
