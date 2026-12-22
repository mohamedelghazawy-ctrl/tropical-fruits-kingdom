package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.L
import com.example.model.FruitType
import com.example.model.GameState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/** صورة الفتاة المرتبطة بالفاكهة (fm_girl_<ترتيب النوع>). */
@Composable
fun farmDrawable(name: String): Int {
    val ctx = LocalContext.current
    return remember(name) { ctx.resources.getIdentifier(name, "drawable", ctx.packageName).takeIf { it != 0 } ?: android.R.drawable.ic_menu_gallery }
}

private class SeedFlight(
    val type: FruitType, val n: Int,
    val x0: Float, val y0: Float, val x1: Float, val y1: Float, val mx: Float, val my: Float,
    val color: Color, val delayMs: Int, val durMs: Int
) { val p = Animatable(0f) }

/**
 * فتيات الأهداف فوق لوحة اللعب (حتى ٣ في مرحلة الزعيم و٢ في غيرها) + سلال + بذور تطير إليها.
 * يُرسم داخل نفس الصندوق الذي تُرسم فيه اللوحة (نفس مقاسه). side = ضلع اللوحة، shift = إزاحة اللوحة للأسفل.
 */
@Composable
fun FarmGirlsOverlay(gs: GameState, side: Dp, shift: Dp, onVisible: (Boolean) -> Unit = {}) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val boxW = maxWidth
        val boxH = maxHeight
        val slack = (boxH - side) / 2 + shift          // المسافة بين أعلى الصندوق وأعلى اللوحة
        val density = LocalDensity.current
        val u = boxW / 100f
        val goals = gs.levelConfig.targetFruits
        val maxGirls = 3   // كل أهداف المرحلة (حتى ٣) تظهر فتياتها

        val display = remember(gs.levelSession) { mutableStateListOf<FruitType>() }
        val leaving = remember(gs.levelSession) { mutableStateListOf<FruitType>() }
        val arrived = remember(gs.levelSession) { mutableStateMapOf<FruitType, Int>() }
        val processed = remember(gs.levelSession) { HashSet<Long>() }
        val flights = remember(gs.levelSession) { mutableStateListOf<SeedFlight>() }
        val scope = rememberCoroutineScope()

        fun unmet(): List<FruitType> = goals.keys.filter { (gs.collectedFruits[it] ?: 0) < (goals[it] ?: 0) }

        // الفتيات الظاهرات: أول الأهداف غير المحققة
        LaunchedEffect(gs.levelSession) {
            display.clear(); leaving.clear()
            display.addAll(unmet().take(maxGirls))
        }
        // عند اكتمال هدف: تقفز الفتاة وتغادر ثم تحل محلها فتاة هدف لم يكتمل
        LaunchedEffect(gs.collectedFruits) {
            for (t in display.toList()) {
                if ((gs.collectedFruits[t] ?: 0) >= (goals[t] ?: Int.MAX_VALUE) && t !in leaving) {
                    leaving.add(t)
                    scope.launch {
                        delay(1300)
                        display.remove(t); leaving.remove(t)
                        val next = unmet().firstOrNull { it !in display }
                        if (next != null && display.size < maxGirls) display.add(next)
                    }
                }
            }
        }

        // مقاس ثابت طوال المرحلة: يُحسب من عدد أهداف المرحلة لا من عدد الفتيات الباقيات
        val slots = goals.size.coerceIn(1, 3)
        val gap = u * 1.5f
        var ws = minOf(boxW * 0.6f / slots, 78.dp)
        var gh = ws / 0.58f
        if (gh > slack - 6.dp) { gh = slack - 6.dp; ws = gh * 0.58f }
        val show = display.isNotEmpty() && gh >= 90.dp
        // يُبلَّغ الشاشة كي تُظهر شرائح الأهداف فقط عند غياب الفتيات
        val roomForGirls = goals.isEmpty() || gh >= 90.dp
        LaunchedEffect(roomForGirls) { onVisible(roomForGirls) }
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        val rowLeft = (boxW - side) / 2f + 4.dp
        val rowTop = slack + 4.dp - gh
        val bh = ws * 0.5f
        // مكان كل هدف ثابت (ترتيبه بين أهداف المرحلة)
        fun slotX(t: FruitType): Dp {
            val i = goals.keys.indexOf(t).coerceIn(0, 2)
            return if (rtl) boxW - rowLeft - ws * (i + 1) - gap * i else rowLeft + (ws + gap) * i
        }

        // مركز سلة فتاة (بالـ dp داخل هذا الصندوق)
        fun basketCenter(t: FruitType): Pair<Dp, Dp>? {
            if (!show || t !in display) return null
            return (slotX(t) + ws / 2f) to (rowTop + gh * 0.62f)
        }

        // بذور جديدة تطير من خلايا اللوحة إلى سلة الفتاة (أو إلى أعلى الصندوق لو لا فتاة)
        LaunchedEffect(gs.seedFx) {
            val rows = gs.board.size
            val cols = gs.board.firstOrNull()?.size ?: 0
            if (rows == 0 || cols == 0) return@LaunchedEffect
            val toPxF = { d: Dp -> with(density) { d.toPx() } }
            val left = (boxW - side) / 2f
            val top = (boxH - side) / 2f + shift
            val fresh = gs.seedFx.filter { processed.add(it.id) }
            var k = 0
            for (fx in fresh) {
                val target = basketCenter(fx.type)
                val x0 = toPxF(left + side * ((fx.col + 0.5f) / cols))
                val y0 = toPxF(top + side * ((fx.row + 0.5f) / rows))
                val x1 = if (target != null) toPxF(target.first) else toPxF(boxW / 2f)
                val y1 = if (target != null) toPxF(target.second) else 0f
                val mx = (x0 + x1) / 2f + (if (k % 2 == 1) 18f else -18f)
                val my = minOf(y0, y1) - 24f
                val fl = SeedFlight(fx.type, fx.n, x0, y0, x1, y1, mx, my, fx.type.splashColor, k * 45, 620 + (k % 4) * 40)
                flights.add(fl)
                k++
                scope.launch {
                    fl.p.animateTo(1f, tween(fl.durMs, delayMillis = fl.delayMs, easing = FastOutLinearInEasing))
                    flights.remove(fl)
                    arrived[fl.type] = (arrived[fl.type] ?: 0) + fl.n
                }
            }
        }

        if (show) {
            // نفس أسلوب الصف القديم المجرّب (يتبع اتجاه اللغة)، مع خانة ثابتة لكل هدف كي لا تتحرك الباقيات
            Row(
                Modifier.offset(x = rowLeft, y = rowTop),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.Top
            ) {
                for (t in goals.keys.take(3)) {
                    if (t in display) {
                        val goal = goals[t] ?: 0
                        val collected = gs.collectedFruits[t] ?: 0
                        val shown = if (collected >= goal) goal else if (!gs.farmOn) minOf(goal, collected) else minOf(goal, arrived[t] ?: 0)
                        FarmGirl(t, goal, shown, ws, gh, bh, t in leaving)
                    } else {
                        androidx.compose.foundation.layout.Spacer(Modifier.size(ws, gh))
                    }
                }
            }
        }

        // البذور الطائرة
        Canvas(Modifier.fillMaxSize()) {
            for (f in flights) {
                val p = f.p.value
                if (p <= 0f) continue
                val q = 1f - p
                val x = q * q * f.x0 + 2 * q * p * f.mx + p * p * f.x1
                val y = q * q * f.y0 + 2 * q * p * f.my + p * p * f.y1
                val r = (7f - 3f * p) * density.density
                drawCircle(Color(0x55000000), radius = r + 1.5f * density.density, center = Offset(x, y + 1.5f * density.density))
                drawCircle(f.color, radius = r, center = Offset(x, y))
                drawCircle(Color.White.copy(alpha = 0.55f), radius = r * 0.35f, center = Offset(x - r * 0.3f, y - r * 0.3f))
            }
        }

        // رسالة قصيرة (بذور مكتسبة / نسيم الجزيرة)
        var toastOn by remember { mutableStateOf(false) }
        LaunchedEffect(gs.seedToastId) {
            if (gs.seedToast != null && gs.seedToastId != 0L) { toastOn = true; delay(2400); toastOn = false }
        }
        if (toastOn && gs.seedToast != null) {
            Box(Modifier.fillMaxSize().padding(top = 4.dp), contentAlignment = Alignment.TopCenter) {
                Text(
                    gs.seedToast, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xE608241A))
                        .border(1.5.dp, Color(0xFF7BE36A), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}

private val GIRL_ASPECT = floatArrayOf(226f, 236f, 242f, 320f, 217f, 201f, 203f).map { it / 560f }

/** فتاة بجسمها كاملًا تحمل سلة أمام خصرها بحمّالتي كتف. */
@Composable
private fun FarmGirl(type: FruitType, goal: Int, shown: Int, ws: Dp, gh: Dp, bh: Dp, leaving: Boolean) {
    val inf = rememberInfiniteTransition(label = "girlSway")
    val sway = inf.animateFloat(-1.5f, 1.5f, infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Reverse), label = "sway")
    val out = animateFloatAsState(if (leaving) 1f else 0f, tween(1200, easing = LinearEasing), label = "girlOut")
    val bump = remember { Animatable(1f) }
    LaunchedEffect(shown) { if (shown > 0) { bump.animateTo(1.14f, tween(120)); bump.animateTo(1f, tween(180)) } }
    val res = farmDrawable("fm_girl_" + type.ordinal)
    val aspect = GIRL_ASPECT[type.ordinal.coerceIn(0, 6)]
    val iw = gh * aspect                           // العرض الفعلي للصورة (للحمّالات)
    val bw = ws * 0.9f
    val basketTop = gh * 0.62f - bh / 2f
    val trayTop = basketTop + bh * 0.4f
    Box(
        Modifier.size(ws, gh).graphicsLayer {
            val p = out.value
            translationX = -p * p * ws.toPx() * 1.6f
            translationY = -kotlin.math.abs(sin(p * PI.toFloat() * 4f)) * 10.dp.toPx() * (1f - p)
            alpha = 1f - (p * p)
            rotationZ = sway.value
            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
        }
    ) {
        // الخانة أعرض من أعرض صورة (٠٫٥٧ من الارتفاع) فيحدّد الارتفاعُ المقاسَ دائمًا: كل الفتيات بنفس الطول
        Image(
            painterResource(res), null,
            contentScale = ContentScale.Fit,
            alignment = Alignment.BottomCenter,
            modifier = Modifier.fillMaxSize()
        )
        // حمّالتا الكتف: من الكتفين إلى حافتي السلة
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val sy = gh.toPx() * 0.43f
            val ty = trayTop.toPx() + 2.dp.toPx()
            val off = iw.toPx() * 0.21f
            val bo = bw.toPx() * 0.36f
            for (sgn in intArrayOf(-1, 1)) {
                val a = Offset(cx + sgn * off, sy); val b = Offset(cx + sgn * bo, ty)
                drawLine(Color(0xFF3E2410), a, b, strokeWidth = 4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                drawLine(Color(0xFFB07A3E), a, b, strokeWidth = 2.4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            }
        }
        // السلة: فواكه فوق سلة خشبية وعدّاد
        Box(
            Modifier.width(bw).height(bh).align(Alignment.TopCenter).offset(y = basketTop)
                .graphicsLayer { scaleX = bump.value; scaleY = bump.value },
            contentAlignment = Alignment.BottomCenter
        ) {
            Row(Modifier.align(Alignment.TopCenter).offset(y = (-2).dp), horizontalArrangement = Arrangement.spacedBy((-4).dp)) {
                FruitComposable(fruitType = type, modifier = Modifier.size(bh * 0.62f))
                FruitComposable(fruitType = type, modifier = Modifier.size(bh * 0.62f))
            }
            Box(
                Modifier.width(bw).height(bh * 0.6f)
                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp, bottomStart = 14.dp, bottomEnd = 14.dp))
                    .background(Color(0xFF8A5A2B))
                    .border(1.5.dp, Color(0xFF4E2F10), RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp, bottomStart = 14.dp, bottomEnd = 14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(L.digits("$shown/$goal"), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
        }
    }
}
