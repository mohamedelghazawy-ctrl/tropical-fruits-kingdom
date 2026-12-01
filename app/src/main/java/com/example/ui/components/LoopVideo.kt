package com.example.ui.components

import android.content.Context
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import android.view.View
import androidx.annotation.RawRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView

private const val VIDEO_PX_W = 720f
private const val VIDEO_PX_H = 1280f

/**
 * TextureView بحجم الشاشة يشغّل فيديو raw صامتاً بتكرار دائم.
 * التحريك والتكبير يتمّان بمصفوفة TextureView.setTransform (الأسلوب الموثّق للتكبير والتحريك)،
 * لا بتحويلات Compose، فيتطابق الفيديو مع عالم الجزيرة دائماً.
 */
private class WorldVideoView(
    context: Context,
    @RawRes private val resId: Int,
    private val onFirstFrame: () -> Unit
) : TextureView(context), TextureView.SurfaceTextureListener {

    private var player: MediaPlayer? = null
    private var surface: Surface? = null

    // آخر مَعاملات مطبَّقة، لإعادة تطبيقها عند تغيّر حجم العرض
    private var lastScale = 1f
    private var lastPanX = 0f
    private var lastPanY = 0f
    private var density = 1f
    private var videoK = 1f
    private var originX = 0f
    private var originY = 0f

    init {
        surfaceTextureListener = this
        isOpaque = false
        isClickable = false
        isFocusable = false
    }

    fun configure(density: Float, videoK: Float, originX: Float, originY: Float) {
        this.density = density
        this.videoK = videoK
        this.originX = originX
        this.originY = originY
        applyTransform()
    }

    fun update(scale: Float, panX: Float, panY: Float) {
        lastScale = scale
        lastPanX = panX
        lastPanY = panY
        applyTransform()
    }

    /**
     * المحتوى الأصلي = الفيديو ممدّداً على حجم العرض (vw × vh).
     * بكسل الفيديو (u,v) يقع عند (u*vw/720, v*vh/1280)، ونريده عند:
     *   pan + scale*density*(videoK*u + originX, videoK*v + originY)
     */
    private fun applyTransform() {
        val vw = width.toFloat()
        val vh = height.toFloat()
        if (vw <= 0f || vh <= 0f) return
        val k = lastScale * density * videoK
        val m = Matrix()
        m.setScale(k * VIDEO_PX_W / vw, k * VIDEO_PX_H / vh)
        m.postTranslate(
            lastPanX + lastScale * density * originX,
            lastPanY + lastScale * density * originY
        )
        setTransform(m)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        applyTransform()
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
            // تبقى خلفية الشاشة (لون البحر) ظاهرة
        }
        applyTransform()
    }

    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {
        applyTransform()
    }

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
 * طبقة فيديو تملأ الشاشة وتتبع تحريك/تكبير العالم.
 * scale/pan تُقرآن خارج التركيب (snapshotFlow) فلا تُعاد تركيبة الشاشة مع كل حركة إصبع.
 */
@Composable
fun WorldVideoLayer(
    @RawRes resId: Int,
    scale: () -> Float,
    pan: () -> Offset,
    density: Float,
    videoK: Float,
    originX: Float,
    originY: Float,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val viewState = remember { mutableStateOf<WorldVideoView?>(null) }

    AndroidView(
        factory = { ctx ->
            WorldVideoView(ctx, resId) {}.also {
                it.configure(density, videoK, originX, originY)
                it.update(scale(), pan().x, pan().y)
                viewState.value = it
            }
        },
        onRelease = { (it as? WorldVideoView)?.release() },
        modifier = modifier.fillMaxSize()
    )

    LaunchedEffect(viewState.value) {
        val v = viewState.value ?: return@LaunchedEffect
        snapshotFlow { Triple(scale(), pan().x, pan().y) }.collect { (s, x, y) ->
            v.update(s, x, y)
        }
    }
}
