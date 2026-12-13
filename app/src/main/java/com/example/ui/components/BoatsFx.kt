package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * مراكب المرفأ على البحر. الإحداثيات بوحدات "عالم الجزيرة" (1400×1875) مُزاحة بـ (offX, offY) لتصبح بإحداثيات النافذة.
 * - مركب في الرحلة: يبحر من الرصيف إلى وجهة بعيدة ثم يدور ويعود؛ التقدّم = نسبة الوقت المنقضي من مدة الرحلة.
 * - مركب جاهز: يقف عند رصيف الشاطئ ويتمايل مع الموج.
 */
private data class Pt(val x: Float, val y: Float)

private val DESTS = listOf(Pt(-90f, 2050f), Pt(560f, 2330f), Pt(1180f, 2220f), Pt(1290f, 1950f), Pt(-110f, 1250f))

@Composable
fun IslandBoatsFx(count: Int, boatEnd: (Int) -> Long, tripMs: () -> Long, offX: Float, offY: Float) {
    val ship = ImageBitmap.imageResource(com.example.R.drawable.fm_ship)
    val frame = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) withFrameMillis { frame.longValue = it } }
    Canvas(Modifier.fillMaxSize()) {
        val ft = frame.longValue / 1000f   // قراءة الحالة هنا تعيد الرسم كل إطار
        val u = 1.dp.toPx()
        val now = System.currentTimeMillis()
        val total = tripMs().coerceAtLeast(1L).toFloat()
        for (i in 0 until count) {
            val end = boatEnd(i)
            val dock = Pt(250f + 80f * (i % 4), 1735f + 22f * (i / 4))
            if (end < 0L) {
                // راسي عند الرصيف: تمايل خفيف
                val bob = sin(ft * 1.6f + i) * 2.5f
                drawBoat(ship, Pt((dock.x + offX), dock.y + offY + bob), -90f + sin(ft * 1.1f + i) * 3f, u, 0f, ft)
            } else {
                val p = (1f - (end - now) / total).coerceIn(0f, 1f)
                val f = DESTS[i % DESTS.size]
                val mx = (dock.x + f.x) / 2f; val my = (dock.y + f.y) / 2f
                // نقطة تحكم منحنية جانبية ليبدو المسار طبيعيًا
                val dx = f.x - dock.x; val dy = f.y - dock.y
                val c = Pt(mx - dy * 0.35f, my + dx * 0.35f)
                val t = 0.5f - 0.5f * cos((2.0 * PI).toFloat() * p)  // 0→1→0 بسرعة صفر عند الطرفين
                val omt = 1f - t
                val bx = omt * omt * dock.x + 2 * omt * t * c.x + t * t * f.x
                val by = omt * omt * dock.y + 2 * omt * t * c.y + t * t * f.y
                val tx = 2 * omt * (c.x - dock.x) + 2 * t * (f.x - c.x)
                val ty = 2 * omt * (c.y - dock.y) + 2 * t * (f.y - c.y)
                var ang = (atan2(ty, tx) * 180f / PI.toFloat())
                // عند العودة: الاتجاه معكوس، مع دوران سلس عند نقطة الاستدارة
                val turn = ((p - 0.42f) / 0.16f).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
                ang += 180f * turn
                val speed = abs(sin((2.0 * PI).toFloat() * p))
                drawBoat(ship, Pt(bx + offX, by + offY + sin(ft * 2f + i) * 1.5f), ang, u, speed, ft)
            }
        }
    }
}

private fun DrawScope.drawBoat(img: ImageBitmap, at: Pt, angleDeg: Float, u: Float, speed: Float, ft: Float) {
    // صورة السفينة تواجه اليسار؛ تنعكس أفقيًا عندما يتجه المركب يمينًا
    val rad = angleDeg * PI.toFloat() / 180f
    val flip = cos(rad) > 0.05f
    val w = 200f * u
    val h = w * img.height / img.width.toFloat()
    val cx = at.x * u; val cy = at.y * u
    val tilt = sin(ft * 1.7f) * 2.5f
    // ظل على الماء
    drawOval(Color(0x55062A3A), topLeft = Offset(cx - w * 0.42f, cy + h * 0.18f), size = androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.18f))
    // أثر الموج خلف المؤخرة (أفقي)
    if (speed > 0.05f) {
        val a = 0.45f * speed
        val dir = if (flip) -1f else 1f            // المؤخرة عكس اتجاه الحركة
        val sx = cx + dir * w * 0.36f; val sy = cy + h * 0.22f
        for (k in 0..2) {
            val y = sy + (k - 1) * 9f * u
            drawLine(Color.White.copy(alpha = a * (1f - 0.25f * k)), Offset(sx, y), Offset(sx + dir * (50f + 70f * speed) * u, y), strokeWidth = 3.2f * u, cap = StrokeCap.Round)
        }
    }
    withTransform({
        translate(cx, cy)
        rotate(tilt, Offset.Zero)
        if (flip) scale(-1f, 1f, Offset.Zero)
    }) {
        drawImage(
            image = img,
            dstOffset = androidx.compose.ui.unit.IntOffset((-w / 2f).toInt(), (-h * 0.62f).toInt()),
            dstSize = androidx.compose.ui.unit.IntSize(w.toInt(), h.toInt()),
            filterQuality = androidx.compose.ui.graphics.FilterQuality.High
        )
    }
}
