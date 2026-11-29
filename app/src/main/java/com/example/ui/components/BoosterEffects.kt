package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.model.BoosterEffect
import com.example.model.BoosterType
import com.example.model.fxDurationMs
import com.example.model.fxImpactMs
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * مؤثرات الأدوات: مطرقة كبيرة، شعاع شمس، صاعقة، إعصار.
 * تُرسم فوق اللوحة ولا تلتقط اللمس.
 */
@Composable
fun BoosterEffectOverlay(
    effect: BoosterEffect,
    rows: Int,
    cols: Int,
    cellWidthPx: Float,
    cellHeightPx: Float
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(effect.id) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(effect.type.fxDurationMs, easing = LinearEasing))
    }
    val impact = effect.type.fxImpactMs.toFloat() / effect.type.fxDurationMs.toFloat()

    Canvas(modifier = Modifier.fillMaxSize()) {
        val p = progress.value
        when (effect.type) {
            BoosterType.HAMMER -> drawHammerFx(p, impact, effect, cols, cellWidthPx, cellHeightPx)
            BoosterType.ROW_BLAST -> drawSunBeamFx(p, impact, effect, cols, cellWidthPx, cellHeightPx)
            BoosterType.COL_BLAST -> drawLightningFx(p, impact, effect, rows, cellWidthPx, cellHeightPx)
            BoosterType.SHUFFLE -> drawTornadoFx(p, rows, cols, cellWidthPx, cellHeightPx)
        }
    }
}

// ───────────────────────── أدوات مساعدة ─────────────────────────

private fun clamp01(v: Float): Float = if (v < 0f) 0f else if (v > 1f) 1f else v
private fun seg(p: Float, a: Float, b: Float): Float = clamp01((p - a) / (b - a))
private fun easeOut(t: Float): Float { val u = 1f - t; return 1f - u * u * u }
private fun easeIn(t: Float): Float = t * t * t
private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

// ───────────────────────── المطرقة ─────────────────────────

private fun DrawScope.drawHammerFx(
    p: Float,
    impact: Float,
    effect: BoosterEffect,
    cols: Int,
    cw: Float,
    ch: Float
) {
    val cx = (effect.col + 0.5f) * cw
    val cy = (effect.row + 0.5f) * ch
    val cell = min(cw, ch)

    // حلقة استهداف حمراء نابضة على الفاكهة قبل الضربة
    if (p < impact) {
        val pulse = 0.5f + 0.5f * sin(p * 40f)
        drawCircle(
            color = Color(0xFFFF3B30).copy(alpha = 0.35f + 0.4f * pulse),
            radius = cell * (0.52f + 0.06f * pulse),
            center = Offset(cx, cy),
            style = Stroke(width = cell * 0.07f)
        )
    }

    // اتجاه المطرقة: تأتي من الجهة الأبعد عن حافة اللوحة
    val s = if (effect.col < cols / 2) 1f else -1f
    val handleLen = cell * 2.26f
    val gx = cx + s * cell * 1.6f
    val gy = cy - cell * 1.6f

    val angle: Float
    var alpha = 1f
    if (p < 0.14f) {
        val t = p / 0.14f
        angle = lerp(125f, 85f, easeOut(t))
        alpha = t
    } else if (p < impact) {
        val t = seg(p, 0.14f, impact)
        angle = 85f * (1f - easeIn(t))
    } else {
        val t = seg(p, impact, impact + 0.12f)
        angle = if (t < 1f) -7f * sin(t * PI.toFloat()) else 0f
        alpha = 1f - seg(p, 0.78f, 0.97f)
    }
    val rot = 90f + s * 45f + s * angle

    withTransform({
        translate(gx, gy)
        rotate(rot, Offset.Zero)
    }) {
        val hw = cell * 0.2f
        // ظل خفيف
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.25f * alpha),
            topLeft = Offset(cell * 0.05f, -hw / 2 + cell * 0.06f),
            size = Size(handleLen, hw),
            cornerRadius = CornerRadius(hw / 2)
        )
        // المقبض
        drawRoundRect(
            color = Color(0xFF8D5524).copy(alpha = alpha),
            topLeft = Offset(0f, -hw / 2),
            size = Size(handleLen, hw),
            cornerRadius = CornerRadius(hw / 2)
        )
        drawRoundRect(
            color = Color(0xFFC68642).copy(alpha = alpha),
            topLeft = Offset(0f, -hw / 2),
            size = Size(handleLen, hw * 0.35f),
            cornerRadius = CornerRadius(hw / 4)
        )
        // الرأس (جوز هند ضخم بأحزمة ذهبية)
        val headW = cell * 0.66f
        val headH = cell * 1.05f
        val hx = handleLen - headW / 2
        drawRoundRect(
            color = Color(0xFF4E2A12).copy(alpha = alpha),
            topLeft = Offset(hx, -headH / 2),
            size = Size(headW, headH),
            cornerRadius = CornerRadius(cell * 0.16f)
        )
        drawRoundRect(
            color = Color(0xFF7B4A24).copy(alpha = alpha),
            topLeft = Offset(hx + headW * 0.12f, -headH / 2 + headH * 0.08f),
            size = Size(headW * 0.3f, headH * 0.84f),
            cornerRadius = CornerRadius(cell * 0.1f)
        )
        val band = Color(0xFFFFC53D).copy(alpha = alpha)
        drawRect(band, Offset(hx, -headH / 2), Size(headW, headH * 0.12f))
        drawRect(band, Offset(hx, headH / 2 - headH * 0.12f), Size(headW, headH * 0.12f))
        drawRoundRect(
            color = Color(0xFF2B1608).copy(alpha = alpha),
            topLeft = Offset(hx, -headH / 2),
            size = Size(headW, headH),
            cornerRadius = CornerRadius(cell * 0.16f),
            style = Stroke(width = cell * 0.05f)
        )
    }

    // لحظة الضربة: وميض + موجة + شرر
    if (p >= impact) {
        val t = seg(p, impact, impact + 0.38f)
        val fade = 1f - t
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.95f * fade), Color(0xFFFFD60A).copy(alpha = 0.5f * fade), Color.Transparent),
                center = Offset(cx, cy),
                radius = cell * 1.3f
            ),
            radius = cell * 1.3f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color(0xFFFFF3B0).copy(alpha = fade),
            radius = cell * (0.4f + 1.7f * easeOut(t)),
            center = Offset(cx, cy),
            style = Stroke(width = cell * 0.1f * fade + 1f)
        )
        for (i in 0 until 10) {
            val a = (i * 36f + 10f) * PI.toFloat() / 180f
            val r0 = cell * (0.35f + 0.5f * easeOut(t))
            val r1 = r0 + cell * 0.55f * (1f - t * 0.5f)
            drawLine(
                color = Color(0xFFFFC53D).copy(alpha = fade),
                start = Offset(cx + cos(a) * r0, cy + sin(a) * r0),
                end = Offset(cx + cos(a) * r1, cy + sin(a) * r1),
                strokeWidth = cell * 0.08f,
                cap = StrokeCap.Round
            )
        }
    }
}

// ───────────────────────── شعاع الشمس (صف) ─────────────────────────

private fun DrawScope.drawSunBeamFx(
    p: Float,
    impact: Float,
    effect: BoosterEffect,
    cols: Int,
    cw: Float,
    ch: Float
) {
    val cy = (effect.row + 0.5f) * ch
    val width = cols * cw
    val cell = min(cw, ch)
    val fade = if (p < impact + 0.1f) 1f else 1f - seg(p, impact + 0.1f, 1f)

    val headX = width * easeOut(seg(p, 0.04f, impact))
    val grow = 0.35f + 0.65f * easeOut(seg(p, 0f, 0.2f))
    val burst = if (p >= impact) 1f + 0.3f * seg(p, impact, impact + 0.2f) else 1f
    val bandH = ch * 0.92f * grow * burst

    if (headX > 0f) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFFFFB703).copy(alpha = 0.85f * fade),
                    Color.White.copy(alpha = fade),
                    Color(0xFFFFB703).copy(alpha = 0.85f * fade),
                    Color.Transparent
                ),
                startY = cy - bandH / 2,
                endY = cy + bandH / 2
            ),
            topLeft = Offset(0f, cy - bandH / 2),
            size = Size(headX, bandH)
        )
    }

    // قرص الشمس في مقدمة الشعاع
    val sunAlpha = if (p < impact + 0.15f) 1f else 1f - seg(p, impact + 0.15f, impact + 0.35f)
    if (sunAlpha > 0f) {
        val sunX = headX.coerceIn(cell * 0.3f, width - cell * 0.3f)
        val sunR = cell * 0.5f
        for (i in 0 until 12) {
            val a = (i * 30f + p * 540f) * PI.toFloat() / 180f
            drawLine(
                color = Color(0xFFFFD60A).copy(alpha = sunAlpha),
                start = Offset(sunX + cos(a) * sunR * 0.95f, cy + sin(a) * sunR * 0.95f),
                end = Offset(sunX + cos(a) * sunR * 1.6f, cy + sin(a) * sunR * 1.6f),
                strokeWidth = cell * 0.09f,
                cap = StrokeCap.Round
            )
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = sunAlpha), Color(0xFFFFE066).copy(alpha = sunAlpha), Color(0xFFFF9F1C).copy(alpha = sunAlpha)),
                center = Offset(sunX, cy),
                radius = sunR
            ),
            radius = sunR,
            center = Offset(sunX, cy)
        )
    }

    // وميض عند التدمير
    if (p >= impact) {
        val t = seg(p, impact, impact + 0.3f)
        drawRect(
            color = Color.White.copy(alpha = 0.55f * (1f - t)),
            topLeft = Offset(0f, cy - ch * 0.5f),
            size = Size(width, ch)
        )
    }
}

// ───────────────────────── البرق (عمود) ─────────────────────────

private fun boltPath(seed: Long, cx: Float, height: Float, cell: Float, reveal: Float, segments: Int): Path {
    val rnd = Random(seed)
    val path = Path()
    path.moveTo(cx, 0f)
    for (i in 1..segments) {
        val y = height * i / segments
        if (y > reveal) {
            val prevY = height * (i - 1) / segments
            val frac = ((reveal - prevY) / (y - prevY)).coerceIn(0f, 1f)
            // نقطة وسيطة تقريبية على آخر مقطع
            path.lineTo(cx, prevY + (y - prevY) * frac)
            break
        }
        val jitter = if (i == segments) 0f else (rnd.nextFloat() - 0.5f) * 2f * cell * 0.34f
        path.lineTo(cx + jitter, y)
    }
    return path
}

private fun DrawScope.drawLightningFx(
    p: Float,
    impact: Float,
    effect: BoosterEffect,
    rows: Int,
    cw: Float,
    ch: Float
) {
    val cx = (effect.col + 0.5f) * cw
    val height = rows * ch
    val cell = min(cw, ch)
    val fade = 1f - seg(p, 0.7f, 1f)

    // وهج العمود
    val glow = easeOut(seg(p, 0.05f, 0.3f)) * fade
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, Color(0xFF4DD0E1).copy(alpha = 0.45f * glow), Color.Transparent),
            startX = cx - cw * 0.75f,
            endX = cx + cw * 0.75f
        ),
        topLeft = Offset(cx - cw * 0.75f, 0f),
        size = Size(cw * 1.5f, height)
    )

    val reveal = height * easeOut(seg(p, 0f, 0.22f))
    // ضربتان: الأولى ثم ضربة ثانية لحظة التدمير بشكل مختلف
    val seed = effect.id + if (p >= impact) 7L else 0L
    val flicker = if (sin(p * 90f) > 0f) 1f else 0.7f
    val a = fade * flicker
    val segs = rows * 2
    val bolt = boltPath(seed, cx, height, cell, reveal, segs)

    drawPath(bolt, Color(0xFF26C6DA).copy(alpha = 0.35f * a),
        style = Stroke(width = cell * 0.55f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(bolt, Color(0xFF80DEEA).copy(alpha = 0.9f * a),
        style = Stroke(width = cell * 0.22f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(bolt, Color.White.copy(alpha = a),
        style = Stroke(width = cell * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // فروع جانبية
    val rnd = Random(seed + 3)
    for (k in 0 until 3) {
        val by = height * (0.2f + 0.25f * k) + rnd.nextFloat() * ch
        if (by > reveal) continue
        val dir = if (rnd.nextBoolean()) 1f else -1f
        val bp = Path()
        bp.moveTo(cx, by)
        bp.lineTo(cx + dir * cell * 0.45f, by + cell * 0.4f)
        bp.lineTo(cx + dir * cell * 0.3f, by + cell * 0.75f)
        bp.lineTo(cx + dir * cell * 0.7f, by + cell * 1.1f)
        drawPath(bp, Color(0xFFB2EBF2).copy(alpha = 0.9f * a),
            style = Stroke(width = cell * 0.07f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    // وميض أبيض على اللوحة كلها عند الضربة
    if (p >= impact) {
        val t = seg(p, impact, impact + 0.22f)
        drawRect(color = Color.White.copy(alpha = 0.5f * (1f - t)), size = size)
    }
}

// ───────────────────────── الإعصار (خلط) ─────────────────────────

private fun DrawScope.drawTornadoFx(
    p: Float,
    rows: Int,
    cols: Int,
    cw: Float,
    ch: Float
) {
    val w = cols * cw
    val h = rows * ch
    val cell = min(cw, ch)
    val cx = w / 2f
    val env = min(seg(p, 0f, 0.2f), 1f - seg(p, 0.78f, 1f))

    drawRect(color = Color(0xFF0B2A3A).copy(alpha = 0.28f * env), size = size)

    val levels = 14
    for (k in 0 until levels) {
        val f = k / (levels - 1).toFloat()
        val y = h * 0.08f + f * h * 0.84f
        val r = (0.46f - 0.34f * f) * w
        val sway = sin(p * 10f + k * 0.5f) * w * 0.04f
        val c = cx + sway
        drawArc(
            color = Color.White.copy(alpha = 0.6f * env),
            startAngle = (p * 720f + k * 40f) % 360f,
            sweepAngle = 230f,
            useCenter = false,
            topLeft = Offset(c - r, y - r * 0.22f),
            size = Size(r * 2f, r * 0.44f),
            style = Stroke(width = cell * 0.12f, cap = StrokeCap.Round)
        )
    }

    val palette = listOf(Color(0xFFFFD60A), Color(0xFFFF6B9D), Color(0xFF7CFC00), Color(0xFFFF9F1C), Color(0xFF9B5DE5))
    for (j in 0 until 20) {
        val t = (j / 20f + p * 1.5f) % 1f
        val y = h * 0.08f + t * h * 0.84f
        val r = (0.46f - 0.34f * t) * w
        val ang = (j * 47f + p * 900f) * PI.toFloat() / 180f
        drawCircle(
            color = palette[j % palette.size].copy(alpha = 0.95f * env),
            radius = cell * 0.1f,
            center = Offset(cx + cos(ang) * r, y + sin(ang) * r * 0.22f)
        )
    }
}
