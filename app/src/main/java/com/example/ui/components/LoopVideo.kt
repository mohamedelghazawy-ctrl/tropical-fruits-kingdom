package com.example.ui.components

import android.content.Context
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import android.view.View
import androidx.annotation.RawRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.viewinterop.AndroidView

/** TextureView يشغّل فيديو raw صامتاً بتكرار دائم، ويتوقف عندما تختفي النافذة. */
private class LoopTextureView(
    context: Context,
    @RawRes private val resId: Int,
    private val onFirstFrame: () -> Unit
) : TextureView(context), TextureView.SurfaceTextureListener {

    private var player: MediaPlayer? = null
    private var surface: Surface? = null

    init {
        surfaceTextureListener = this
        isOpaque = true
    }

    override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
        try {
            val s = Surface(st)
            surface = s
            val mp = MediaPlayer()
            context.resources.openRawResourceFd(resId).use { afd ->
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            mp.setSurface(s)
            mp.isLooping = true
            mp.setVolume(0f, 0f)
            mp.setOnPreparedListener { if (windowVisibility == View.VISIBLE) it.start() }
            mp.setOnInfoListener { _, what, _ ->
                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) onFirstFrame()
                true
            }
            mp.setOnErrorListener { _, _, _ -> true }
            mp.prepareAsync()
            player = mp
        } catch (e: Exception) {
            // يبقى الرسم الثابت الظاهر أسفل الفيديو
        }
    }

    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {}

    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
        release()
        return true
    }

    override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        try {
            val mp = player ?: return
            if (visibility == View.VISIBLE) {
                if (!mp.isPlaying) mp.start()
            } else if (mp.isPlaying) {
                mp.pause()
            }
        } catch (e: Exception) {
        }
    }

    fun release() {
        try {
            player?.release()
        } catch (e: Exception) {
        }
        player = null
        try {
            surface?.release()
        } catch (e: Exception) {
        }
        surface = null
    }
}

/**
 * فيديو بحر يملأ منطقة (worldW × worldH) كخلفية.
 * يُنشأ TextureView بحجم صغير (videoW × videoH) ثم يُكبَّر بالرسم، كي لا تُنشأ طبقة عملاقة بحجم العالم.
 */
@Composable
fun LoopingVideoBackdrop(
    @RawRes resId: Int,
    worldW: Dp,
    worldH: Dp,
    videoW: Dp,
    videoH: Dp,
    modifier: Modifier = Modifier
) {
    val ready = remember { mutableStateOf(false) }
    val alpha = animateFloatAsState(if (ready.value) 1f else 0f, tween(700), label = "videoFade")
    val context = LocalContext.current
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopStart) {
        AndroidView(
            factory = { LoopTextureView(context, resId) { ready.value = true } },
            onRelease = { (it as? LoopTextureView)?.release() },
            modifier = Modifier
                .requiredSize(videoW, videoH)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = worldW.toPx() / videoW.toPx()
                    scaleY = worldH.toPx() / videoH.toPx()
                    this.alpha = alpha.value
                }
        )
    }
}
