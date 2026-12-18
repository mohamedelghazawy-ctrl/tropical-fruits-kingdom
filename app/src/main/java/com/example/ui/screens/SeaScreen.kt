package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.farm.FarmEngine
import com.example.i18n.L
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sin

// مسار السفينة على الماء (نسب مئوية من عالم ٩٠٠×١٦٠٠): من رصيف المنارة إلى رصيف جزيرة الفاكهة
private val SEA_PATH = listOf(81f to 89f, 82f to 77f, 82f to 60f, 79f to 47f, 76f to 40.5f)
private const val SEA_SAIL_MS = 4000

/** مسار ناعم (Catmull-Rom) مُعاد أخذ عيناته بمسافات متساوية كي تبحر السفينة بسرعة منتظمة وبلا تعرّج. */
private val SEA_CURVE: List<Triple<Float, Float, Float>> by lazy {   // (x, y, الطول التراكمي)
    val pts = SEA_PATH
    fun cr(a: Float, b: Float, c: Float, d: Float, t: Float) =
        0.5f * ((2f * b) + (-a + c) * t + (2f * a - 5f * b + 4f * c - d) * t * t + (-a + 3f * b - 3f * c + d) * t * t * t)
    val raw = ArrayList<Pair<Float, Float>>()
    for (i in 0 until pts.size - 1) {
        val p0 = pts[maxOf(0, i - 1)]; val p1 = pts[i]; val p2 = pts[i + 1]; val p3 = pts[minOf(pts.size - 1, i + 2)]
        for (k in 0 until 40) { val t = k / 40f; raw.add(cr(p0.first, p1.first, p2.first, p3.first, t) to cr(p0.second, p1.second, p2.second, p3.second, t)) }
    }
    raw.add(pts.last())
    var acc = 0f
    raw.mapIndexed { i, q -> if (i > 0) acc += kotlin.math.hypot(q.first - raw[i - 1].first, q.second - raw[i - 1].second); Triple(q.first, q.second, acc) }
}

/** الموضع والاتجاه (بالدرجات) عند نسبة p من الطول الكلي. */
private fun seaPoint(p: Float): Triple<Float, Float, Float> {
    val c = SEA_CURVE; val total = c.last().third; val d = p.coerceIn(0f, 1f) * total
    var i = 1; while (i < c.size - 1 && c[i].third < d) i++
    val a = c[i - 1]; val b = c[i]; val seg = (b.third - a.third).coerceAtLeast(1e-4f); val f = ((d - a.third) / seg).coerceIn(0f, 1f)
    val j = minOf(c.size - 1, i + 3); val k = maxOf(0, i - 4)   // اتجاه مُمهّد من نقاط أبعد
    val hd = atan2(c[j].first - c[k].first, c[k].second - c[j].second) * 180f / PI.toFloat()
    return Triple(a.first + (b.first - a.first) * f, a.second + (b.second - a.second) * f, hd)
}

/**
 * خريطة البحر (المنارة): السفينة عند الرصيف، وجزيرة الفاكهة تظهر بعد مشهد افتتاحي.
 * الضغط على الجزيرة يُبحر بالسفينة ٤ ثوانٍ فوق الماء ثم تُفتح شاشة المزرعة.
 */
@Composable
fun SeaScreen(
    farm: FarmEngine,
    version: Int,
    onFirstOpen: () -> Boolean,
    onBack: () -> Unit,
    onSailed: () -> Unit
) {
    @Suppress("UNUSED_EXPRESSION") version
    BackHandler { onBack() }

    var introActive by remember { mutableStateOf(!farm.cut) }
    var runId by remember { mutableIntStateOf(if (!farm.cut) 1 else 0) }
    var firstRun by remember { mutableStateOf(!farm.cut) }
    var line by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(farm.cut) }
    var sailing by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    var t0 by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val dawn = remember { Animatable(0.9f) }
    val sailP = remember { Animatable(0f) }
    val lines = listOf(L.t("المنارة تضيء من جديد…"), L.t("البحر الواسع يناديك"), L.t("ظهرت جزيرة الفاكهة!"))

    fun finishIntro() {
        if (!introActive) return
        introActive = false
        revealed = true
        if (firstRun && onFirstOpen()) msg = L.t("🌱 هدية البداية: بذور فراولة وكيوي")
    }

    // المشهد الافتتاحي: ليل → المنارة تضيء ويدور شعاعها → ينقشع الظلام
    LaunchedEffect(runId) {
        if (runId == 0) return@LaunchedEffect
        t0 = System.currentTimeMillis()
        dawn.snapTo(0.9f)
        launch { dawn.animateTo(0.36f, tween(6000, easing = LinearEasing)) }
        for (i in 0..2) {
            line = i
            delay(2300)
            if (!introActive) return@LaunchedEffect
        }
        finishIntro()
    }
    LaunchedEffect(msg) { if (msg != null) { delay(2800); msg = null } }
    LaunchedEffect(sailing) {
        if (sailing) {
            sailP.animateTo(1f, tween(SEA_SAIL_MS, easing = CubicBezierEasing(0.4f, 0f, 0.6f, 1f)))
            delay(250)
            onSailed()
        }
    }

    val inf = rememberInfiniteTransition(label = "sea")
    val beamAng = inf.animateFloat(0f, 360f, infiniteRepeatable(tween(5200, easing = LinearEasing)), label = "beam")
    val pulse = inf.animateFloat(0f, 1f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "glow")
    val bob = inf.animateFloat(-0.8f, 0.8f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "bob")
    val reveal by animateFloatAsState(if (revealed) 1f else 0f, tween(900), label = "reveal")
    val isleScale by animateFloatAsState(
        if (revealed) 1f else 0.15f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow), label = "isle"
    )
    val ovA by animateFloatAsState(if (introActive) 1f else 0f, tween(700), label = "ov")
    val beamA by animateFloatAsState(if (introActive) 0.9f else 0f, tween(900), label = "beamA")
    val glowOn = introActive || revealed
    val none = remember { MutableInteractionSource() }

    val seaRes = fmRes("fm_sea"); val iconRes = fmRes("fm_icon"); val shipRes = fmRes("fm_ship")
    val iconAr = fmRatio(iconRes); val shipAr = fmRatio(shipRes)

    Box(Modifier.fillMaxSize().background(Color(0xFF0A5D78))) {
        CoverWorld(900f, 1600f, Modifier.fillMaxSize()) { wD, hD ->
            Image(painterResource(seaRes), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)

            // وهج المنارة + شعاعها الدوّار (أثناء المشهد الافتتاحي)
            Canvas(Modifier.fillMaxSize()) {
                if (glowOn) {
                    val c = Offset(size.width * 0.5f, size.height * 0.66f)
                    val r = size.width * 0.13f * (1f + 0.08f * pulse.value)
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xDDFFF3A8), Color(0x55FFD166), Color.Transparent), center = c, radius = r),
                        radius = r, center = c, alpha = 0.7f + 0.3f * pulse.value
                    )
                }
                if (beamA > 0.01f) {
                    val c = Offset(size.width * 0.5f, size.height * 0.665f)
                    val big = size.width * 1.3f
                    rotate(beamAng.value, c) {
                        for (k in 0..1) {
                            drawArc(
                                color = Color(0x66FFF3A8), startAngle = -7f + 180f * k, sweepAngle = 14f, useCenter = true,
                                topLeft = Offset(c.x - big, c.y - big), size = Size(big * 2f, big * 2f), alpha = beamA
                            )
                        }
                    }
                }
            }

            // الضباب: الجزيرة التالية خافتة فقط
            PctBox(0.8f, 0.13f, 0.34f, iconAr, wD, hD, Modifier.graphicsLayer { alpha = reveal }) { bw ->
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xCCFFFFFF), Color(0x66FFFFFF), Color.Transparent), center = center, radius = size.width * 0.75f),
                        radius = size.width * 0.75f, center = center
                    )
                }
                Image(
                    painterResource(iconRes), null, Modifier.fillMaxSize().graphicsLayer { alpha = 0.35f }, contentScale = ContentScale.FillBounds,
                    colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.1f) })
                )
                Text(
                    L.t("جزر جديدة قريبًا…"), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = (bw.value * 0.075f).sp,
                    modifier = Modifier.align(Alignment.BottomCenter).offset(y = bw * 0.1f)
                )
            }

            // جزيرة الفاكهة + لافتتها
            PctBox(
                0.5f, 0.32f, 0.62f, iconAr, wD, hD,
                Modifier.graphicsLayer { alpha = reveal; scaleX = isleScale; scaleY = isleScale }
                    .clickable(enabled = revealed && !sailing, indication = null, interactionSource = none) { sailing = true }
            ) {
                Image(painterResource(iconRes), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
            }
            Text(
                "🌴 " + L.t("جزيرة الفاكهة"), color = Color(0xFFFFE28A), fontWeight = FontWeight.Black, fontSize = (wD.value * 0.042f).sp,
                modifier = Modifier.align(Alignment.TopCenter).offset(y = hD * 0.445f).graphicsLayer { alpha = reveal }
                    .clip(RoundedCornerShape(50)).background(Color(0xEA0B3D2E)).border(2.dp, Color(0xFFFFD36B), RoundedCornerShape(50))
                    .clickable(enabled = revealed && !sailing, indication = null, interactionSource = none) { sailing = true }
                    .padding(horizontal = 18.dp, vertical = 5.dp)
            )

            // السفينة: عند الرصيف تتمايل، وعند الضغط تُبحر على المسار
            val p = sailP.value
            val (sx, sy, heading) = seaPoint(p)
            val sailingNow = sailing || p > 0f
            val shipX = if (sailingNow) sx else SEA_PATH[0].first
            val shipY = if (sailingNow) sy else SEA_PATH[0].second + bob.value
            val rot = if (sailingNow) heading * 0.12f + sin(p * 12f) * 1.1f else bob.value * 1.5f
            PctBox(shipX / 100f, shipY / 100f, 0.19f, shipAr, wD, hD, Modifier.graphicsLayer { rotationZ = rot }) {
                Image(painterResource(shipRes), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
            }
        }

        // شريط علوي: رجوع + جواهر + إعادة المشهد
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(onClick = { if (!sailing) onBack() }) { Text("➜") }
            Text(
                "💎 " + fmNum(farm.gems()), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp,
                modifier = Modifier.padding(start = 8.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xAA000000)).padding(horizontal = 12.dp, vertical = 6.dp)
            )
            Box(Modifier.weight(1f))
            FilledTonalButton(onClick = {
                if (!sailing && !introActive) { firstRun = false; introActive = true; revealed = false; runId += 1 }
            }) { Text("🎬") }
        }

        // تعليمة سفلية
        if (revealed && !sailing && !introActive) {
            Text(
                L.t("اضغط على الجزيرة للإبحار"), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp).clip(RoundedCornerShape(12.dp)).background(Color(0x88000000)).padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }

        // المشهد الافتتاحي (ظلام + جمل متتابعة)
        if (ovA > 0.01f) {
            Box(
                Modifier.fillMaxSize().background(Color(0xFF010A1D).copy(alpha = (dawn.value * ovA).coerceIn(0f, 1f)))
                    .clickable(enabled = introActive, indication = null, interactionSource = none) {
                        if (System.currentTimeMillis() - t0 > 1500) finishIntro()
                    },
                contentAlignment = Alignment.Center
            ) {
                val pop = remember(line) { Animatable(0.6f) }
                LaunchedEffect(line) { pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow)) }
                Text(
                    lines[line.coerceIn(0, 2)], color = Color(0xFFFFE9A6), fontWeight = FontWeight.Black, fontSize = 28.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 28.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value; alpha = pop.value.coerceIn(0f, 1f) * ovA }
                )
                Text(
                    L.t("اضغط للمتابعة"), color = Color(0x99FFFFFF), fontWeight = FontWeight.Bold, fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 36.dp)
                )
            }
        }

        // رسالة قصيرة
        msg?.let {
            Text(
                it, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp).clip(RoundedCornerShape(12.dp))
                    .background(Color(0xE608241A)).border(1.5.dp, Color(0xFF7BE36A), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}
