package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * حركة حيّة لجزيرة القصر. كل الإحداثيات بوحدات "عالم الجزيرة" (1400×1875 dp).
 * t تدور من 0 إلى 1 كل 24 ثانية، وكل الحركات مضاعفات صحيحة لها فتتكرر بسلاسة.
 */
private const val LOOP_MS = 24000

@Composable
fun rememberLoopT(): State<Float> {
    val tr = rememberInfiniteTransition(label = "islandFx")
    return tr.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(LOOP_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "islandFxT"
    )
}

private fun tau(v: Float): Float = (2.0 * PI).toFloat() * v

private data class Glint(val x: Float, val y: Float, val phase: Float, val speed: Int, val size: Float)

private val GLINTS: List<Glint> by lazy {
    val rnd = Random(11)
    val out = ArrayList<Glint>()
    while (out.size < 44) {
        val x = rnd.nextFloat() * 1400f
        val y = rnd.nextFloat() * 1875f
        val dx = (x - 700f) / 650f
        val dy = (y - 1020f) / 790f
        if (dx * dx + dy * dy < 1f) continue
        out.add(Glint(x, y, rnd.nextFloat(), 2 + rnd.nextInt(4), 9f + rnd.nextFloat() * 9f))
    }
    out
}

private fun DrawScope.star(c: Offset, r: Float, alpha: Float, color: Color = Color.White) {
    if (alpha <= 0.02f) return
    val w = max(1.5f, r * 0.18f)
    drawLine(color.copy(alpha = alpha), Offset(c.x - r, c.y), Offset(c.x + r, c.y), strokeWidth = w, cap = StrokeCap.Round)
    drawLine(color.copy(alpha = alpha), Offset(c.x, c.y - r), Offset(c.x, c.y + r), strokeWidth = w, cap = StrokeCap.Round)
    drawLine(color.copy(alpha = alpha * 0.6f), Offset(c.x - r * 0.55f, c.y - r * 0.55f), Offset(c.x + r * 0.55f, c.y + r * 0.55f), strokeWidth = w * 0.7f, cap = StrokeCap.Round)
    drawLine(color.copy(alpha = alpha * 0.6f), Offset(c.x - r * 0.55f, c.y + r * 0.55f), Offset(c.x + r * 0.55f, c.y - r * 0.55f), strokeWidth = w * 0.7f, cap = StrokeCap.Round)
}

/** البحر: حلقات رغوة تتسع من الشاطئ ولمعات تتلألأ على الماء. تُرسم فوق الخلفية وتحت المباني. */
@Composable
fun IslandSeaFx() {
    val tState = rememberLoopT()
    Canvas(Modifier.fillMaxSize()) {
        val t = tState.value
        val u = 1.dp.toPx()
        // حلقات الرغوة
        for (i in 0 until 3) {
            val s = (t * 4f + i / 3f) % 1f
            val fadeIn = if (s < 0.12f) s / 0.12f else 1f
            val a = 0.5f * (1f - s) * fadeIn
            val rx = (600f + 95f * s) * u
            val ry = (740f + 105f * s) * u
            drawOval(
                color = Color.White.copy(alpha = a),
                topLeft = Offset(700f * u - rx, 1020f * u - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = (6f * (1f - s) + 1.5f) * u)
            )
        }
        // لمعات الماء
        for (g in GLINTS) {
            val v = sin(tau(t * g.speed + g.phase))
            val a = max(0f, v).pow(5)
            star(Offset(g.x * u, g.y * u), g.size * u, a * 0.9f)
        }
    }
}

/** السماء: فراشات وطيور وبريق القبة والنافورة وظلال سحب. تُرسم فوق المباني ولا تلتقط اللمس. */
@Composable
fun IslandSkyFx() {
    val tState = rememberLoopT()
    Canvas(Modifier.fillMaxSize()) {
        val t = tState.value
        val u = 1.dp.toPx()

        // ظلال السحب
        for (i in 0 until 3) {
            val x = (((t + i / 3f) % 1f) * 2100f - 350f) * u
            val y = (380f + i * 560f) * u
            drawOval(
                color = Color(0xFF0B3C5D).copy(alpha = 0.07f),
                topLeft = Offset(x - 260f * u, y - 120f * u),
                size = Size(520f * u, 240f * u)
            )
        }

        // بريق القبة الذهبية
        star(Offset(680f * u, 168f * u), 26f * u, max(0f, sin(tau(t * 6f))).pow(4), Color(0xFFFFF3B0))
        star(Offset(640f * u, 196f * u), 14f * u, max(0f, sin(tau(t * 6f + 0.4f))).pow(4), Color(0xFFFFF3B0))

        // رذاذ النافورة
        for (i in 0 until 6) {
            val a = max(0f, sin(tau(t * (3 + i % 3) + i * 0.17f))).pow(4)
            val ox = (i - 2.5f) * 14f
            val oy = -26f - (i % 3) * 10f
            star(Offset((683f + ox) * u, (968f + oy) * u), (7f + (i % 2) * 3f) * u, a, Color(0xFFE3F8FF))
        }

        // فراشات
        val bf = listOf(
            Triple(450f to 700f, 0.0f, Color(0xFFFFD60A)),
            Triple(950f to 1300f, 0.33f, Color(0xFFFF8FB8)),
            Triple(520f to 1500f, 0.66f, Color(0xFF7FD6FF))
        )
        for ((c, ph, col) in bf) {
            val x = (c.first + 230f * sin(tau(t + ph))) * u
            val y = (c.second + 110f * sin(tau(t * 2f + ph))) * u
            val flap = abs(sin(tau(t * 60f + ph * 7f)))
            val ww = (4f + 9f * flap) * u
            val hh = 9f * u
            drawOval(col.copy(alpha = 0.95f), Offset(x - ww, y - hh * 0.6f), Size(ww, hh))
            drawOval(col.copy(alpha = 0.95f), Offset(x, y - hh * 0.6f), Size(ww, hh))
            drawLine(Color(0xFF4A2A10), Offset(x, y - hh * 0.5f), Offset(x, y + hh * 0.6f), strokeWidth = 2f * u, cap = StrokeCap.Round)
        }

        // طيور نورس تعبر
        for (i in 0 until 2) {
            val x = (((t * 1f + i * 0.5f) % 1f) * 1750f - 175f) * u
            val y = (160f + i * 980f + 30f * sin(tau(t * 2f + i))) * u
            val flap = sin(tau(t * 40f + i * 0.3f))
            val wing = 20f * u
            val lift = flap * 9f * u
            val p = androidx.compose.ui.graphics.Path().apply {
                moveTo(x - wing, y + lift)
                quadraticTo(x - wing * 0.5f, y - 7f * u, x, y)
                quadraticTo(x + wing * 0.5f, y - 7f * u, x + wing, y + lift)
            }
            drawPath(p, Color.White.copy(alpha = 0.95f), style = Stroke(width = 3.2f * u, cap = StrokeCap.Round))
        }
    }
}

// ───────────────────────── خريطة المراحل ─────────────────────────

/** بحر حيّ لخريطة المراحل: لمعات وموجات صغيرة تنجرف. from/to = المقطع الظاهر بالبكسل. */
fun DrawScope.drawSeaLife(t: Float, from: Float, to: Float) {
    val band = 260.dp.toPx()
    val b0 = kotlin.math.floor(from / band).toInt()
    val b1 = kotlin.math.floor(to / band).toInt()
    for (b in b0..b1) {
        val rnd = Random(b * 7919 + 13)
        repeat(6) {
            val x = rnd.nextFloat() * size.width
            val y = b * band + rnd.nextFloat() * band
            val ph = rnd.nextFloat()
            val sp = 2 + rnd.nextInt(4)
            val r = (5f + rnd.nextFloat() * 5f).dp.toPx()
            val a = max(0f, sin(tau(t * sp + ph))).pow(5)
            star(Offset(x, y), r, a * 0.8f)
        }
        repeat(4) {
            val baseX = rnd.nextFloat()
            val y = b * band + rnd.nextFloat() * band
            val len = (24f + rnd.nextFloat() * 20f).dp.toPx()
            val spd = 1 + rnd.nextInt(2)
            val x = ((baseX + t * spd) % 1f) * (size.width + len) - len
            val p = androidx.compose.ui.graphics.Path().apply {
                moveTo(x, y)
                quadraticTo(x + len * 0.25f, y - 5.dp.toPx(), x + len * 0.5f, y)
                quadraticTo(x + len * 0.75f, y + 5.dp.toPx(), x + len, y)
            }
            drawPath(p, Color.White.copy(alpha = 0.17f), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

/** حركة جزيرة واحدة: رغوة تتسع حولها + لمعات، وبريق خاص حسب النوع (1 أسطورية، 2 حصن، 3 جزيرة الملكة). */
@Composable
fun IslandLiveFx(fxT: State<Float>, seed: Int, unlocked: Boolean, special: Int) {
    Canvas(Modifier.fillMaxSize()) {
        val t = fxT.value
        val w = size.width
        val h = size.height
        val baseA = if (unlocked) 0.5f else 0.2f
        for (i in 0 until 2) {
            val s = (t * 5f + i / 2f + seed * 0.173f) % 1f
            val fadeIn = if (s < 0.15f) s / 0.15f else 1f
            val rx = w * (0.40f + 0.14f * s)
            val ry = h * (0.20f + 0.08f * s)
            drawOval(
                color = Color.White.copy(alpha = baseA * (1f - s) * fadeIn),
                topLeft = Offset(w * 0.5f - rx, h * 0.66f - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = 2.5.dp.toPx() * (1f - s) + 1f)
            )
        }
        if (!unlocked) return@Canvas
        val rnd = Random(seed * 131 + 5)
        val n = if (special == 1) 6 else 3
        for (k in 0 until n) {
            val x = w * (0.25f + 0.5f * rnd.nextFloat())
            val y = h * (0.15f + 0.45f * rnd.nextFloat())
            val ph = rnd.nextFloat()
            val col = if (special == 1) Color(0xFFFFE08A) else Color.White
            val a = max(0f, sin(tau(t * (3 + k % 3) + ph))).pow(4)
            star(Offset(x, y), (if (special == 1) 9f else 6f).dp.toPx(), a * 0.95f, col)
        }
        if (special == 3) {
            val pulse = 0.5f + 0.5f * sin(tau(t * 6f))
            val c = Offset(w * 0.507f, h * 0.21f)
            val r = (44f + 8f * pulse).dp.toPx()
            drawCircle(
                brush = androidx.compose.ui.graphics.Brush.radialGradient(
                    listOf(Color(0xFFFFD166).copy(alpha = 0.55f), Color.Transparent), center = c, radius = r
                ),
                radius = r, center = c
            )
        }
        if (special == 2) {
            // شرارات دافئة ترتفع من الحصن
            for (k in 0 until 4) {
                val s = (t * 6f + k * 0.25f) % 1f
                val x = w * (0.42f + 0.16f * ((k * 37 % 10) / 10f)) + 6.dp.toPx() * sin(tau(s * 2f + k))
                val y = h * 0.55f - s * h * 0.35f
                drawCircle(Color(0xFFFFB347).copy(alpha = 0.9f * (1f - s)), radius = 2.2.dp.toPx() * (1f - s) + 0.8f, center = Offset(x, y))
            }
        }
    }
}

// ───────────────────────── خلفية الغابة الحيّة ─────────────────────────

/**
 * خلفية الغابة: الصورة تتحرك ببطء (تكبير وانجراف خفيف) + أشعة شمس + يراعات + أوراق متساقطة.
 * calm = true للعب (أهدأ كي لا تشتت اللاعب عن الفواكه).
 */
@Composable
fun JungleBackdrop(calm: Boolean, modifier: Modifier = Modifier) {
    val tState = rememberLoopT()
    androidx.compose.foundation.layout.Box(modifier.fillMaxSize()) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.bg_tropical_jungle),
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val t = tState.value
                    val k = 1.07f + 0.025f * sin(tau(t))
                    scaleX = k
                    scaleY = k
                    translationX = 14.dp.toPx() * sin(tau(t * 2f))
                    translationY = 8.dp.toPx() * sin(tau(t * 3f + 0.25f))
                }
        )
        Canvas(Modifier.fillMaxSize()) {
            val t = tState.value
            val w = size.width
            val h = size.height
            val u = 1.dp.toPx()

            // أشعة الشمس
            val rayAlpha = if (calm) 0.07f else 0.12f
            for (i in 0 until 3) {
                val a = rayAlpha * (0.55f + 0.45f * sin(tau(t * 2f + i * 0.33f)))
                val x0 = w * (0.05f + 0.3f * i)
                val p = androidx.compose.ui.graphics.Path().apply {
                    moveTo(x0, -20f * u)
                    lineTo(x0 + 70f * u, -20f * u)
                    lineTo(x0 + 70f * u + h * 0.45f, h)
                    lineTo(x0 + h * 0.45f - 30f * u, h)
                    close()
                }
                drawPath(
                    p,
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(Color(0xFFFFF3B0).copy(alpha = a), Color.Transparent)
                    )
                )
            }

            // يراعات
            val n = if (calm) 12 else 22
            val rnd = Random(21)
            for (k in 0 until n) {
                val x0 = rnd.nextFloat()
                val y0 = 0.15f + 0.8f * rnd.nextFloat()
                val ph = rnd.nextFloat()
                val sp = 1 + rnd.nextInt(3)
                val x = (x0 + 0.05f * sin(tau(t * sp + ph))) * w
                val y = (y0 + 0.04f * sin(tau(t * (sp + 1) + ph * 2f))) * h
                val tw = (0.5f + 0.5f * sin(tau(t * (3 + k % 4) + ph))).pow(2)
                val r = (5f + 5f * rnd.nextFloat()) * u
                drawCircle(
                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                        listOf(Color(0xFFE8FF8A).copy(alpha = 0.85f * tw), Color.Transparent),
                        center = Offset(x, y), radius = r * 2.2f
                    ),
                    radius = r * 2.2f, center = Offset(x, y)
                )
                drawCircle(Color.White.copy(alpha = 0.9f * tw), radius = r * 0.28f, center = Offset(x, y))
            }

            // أوراق تتساقط
            val leaves = if (calm) 4 else 7
            for (k in 0 until leaves) {
                val lr = Random(k * 53 + 3)
                val x0 = lr.nextFloat()
                val ph = lr.nextFloat()
                val s = (t * 1f + k / leaves.toFloat()) % 1f
                val x = x0 * w + 36f * u * sin(tau(t * 3f + ph))
                val y = s * (h + 60f * u) - 30f * u
                val rot = 40f * sin(tau(t * 4f + ph)) + k * 30f
                withTransform({
                    translate(x, y)
                    rotate(rot, Offset.Zero)
                }) {
                    drawOval(Color(0xFF3FA34D).copy(alpha = 0.75f), Offset(-9f * u, -4f * u), Size(18f * u, 8f * u))
                    drawLine(Color(0xFFB5E8A6).copy(alpha = 0.8f), Offset(-8f * u, 0f), Offset(8f * u, 0f), strokeWidth = 0.9f * u)
                }
            }
        }
    }
}
