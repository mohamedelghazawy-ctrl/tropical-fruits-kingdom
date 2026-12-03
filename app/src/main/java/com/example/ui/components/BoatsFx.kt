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
import androidx.compose.ui.graphics.Path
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
                drawBoat(Pt((dock.x + offX), dock.y + offY + bob), -90f + sin(ft * 1.1f + i) * 3f, u, 0f, ft)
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
                drawBoat(Pt(bx + offX, by + offY + sin(ft * 2f + i) * 1.5f), ang, u, speed, ft)
            }
        }
    }
}

private fun DrawScope.drawBoat(at: Pt, angleDeg: Float, u: Float, speed: Float, ft: Float) {
    val k = 1.9f * u
    // مياه حول المركب: حلقة رغوة خفيفة
    drawCircle(Color.White.copy(alpha = 0.10f), radius = 30f * k, center = Offset(at.x * u, at.y * u))
    withTransform({
        translate(at.x * u, at.y * u)
        rotate(angleDeg, Offset.Zero)
        scale(k, k, Offset.Zero)
    }) {
        // أثر الموج خلف المركب
        if (speed > 0.05f) {
            val a = 0.40f * speed
            for (s in listOf(-1f, 1f)) {
                drawLine(Color.White.copy(alpha = a), Offset(-24f, 6f * s), Offset(-24f - 70f * speed, 20f * s), strokeWidth = 3.2f, cap = StrokeCap.Round)
                drawLine(Color.White.copy(alpha = a * 0.6f), Offset(-24f, 4f * s), Offset(-24f - 46f * speed, 11f * s), strokeWidth = 2.2f, cap = StrokeCap.Round)
            }
            drawCircle(Color.White.copy(alpha = a), radius = 6f + 3f * sin(ft * 9f), center = Offset(28f, 0f))
        }
        // ظل
        val hull = Path().apply {
            moveTo(28f, 0f); cubicTo(16f, -10f, -10f, -11f, -24f, -8f)
            lineTo(-24f, 8f); cubicTo(-10f, 11f, 16f, 10f, 28f, 0f); close()
        }
        withTransform({ translate(3f, 4f) }) { drawPath(hull, Color(0x55062A3A)) }
        // الهيكل وسطح المركب
        drawPath(hull, Color(0xFF8D5524))
        drawPath(hull, Color(0xFFFFB703), style = Stroke(width = 1.6f))
        val deck = Path().apply {
            moveTo(22f, 0f); cubicTo(12f, -6.5f, -8f, -7f, -20f, -5f)
            lineTo(-20f, 5f); cubicTo(-8f, 7f, 12f, 6.5f, 22f, 0f); close()
        }
        drawPath(deck, Color(0xFFD9A066))
        // الشراع (من الأعلى) وسارية
        val sail = Path().apply {
            moveTo(-14f, 0f); quadraticTo(0f, -22f, 16f, -3f); quadraticTo(2f, -6f, -14f, 0f); close()
        }
        drawPath(sail, Color(0xFFFDFDFD))
        drawPath(sail, Color(0xFFE63946), style = Stroke(width = 1.4f))
        drawCircle(Color(0xFF4A2B12), radius = 2.6f, center = Offset(2f, 0f))
        // راية صغيرة تهتز
        drawLine(Color(0xFFE63946), Offset(2f, 0f), Offset(-6f, 3f + sin(ft * 6f) * 1.5f), strokeWidth = 1.8f, cap = StrokeCap.Round)
    }
}
