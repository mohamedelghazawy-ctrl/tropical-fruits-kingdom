package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.farm.FARM_CROPS
import com.example.farm.FARM_MAX_PLOT_LV
import com.example.farm.FARM_MAX_STORE_LV
import com.example.farm.FARM_MIN
import com.example.farm.FARM_PLOTS
import com.example.farm.FARM_PLOT_UNLOCK
import com.example.farm.FarmEngine
import com.example.farm.PlotState
import com.example.i18n.L
import com.example.model.FruitType
import com.example.ui.components.FruitComposable
import kotlinx.coroutines.delay

// مواضع الأراضي الستة على خلفية الجزيرة (نسب من عالم ١٠٠٠×١٧٧٨) — مركز كل أرض
private val PLOT_POS = listOf(
    0.44f to 0.43f, 0.69f to 0.47f, 0.27f to 0.50f, 0.53f to 0.525f, 0.37f to 0.60f, 0.64f to 0.60f
)
private const val PLOT_W = 0.27f
private const val HOUSE_X = 0.34f
private const val HOUSE_Y = 0.315f
private const val HOUSE_W = 0.34f
private const val SHIP_X = 0.29f
private const val SHIP_Y = 0.80f
private const val SHIP_W = 0.36f

private sealed class FarmDlg {
    class Seeds(val i: Int) : FarmDlg()
    class Progress(val i: Int) : FarmDlg()
    class Unlock(val i: Int) : FarmDlg()
    object Store : FarmDlg()
}

private fun cropName(c: Int): String = FruitType.values()[c].arabicName

/** جزيرة الفاكهة: ٦ أراضٍ ومخزن واحد وسفينة، وشريط بذور أسفل الشاشة. */
@Composable
fun FarmScreen(
    farm: FarmEngine,
    version: Int,
    onChanged: () -> Unit,
    onBack: () -> Unit
) {
    @Suppress("UNUSED_EXPRESSION") version
    BackHandler { onBack() }

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var dlg by remember { mutableStateOf<FarmDlg?>(null) }
    var toast by remember { mutableStateOf<String?>(null) }
    var toastId by remember { mutableLongStateOf(0L) }
    var adReq by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    val none = remember { MutableInteractionSource() }
    val u = LocalConfiguration.current.screenWidthDp / 100f

    fun say(m: String) { toast = m; toastId = System.nanoTime() }

    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            if (farm.tick(now)) onChanged()
            delay(500)
        }
    }
    LaunchedEffect(toastId) { if (toast != null) { delay(2200); toast = null } }
    LaunchedEffect(Unit) { if (farm.tut == 0) { delay(500); say("👆 " + L.t("اضغط على أرض فارغة لزراعة بذرة")) } }

    val inf = rememberInfiniteTransition(label = "farm")
    val sway = inf.animateFloat(-2.5f, 2.5f, infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Reverse), label = "sway")
    val hop = inf.animateFloat(0f, 1f, infiniteRepeatable(tween(350, easing = LinearEasing), RepeatMode.Reverse), label = "hop")
    val bobY = inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1000, easing = LinearEasing), RepeatMode.Reverse), label = "bob")

    fun harvest(i: Int) {
        val r = farm.harvest(i, now) ?: return
        if (r.full) {
            say("📦 " + L.t("المخزن ممتلئ! لا يمكن الحصاد"))
            dlg = FarmDlg.Store
            return
        }
        onChanged()
        say("+" + fmNum(r.got) + " " + cropName(r.crop))
    }

    fun onPlot(i: Int) {
        when (farm.stateOf(farm.plots[i], now)) {
            PlotState.READY -> harvest(i)
            PlotState.LOCKED -> dlg = FarmDlg.Unlock(i)
            PlotState.EMPTY -> dlg = FarmDlg.Seeds(i)
            else -> dlg = FarmDlg.Progress(i)
        }
    }

    val bgRes = fmRes("fm_isl"); val emptyRes = fmRes("fm_plot_empty"); val sproutRes = fmRes("fm_plot_sprout")
    val plotAr = fmRatio(emptyRes)
    val shipRes = fmRes("fm_ship"); val shipAr = fmRatio(shipRes)
    val houseRes = fmRes("fm_house_" + farm.houseLook()); val houseAr = fmRatio(houseRes)

    Box(Modifier.fillMaxSize().background(Color(0xFF0A5D78))) {
        CoverWorld(1000f, 1778f, Modifier.fillMaxSize()) { wD, hD ->
            Image(painterResource(bgRes), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)

            // المخزن (مبنى واحد لكل الأراضي)
            PctBox(HOUSE_X, HOUSE_Y, HOUSE_W, houseAr, wD, hD, Modifier.zIndex(2f).clickable(indication = null, interactionSource = none) { dlg = FarmDlg.Store }) { bw ->
                Image(painterResource(houseRes), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                LevelTag(farm.storeLv, bw, u)
                if (farm.storeUp > now) Pill("🔨 " + fmClock(farm.storeUp - now), Color(0xFF5FB8FF), u, Modifier.align(Alignment.TopCenter).offset(y = bw * 0.02f))
            }

            // السفينة عند الرصيف (للزينة فقط)
            PctBox(SHIP_X, SHIP_Y, SHIP_W, shipAr, wD, hD, Modifier.zIndex(2f).graphicsLayer { translationY = -bobY.value * 6f }) {
                Image(painterResource(shipRes), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
            }

            // الأراضي (الأبعد أولًا ثم الأقرب)
            for (i in 0 until FARM_PLOTS) {
                val p = farm.plots[i]
                val st = farm.stateOf(p, now)
                val (x, y) = PLOT_POS[i]
                val img = when (st) {
                    PlotState.GROWING -> sproutRes
                    PlotState.READY -> fmRes("fm_plot_" + p.crop)
                    else -> emptyRes
                }
                val dim = if (st == PlotState.LOCKED) 0.5f else if (st == PlotState.UPGRADING) 0.7f else 1f
                PctBox(x, y, PLOT_W, plotAr, wD, hD, Modifier.zIndex(y * 10f).clickable(indication = null, interactionSource = none) { onPlot(i) }) { bw ->
                    val bh = bw / plotAr
                    Image(
                        painterResource(img), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds,
                        colorFilter = if (dim < 1f) ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                            dim, 0f, 0f, 0f, 0f, 0f, dim, 0f, 0f, 0f, 0f, 0f, dim, 0f, 0f, 0f, 0f, 0f, 1f, 0f
                        ))) else null
                    )
                    // الفتاة المرتبطة بالمحصول
                    if (st == PlotState.GROWING || st == PlotState.READY) {
                        val gRes = fmRes("fm_girl_" + p.crop)
                        val gAr = fmRatio(gRes)
                        val gw = bw * 0.25f
                        Image(
                            painterResource(gRes), null,
                            Modifier.align(Alignment.BottomStart).offset(x = -bw * 0.08f, y = -bh * 0.12f).requiredSize(gw, gw / gAr)
                                .graphicsLayer {
                                    transformOrigin = TransformOrigin(0.5f, 1f)
                                    if (st == PlotState.READY) translationY = -hop.value * 10f else rotationZ = sway.value
                                },
                            contentScale = ContentScale.FillBounds
                        )
                    }
                    if (st == PlotState.READY) {
                        Box(
                            Modifier.align(Alignment.TopCenter).offset(y = -bh * 0.14f + (-bobY.value * 3f).dp).size(bw * 0.2f).clip(CircleShape)
                                .background(Color(0xDDFFFFFF)).border(2.dp, Color(0xFFFFD36B), CircleShape),
                            contentAlignment = Alignment.Center
                        ) { FruitComposable(fruitType = FruitType.values()[p.crop], modifier = Modifier.size(bw * 0.16f)) }
                    }
                    if (st == PlotState.GROWING) Pill("⏱ " + fmClock(p.end - now), Color(0xFFFFD36B), u, Modifier.align(Alignment.TopCenter).offset(y = bh * 0.04f))
                    if (st == PlotState.UPGRADING) Pill("🔨 " + fmClock(p.up - now), Color(0xFF5FB8FF), u, Modifier.align(Alignment.TopCenter).offset(y = bh * 0.04f))
                    if (st == PlotState.LOCKED) {
                        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🔒", fontSize = (u * 7f).sp)
                            Text(
                                "💎 " + fmNum(FARM_PLOT_UNLOCK[i]), color = Color(0xFFFFE28A), fontWeight = FontWeight.ExtraBold, fontSize = (u * 3.8f).sp,
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xBB000000)).padding(horizontal = 8.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (st != PlotState.LOCKED) LevelTag(p.lv, bw, u)
                    // يد تعليمية: أول زراعة ثم أول حصاد
                    if ((farm.tut == 0 && st == PlotState.EMPTY && i == 0) || (farm.tut == 1 && st == PlotState.READY)) {
                        Text("👆", fontSize = (u * 11f).sp, modifier = Modifier.align(Alignment.TopCenter).offset(y = -bh * 0.3f + (bobY.value * 8f).dp))
                    }
                }
            }
        }

        // شريط علوي: رجوع + جواهر
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalButton(onClick = onBack) { Text("➜") }
            Text(
                "💎 " + fmNum(farm.gems()), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = (u * 3.8f).sp,
                modifier = Modifier.padding(start = 8.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xAA000000)).padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        // شريط البذور أسفل الشاشة
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
        ) {
            for (c in 0 until 7) {
                val n = farm.seeds[c]
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Color(0xCC0B3D2E))
                        .border(1.5.dp, Color(0x88FFD36B), RoundedCornerShape(12.dp)).padding(3.dp)
                        .graphicsLayer { alpha = if (n > 0) 1f else 0.45f }
                        .clickable(indication = null, interactionSource = none) { say("🌱 " + cropName(c) + " · " + fmNum(n)) }
                ) {
                    Image(painterResource(fmRes("fm_seed_$c")), null, Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
                    Text(
                        fmNum(n), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = (u * 3.6f).sp,
                        modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-6).dp).clip(CircleShape).background(Color(0xFFE76F51)).padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
        }

        // رسالة قصيرة
        toast?.let {
            Text(
                it, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = (u * 4f).sp, textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).offset(y = (-120).dp).clip(RoundedCornerShape(14.dp)).background(Color(0xE608241A))
                    .border(1.5.dp, Color(0xFFFFD36B), RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
    }

    // ───── النوافذ ─────
    val close = { dlg = null }
    when (val d = dlg) {
        is FarmDlg.Seeds -> SeedsDialog(farm, d.i, now, u, ::say, onClose = close, onChanged = onChanged)
        is FarmDlg.Progress -> ProgressDialog(farm, d.i, now, onClose = close, onChanged = onChanged, say = ::say,
            ask = { title, act -> adReq = title to act })
        is FarmDlg.Unlock -> UnlockDialog(farm, d.i, onClose = close, onChanged = onChanged, say = ::say)
        FarmDlg.Store -> StoreDialog(farm, now, u, onClose = close, onChanged = onChanged, say = ::say,
            ask = { title, act -> adReq = title to act })
        null -> {}
    }
    adReq?.let { req ->
        com.example.ads.AdGateDialog(req.first, onReward = { req.second(); adReq = null }, onCancel = { adReq = null })
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.LevelTag(lv: Int, bw: Dp, u: Float) {
    Text(
        fmNum(lv), color = Color(0xFF3A2200), fontWeight = FontWeight.Black, fontSize = (u * 3.6f).sp, textAlign = TextAlign.Center,
        modifier = Modifier.align(Alignment.BottomEnd).offset(x = -bw * 0.06f, y = -bw * 0.03f).size(bw * 0.2f.coerceAtLeast(0.2f))
            .clip(CircleShape).background(Color(0xFFFFB703)).border(2.dp, Color.White, CircleShape)
            .padding(top = 2.dp)
    )
}

@Composable
private fun Pill(text: String, border: Color, u: Float, modifier: Modifier) {
    Text(
        text, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = (u * 3.6f).sp, maxLines = 1,
        modifier = modifier.clip(RoundedCornerShape(50)).background(Color(0xCC000000)).border(1.5.dp, border, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 1.dp)
    )
}

@Composable
private fun DlgTitle(text: String) {
    Text(text, color = Color(0xFFFFE28A), fontWeight = FontWeight.Black, fontSize = 18.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 6.dp))
}

@Composable
private fun DlgText(text: String, modifier: Modifier = Modifier) {
    Text(text, color = Color(0xFFD9F5E6), fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = modifier.padding(vertical = 3.dp))
}

@Composable
private fun TimeBar(frac: Float, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(50)).background(Color(0x66000000))) {
        Box(Modifier.fillMaxWidth(frac.coerceIn(0f, 1f)).height(12.dp).background(Color(0xFF7BE36A)))
    }
}

// ───── اختيار البذرة وترقية الأرض ─────
@Composable
private fun SeedsDialog(farm: FarmEngine, i: Int, now: Long, u: Float, say: (String) -> Unit, onClose: () -> Unit, onChanged: () -> Unit) {
    val p = farm.plots[i]
    FmDialog(onClose) {
        DlgTitle(L.f("أرض {0}", fmNum(i + 1)) + " · " + L.f("المستوى {0}", fmNum(p.lv)))
        if (farm.seeds.any { it > 0 }) {
            DlgText(L.t("اختر بذرة لزراعتها"))
            for (r in 0 until 3) {
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (k in 0 until 3) {
                        val c = r * 3 + k
                        if (c >= 7) { Box(Modifier.weight(1f)); continue }
                        val n = farm.seeds[c]
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Color(0x55000000))
                                .border(1.dp, Color(0x66FFD36B), RoundedCornerShape(12.dp)).padding(4.dp)
                                .graphicsLayer { alpha = if (n > 0) 1f else 0.45f }
                                .clickable {
                                    if (n < 1) say(L.t("لا توجد بذور من هذا النوع"))
                                    else if (farm.plant(i, c, System.currentTimeMillis())) {
                                        onClose(); onChanged()
                                        if (farm.tut == 1) say("⏱ " + L.t("أول محصول ينضج بعد ٣ ثوانٍ!"))
                                    }
                                },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(painterResource(fmRes("fm_seed_$c")), null, Modifier.height(46.dp), contentScale = ContentScale.Fit)
                            Text(cropName(c), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, maxLines = 1)
                            Text("🌱 " + fmNum(n), color = Color(0xFFD9F5E6), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("⏱ " + fmDur(FARM_CROPS[c].growMin * FARM_MIN), color = Color(0xFFD9F5E6), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(L.f("الحصاد: {0}", fmNum(farm.plotYield(c, p.lv))), color = Color(0xFFFFE28A), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        } else {
            DlgText(L.t("لا توجد بذور. اجمع الفواكه المطلوبة في المراحل لتحصل على بذور."))
        }
        if (p.lv < FARM_MAX_PLOT_LV) {
            FmBtn(
                "⬆ " + L.t("ترقية الأرض") + " · 💎 " + fmNum(farm.plotUpCost(p.lv)) + " · ⏱ " + fmDur(farm.plotUpMs(p.lv)),
                onClick = {
                    if (farm.startPlotUp(i, System.currentTimeMillis())) { onClose(); onChanged() } else say(L.t("ينقصك جواهر"))
                },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp), color = Color(0xFF2A8AA8)
            )
        }
        FmBtn(L.t("إغلاق"), onClose, Modifier.fillMaxWidth().padding(top = 6.dp), color = Color(0xFF6B7A75))
    }
}

// ───── تقدّم النمو/الترقية: تسريع بإعلان أو بجواهر ─────
@Composable
private fun ProgressDialog(farm: FarmEngine, i: Int, now: Long, onClose: () -> Unit, onChanged: () -> Unit, say: (String) -> Unit, ask: (String, () -> Unit) -> Unit) {
    val p = farm.plots[i]
    val upg = farm.stateOf(p, now) == PlotState.UPGRADING
    val end = if (upg) p.up else p.end
    val ms = end - now
    if (ms <= 0 || (!upg && p.crop < 0)) { LaunchedEffect(Unit) { onClose() }; return }
    val total = if (upg) farm.plotUpMs(p.lv) else FARM_CROPS[p.crop].growMin * FARM_MIN
    FmDialog(onClose) {
        DlgTitle(if (upg) L.f("ترقية الأرض {0} إلى المستوى {1}", fmNum(i + 1), fmNum(p.lv + 1)) else L.f("{0} ينمو", cropName(p.crop)))
        TimeBar(1f - ms.toFloat() / total.toFloat())
        DlgText("⏱ " + fmClock(ms))
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FmBtn("📺 " + L.t("−٣٠ دقيقة"), {
                ask(L.t("شاهد الإعلان لتسريع الوقت")) { farm.speedPlotAd(i); onChanged() }
            }, Modifier.weight(1f), color = Color(0xFF8E44AD))
            FmBtn("💎 " + fmNum(farm.finishCost(ms)) + " · " + L.t("أكمل الآن"), {
                if (farm.finishPlot(i, System.currentTimeMillis())) { onClose(); onChanged() } else say(L.t("ينقصك جواهر"))
            }, Modifier.weight(1f), color = Color(0xFF2E9E5B))
        }
        FmBtn(L.t("إغلاق"), onClose, Modifier.fillMaxWidth().padding(top = 6.dp), color = Color(0xFF6B7A75))
    }
}

// ───── فتح أرض بالجواهر ─────
@Composable
private fun UnlockDialog(farm: FarmEngine, i: Int, onClose: () -> Unit, onChanged: () -> Unit, say: (String) -> Unit) {
    val cost = FARM_PLOT_UNLOCK[i]
    FmDialog(onClose) {
        DlgTitle("🔒 " + L.f("أرض {0}", fmNum(i + 1)))
        DlgText(L.f("افتح هذه الأرض مقابل {0} جوهرة", fmNum(cost)))
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FmBtn("💎 " + fmNum(cost), {
                if (farm.unlockPlot(i)) { onClose(); onChanged() } else say(L.t("ينقصك جواهر"))
            }, Modifier.weight(1f), color = Color(0xFF2E9E5B))
            FmBtn(L.t("إغلاق"), onClose, Modifier.weight(1f), color = Color(0xFF6B7A75))
        }
    }
}

// ───── المخزن: صفّان من ٢ فاكهة، وزر البيع، وترقية المخزن ─────
@Composable
private fun StoreDialog(farm: FarmEngine, now: Long, u: Float, onClose: () -> Unit, onChanged: () -> Unit, say: (String) -> Unit, ask: (String, () -> Unit) -> Unit) {
    val cap = farm.storeCap(farm.storeLv)
    val upg = farm.storeUp > now
    FmDialog(onClose) {
        DlgTitle("📦 " + L.t("المخزن") + " · " + L.f("المستوى {0}", fmNum(farm.storeLv)))
        DlgText(L.f("السعة لكل محصول: {0}", fmNum(cap)) + "\n" + L.t("زر «بيع» يبيع كل ما في المخزن من هذه الفاكهة مقابل جواهر"))
        for (r in 0 until 4) {
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (k in 0 until 2) {
                    val c = r * 2 + k
                    if (c >= 7) {
                        // الخانة الثامنة: ترقية المخزن
                        Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            if (!upg && farm.storeLv < FARM_MAX_STORE_LV) {
                                FmBtn(
                                    "⬆ " + L.t("ترقية المخزن") + "\n💎 " + fmNum(farm.storeUpCost(farm.storeLv)) + " · ⏱ " + fmDur(farm.storeUpMs(farm.storeLv)),
                                    onClick = {
                                        if (farm.startStoreUp(System.currentTimeMillis())) { onClose(); onChanged() } else say(L.t("ينقصك جواهر"))
                                    },
                                    modifier = Modifier.fillMaxWidth(), color = Color(0xFF2A8AA8)
                                )
                            }
                        }
                        continue
                    }
                    val n = farm.store[c]
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Color(0x55000000))
                            .border(1.dp, Color(0x66FFD36B), RoundedCornerShape(12.dp)).padding(5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FruitComposable(fruitType = FruitType.values()[c], modifier = Modifier.size(28.dp))
                            Text(cropName(c), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1, modifier = Modifier.padding(start = 4.dp))
                        }
                        TimeBar(n.toFloat() / cap.toFloat(), Modifier.padding(vertical = 3.dp))
                        Text(fmNum(n) + "/" + fmNum(cap) + " · 🌱 " + fmNum(farm.seeds[c]), color = Color(0xFFD9F5E6), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        FmBtn(
                            L.t("بيع") + " 💎 " + fmNum(farm.sellValue(c)),
                            onClick = {
                                val g = farm.sellAll(c)
                                if (g > 0) { onChanged(); say("💎 +" + fmNum(g)) }
                            },
                            modifier = Modifier.fillMaxWidth().padding(top = 3.dp), color = Color(0xFF2E9E5B), enabled = n > 0
                        )
                    }
                }
            }
        }
        if (upg) {
            val ms = farm.storeUp - now
            DlgText("🔨 " + L.t("جارٍ ترقية المخزن") + " ⏱ " + fmClock(ms))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FmBtn("📺 " + L.t("−٣٠ دقيقة"), {
                    ask(L.t("شاهد الإعلان لتسريع الوقت")) { farm.speedStoreAd(); onChanged() }
                }, Modifier.weight(1f), color = Color(0xFF8E44AD))
                FmBtn("💎 " + fmNum(farm.finishCost(ms)) + " · " + L.t("أكمل الآن"), {
                    if (farm.finishStore(System.currentTimeMillis())) { onChanged() } else say(L.t("ينقصك جواهر"))
                }, Modifier.weight(1f), color = Color(0xFF2E9E5B))
            }
        }
        FmBtn(L.t("إغلاق"), onClose, Modifier.fillMaxWidth().padding(top = 6.dp), color = Color(0xFF6B7A75))
    }
}
