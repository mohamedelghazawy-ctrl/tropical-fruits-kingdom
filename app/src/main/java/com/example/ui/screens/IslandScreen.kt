package com.example.ui.screens

import com.example.i18n.L

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.unit.Dp
import com.example.island.*
import com.example.island.IslandData.BDS
import com.example.island.IslandData.IFAC
import com.example.island.IslandData.WORLD_H
import com.example.island.IslandData.WORLD_W
import com.example.island.IslandData.VIEW_W
import com.example.island.IslandData.VIEW_H
import com.example.island.IslandData.WIN_X
import com.example.island.IslandData.WIN_Y
import com.example.island.IslandData.VIDEO_K
import com.example.island.IslandData.VIDEO_OX
import com.example.island.IslandData.VIDEO_OY
import kotlin.math.max
import kotlin.math.min

private fun fa(n: Int): String = L.digits(n.toString())
private fun fmtMs(ms: Long): String {
    val t = (ms / 1000).coerceAtLeast(0); val h = t / 3600; val m = (t % 3600) / 60; val sec = t % 60
    val raw = if (h > 0) "$h:${m.toString().padStart(2, '0')}:${sec.toString().padStart(2, '0')}" else "$m:${sec.toString().padStart(2, '0')}"
    return L.digits(raw)
}

@Composable
private fun drawableId(name: String): Int {
    val ctx = LocalContext.current
    return remember(name) { ctx.resources.getIdentifier(name, "drawable", ctx.packageName).takeIf { it != 0 } ?: android.R.drawable.ic_menu_gallery }
}

/**
 * شاشة جزيرة القصر. ملاحظة: كُتبت دون إمكانية الترجمة في بيئة التطوير (لا Android SDK) —
 * يجب بناؤها ومراجعتها على Android Studio.
 */
@Composable
fun IslandScreen(
    engine: IslandEngine,
    version: Int,
    onChanged: (block: IslandEngine.() -> Unit) -> Unit,
    onAdSpeedUp: (Int) -> Unit,
    onAdBoat: (Int) -> Unit,
    onAdBuilder: () -> Unit,
    onAdDouble: (Int) -> Unit,
    bagCount: (Item) -> Int,
    onLighthouse: () -> Unit = {},
    onBack: () -> Unit
) {
    @Suppress("UNUSED_EXPRESSION") version
    val now = System.currentTimeMillis()
    var selected by remember { mutableStateOf<Int?>(null) }
    // أي مكافأة إعلانية تمر عبر نافذة الإعلان المكافِئ (تُمنح فقط بعد اكتماله)
    var adReq by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    var scale by remember { mutableFloatStateOf(0f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var viewport by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    val density = LocalDensity.current
    var newsShown by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(version) { val n = engine.takeNews(); if (n.isNotEmpty()) newsShown = (newsShown + n).takeLast(3) }
    LaunchedEffect(newsShown) { if (newsShown.isNotEmpty()) { kotlinx.coroutines.delay(3500); newsShown = emptyList() } }
    var welcome by remember { mutableStateOf<List<Int>>(emptyList()) }
    LaunchedEffect(version) { val nw = engine.newResidents(); if (nw.isNotEmpty()) { welcome = welcome + nw; onChanged { } } }

    BackHandler { if (selected != null) selected = null else onBack() }
    val worldPxW = with(density) { VIEW_W.dp.toPx() }
    val worldPxH = with(density) { VIEW_H.dp.toPx() }

    fun clampPan(p: Offset, k: Float): Offset {
        val w = worldPxW * k; val h = worldPxH * k
        val m = with(density) { 56.dp.toPx() }   // حافة مياه حول الجزيرة
        val x = if (w + 2 * m <= viewport.width) (viewport.width - w) / 2 else p.x.coerceIn(viewport.width - w - m, m)
        val y = if (h + 2 * m <= viewport.height) (viewport.height - h) / 2 else p.y.coerceIn(viewport.height - h - m, m)
        return Offset(x, y)
    }

    Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF1B9CB8), Color(0xFF1590A8), Color(0xFF127F99))))) {
        // العالم (الصورة + المباني) دائمًا LTR كي تتطابق الإحداثيات مع الصورة حتى في الواجهة العربية
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            Modifier.fillMaxSize().onSizeChanged { viewport = it
                if (scale == 0f && it.width > 0) {
                    scale = max(0.34f, max(it.width / worldPxW, it.height / worldPxH))
                    val d = density.density
                    // نبدأ والجزيرة في منتصف الشاشة (مركزها س=700 من عالم الجزيرة) وقمة القصر قرب الأعلى
                    pan = clampPan(Offset(it.width / 2f - (WIN_X + 700f) * d * scale, it.height * 0.12f - (WIN_Y + 280f) * d * scale), scale)
                } }
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, dp_, zoom, _ ->
                        val kMin = max(0.28f, max(viewport.width / worldPxW, viewport.height / worldPxH))
                        val nk = (scale * zoom).coerceIn(kMin, 1.1f)
                        val np = Offset(centroid.x - (centroid.x - pan.x) * nk / scale + dp_.x, centroid.y - (centroid.y - pan.y) * nk / scale + dp_.y)
                        scale = nk; pan = clampPan(np, nk)
                    }
                }
        ) {
            // فيديو البحر والجزيرة: طبقة أصلية تُحرَّك بمصفوفة (setTransform) لتتبع تحريك وتكبير العالم
            if (scale > 0f) com.example.ui.components.WorldVideoLayer(
                resId = com.example.R.raw.island_sea,
                scale = { scale },
                pan = { pan },
                density = density.density,
                videoK = VIDEO_K,
                originX = VIDEO_OX,
                originY = VIDEO_OY
            )
            if (scale > 0f) Box(
                Modifier.wrapContentSize(Alignment.TopStart, unbounded = true).size(VIEW_W.dp, VIEW_H.dp).graphicsLayer {
                    transformOrigin = TransformOrigin(0f, 0f); scaleX = scale; scaleY = scale; translationX = pan.x; translationY = pan.y
                }.clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { selected = null }
            ) {
                // المباني بإحداثيات عالم الجزيرة الأصلية (1400×1875) مُزاحة داخل نافذة الكاميرا
                Box(Modifier.requiredSize(WORLD_W.dp, WORLD_H.dp).offset(x = WIN_X.dp, y = WIN_Y.dp)) {
                    val all = (Sites.ALL.map { it.id } + PALACE).sortedBy { IslandData.POS.getValue(it).second }
                    for (id in all) SiteView(engine, id, selected == id, now) {
                        if (id == Sites.LIGHTHOUSE && engine.s.pal >= 2) onLighthouse() else selected = id
                    }
                    com.example.ui.components.IslandSkyFx()
                }
                // مراكب المرفأ على البحر (بإحداثيات النافذة؛ تتحرك مع الفيديو والعالم)
                if (engine.boatCount() > 0) com.example.ui.components.IslandBoatsFx(
                    count = engine.boatCount(),
                    boatEnd = { i -> engine.s.boats.getOrNull(i)?.end ?: -1L },
                    tripMs = { engine.tripMs() },
                    offX = WIN_X, offY = WIN_Y
                )
            }
        }
        }

        // الشريط العلوي
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalButton(onClick = onBack) { Text("➜") }
            Spacer(Modifier.width(8.dp))
            Chip("💎 ${fa(engine.s.gems)}")
            Spacer(Modifier.width(6.dp))
            Chip("👷 ${fa(engine.s.q.size)}/${fa(engine.builders(now))}")
            Spacer(Modifier.width(6.dp))
            Chip("🏠 ${fa(engine.assigned)}/${fa(engine.residents)}")
        }
        Spacer(Modifier.height(6.dp))
        Chip("🎒 🔨${fa(bagCount(Item.HAMMER))}  🌪️${fa(bagCount(Item.SHUFFLE))}  ⚡${fa(bagCount(Item.ROW))}  🌊${fa(bagCount(Item.COL))}")
        }

        // لوحة تفاصيل المبنى
        selected?.let { id ->
            Surface(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding(),
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp), color = Color(0xE6102A3A), tonalElevation = 6.dp
            ) {
                SiteSheet(
                    engine, id, now, onChanged,
                    onAdSpeedUp = { x -> adReq = L.t("تسريع البناء") to { onAdSpeedUp(x) } },
                    onAdBoat = { x -> adReq = L.t("وصول المركب فورًا") to { onAdBoat(x) } },
                    onAdBuilder = { adReq = L.t("بنّاء إضافي ٢٤ ساعة") to { onAdBuilder() } },
                    onAdDouble = { x -> adReq = L.t("مضاعفة الإنتاج") to { onAdDouble(x) } },
                    bagCount = bagCount
                )
            }
        }
        adReq?.let { req ->
            com.example.ads.AdGateDialog(req.first, onReward = { req.second(); adReq = null }, onCancel = { adReq = null })
        }

        // إشعارات (اكتمال بناء، وصول مراكب…)
        if (newsShown.isNotEmpty()) Box(Modifier.fillMaxSize().statusBarsPadding().padding(top = 170.dp, start = 16.dp, end = 16.dp), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).background(Color(0xE6102A33)).clickable { newsShown = emptyList() }.padding(horizontal = 14.dp, vertical = 10.dp)
            ) { newsShown.forEach { Text(it, color = Color.White, fontSize = 13.sp) } }
        }
        // الترحيب بالسكان الجدد
        welcome.firstOrNull()?.let { idx ->
            AlertDialog(
                onDismissRequest = { welcome = welcome.drop(1) },
                confirmButton = { TextButton(onClick = { welcome = welcome.drop(1) }) { Text(L.t("أهلًا بك! 👋")) } },
                title = { Text(L.t("ساكن جديد يصل إلى الجزيرة")) },
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Image(painterResource(drawableId("resident_$idx")), null, Modifier.size(96.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                        Spacer(Modifier.height(8.dp)); Text(IslandData.RESIDENTS[idx % IslandData.RESIDENTS.size], fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text(L.t("رحّب به — وعيّنه في أحد المباني"), textAlign = TextAlign.Center)
                    }
                }
            )
        }
    }
}

@Composable
private fun Chip(text: String) = Box(Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0xAA000000)).padding(horizontal = 10.dp, vertical = 6.dp)) {
    Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
}

/** مبنى واحد على الجزيرة: صورة مرمَّم/أطلال + اسم + شارات (جاهز / بلا عامل / يُبنى). */
@Composable
private fun SiteView(engine: IslandEngine, id: Int, selected: Boolean, now: Long, onTap: () -> Unit) {
    val (px, py) = IslandData.POS.getValue(id)
    val site = Sites.of(id)
    val built = engine.has(id)
    val building = engine.inQ(id) != null
    val dpX = px * IFAC; val dpY = py * IFAC
    val name = if (id == PALACE) L.t("قصر الملكة") else site.name
    if (id == PALACE) {
        // منطقة اللمس تغطي القصر كله (البرجين والقبة والواجهة) دون الخروج عن شكله — بإحداثيات صورة الجزيرة
        val ms = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        for ((hx, hy, hw, hh) in listOf(
            listOf(432, 75, 114, 490),   // البرج الأيسر
            listOf(812, 75, 118, 490),   // البرج الأيمن
            listOf(546, 130, 268, 430)    // القبة والواجهة والباب
        )) {
            Box(Modifier.offset(x = hx.dp, y = hy.dp).size(hw.dp, hh.dp).clickable(indication = null, interactionSource = ms) { onTap() })
        }
        Tag(name + " ${fa(engine.s.pal)}", dpX, dpY + 12, selected, true)
        return
    }
    val meta = (if (built) IslandData.BMETA else IslandData.RMETA).getValue(id)
    val w = meta.w * BDS * IFAC; val h = meta.h * BDS * IFAC; val off = meta.off * BDS * IFAC
    // المنارة المرمَّمة المضيئة بمجرد وصول القصر للمستوى ٢
    val lit = id == Sites.LIGHTHOUSE && engine.s.pal >= 2
    val res = drawableId((if (built || lit) "isl_b" else "isl_r") + id)
    val dim = site.soon && !lit
    Image(
        painterResource(res), name,
        Modifier.offset(x = (dpX - w / 2).dp, y = (dpY - (h - off)).dp).size(w.dp, h.dp)
            .graphicsLayer { alpha = if (dim) 0.6f else 1f }
            .clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { onTap() }
    )
    Tag(name + if (built) " ${fa(engine.lvOf(id))}" else if (building) " 🚧" else "", dpX, dpY + 6, selected, built)
    val badge = when {
        built && engine.readyList(now).contains(id) -> "!" to Color(0xFFFF5D73)
        built && site.needsWorker && (engine.s.wk[id] ?: 0) == 0 && !engine.workerFree(id) -> "👷" to Color(0xFFF4B942)
        else -> null
    }
    badge?.let { (t, c) -> Box(Modifier.offset(x = (dpX + w / 4).dp, y = (dpY - h / 2).dp).size(22.dp).clip(CircleShape).background(c), contentAlignment = Alignment.Center) { Text(t, fontSize = 12.sp, color = Color.White) } }
}

@Composable
private fun Tag(text: String, cx: Float, y: Float, selected: Boolean, built: Boolean) {
    Box(
        Modifier.offset(x = (cx - 46).dp, y = y.dp).width(92.dp), contentAlignment = Alignment.Center
    ) {
        Text(
            text, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = TextAlign.Center,
            modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(if (built) Color(0xCC08241A) else Color(0xCC3A2A12))
                .then(if (selected) Modifier.border(2.dp, Color(0xFFFFD166), RoundedCornerShape(9.dp)) else Modifier).padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun SiteSheet(
    engine: IslandEngine, id: Int, now: Long,
    onChanged: (IslandEngine.() -> Unit) -> Unit, onAdSpeedUp: (Int) -> Unit, onAdBoat: (Int) -> Unit, onAdBuilder: () -> Unit, onAdDouble: (Int) -> Unit,
    bagCount: (Item) -> Int
) {
    val site = Sites.of(id)
    val lv = engine.lvOf(id)
    val q = engine.inQ(id)
    var pick by remember(id) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().heightIn(max = 470.dp).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        var info by remember(id) { mutableStateOf(false) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                L.f("{0} — المستوى {1}", if (id == PALACE) L.t("قصر الملكة") else site.name, fa(lv)),
                color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, modifier = Modifier.weight(1f)
            )
            if (engine.infoLine(id, 1) != null) {
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(Color(0xFFFFB703)).clickable { info = true },
                    contentAlignment = Alignment.Center
                ) { Text("!", color = Color(0xFF3A2200), fontWeight = FontWeight.Black, fontSize = 18.sp) }
            }
        }
        if (info) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { info = false },
                confirmButton = { TextButton(onClick = { info = false }) { Text(L.t("إغلاق")) } },
                title = { Text(L.f("{0}: الدخل لكل مستوى", site.name), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp) },
                text = {
                    androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 360.dp)) {
                        items((1..site.max).toList()) { l ->
                            val cur = l == lv
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(8.dp))
                                    .background(if (cur) Color(0x33FFB703) else Color.Transparent).padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(L.f("المستوى {0}", fa(l)), fontWeight = if (cur) FontWeight.ExtraBold else FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.width(96.dp))
                                Text(engine.infoLine(id, l) ?: "", fontSize = 14.sp, fontWeight = if (cur) FontWeight.ExtraBold else FontWeight.Normal)
                            }
                        }
                    }
                }
            )
        }
        Text(site.perk, color = Color(0xFFBFE9FF), fontSize = 13.sp)

        // بناء / ترقية
        if (q != null) {
            val total = (q.end - q.start).coerceAtLeast(1)
            LinearProgressIndicator(progress = { ((now - q.start).toFloat() / total).coerceIn(0f, 1f) }, Modifier.fillMaxWidth())
            Text(L.f("🚧 يُبنى… {0}", fmtMs(q.end - now)), color = Color.White)
            com.example.ui.components.AdGlowButton(L.t("شاهد إعلانًا: −٣٠ دقيقة"), { onAdSpeedUp(id) }, Modifier.fillMaxWidth())
        } else {
            val up = engine.canUp(id, now)
            if (!up.maxed && !site.soon) {
                Button(enabled = up.ok, onClick = { onChanged { startBuild(id, System.currentTimeMillis()) } }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (lv == 0) L.t("رمّم") else L.f("ارفع إلى {0}", fa(up.n)))
                    Text("  💎${fa(up.cost)} · ⏱ ${fmtMs(up.ms)}", fontSize = 12.sp)
                }
                if (!up.ok && up.why.isNotEmpty()) Text(up.why, color = Color(0xFFFFD166), fontSize = 13.sp)
                if (up.why == L.t("كل البنّائين مشغولون")) com.example.ui.components.AdGlowButton(L.t("بنّاء إضافي ٢٤ ساعة"), onAdBuilder, Modifier.fillMaxWidth())
            } else if (up.maxed) Text(L.t("بلغ أقصى مستوى ✨"), color = Color(0xFF7FD184))
        }

        if (lv >= 1 && site.needsWorker) {
            val w = engine.workerOf(id)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (w >= 0) {
                    Image(painterResource(drawableId("resident_$w")), null, Modifier.size(40.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                    Text("  ${IslandData.RESIDENTS[w % IslandData.RESIDENTS.size]}", color = Color.White, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onChanged { setWorker(id, -1, System.currentTimeMillis()) } }) { Text(L.t("أزِل العامل")) }
                } else {
                    Text(if (engine.workerFree(id)) L.f("يعمل بلا عامل (حتى المستوى {0})", fa(FREE_MARKET_LV)) else L.t("⚠ لا يوجد عامل"), color = Color(0xFFFFD166), modifier = Modifier.weight(1f))
                    TextButton(onClick = { pick = !pick }) { Text(L.t("عيّن عاملًا")) }
                }
            }
            if (pick) LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(engine.freeResidents()) { r ->
                    Column(Modifier.clickable { onChanged { setWorker(id, r, System.currentTimeMillis()) }; pick = false }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(painterResource(drawableId("resident_$r")), null, Modifier.size(48.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                        Text(IslandData.RESIDENTS[r % IslandData.RESIDENTS.size], color = Color.White, fontSize = 11.sp)
                    }
                }
            }
        }

        if (lv >= 1 && engine.produces(id)) {
            val v = engine.prodVal(id, now); val cap = engine.prodCap(id)
            Text(L.f("المخزون: {0} / {1}", fa(v.toInt()), fa(cap.toInt())), color = Color.White)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = v >= 1 && engine.worked(id), onClick = { onChanged { collect(id, false, System.currentTimeMillis()) } }) { Text(L.t("اجمع")) }
                com.example.ui.components.AdGlowButton(L.t("×٢"), { onAdDouble(id) }, enabled = v >= 1 && engine.worked(id), big = true)
            }
        }
        if (id == Sites.FOUNTAIN && lv >= 1) {
            var msg by remember { mutableStateOf<String?>(null) }
            Button(onClick = {
                onChanged { val r = wish(System.currentTimeMillis(), java.util.TimeZone.getDefault().rawOffset.toLong()); msg = r?.let { (k, a) -> L.f("حصلت على {0} {1}", fa(a), if (k == "gems") "💎" else if (k == "hammer") "🔨" else "🌪️") } ?: L.t("استُخدمت أمنية اليوم، عُد غدًا ✨") }
            }) { Text(L.t("🌠 اطلب أمنية اليوم")) }
            msg?.let { Text(it, color = Color(0xFFFFD166)) }
        }
        if (id == Sites.PORT && lv >= 1) PortPanel(engine, now, onChanged, onAdBoat, bagCount)
    }
}

private fun itemEmoji(it: Item) = when (it) { Item.HAMMER -> "🔨"; Item.SHUFFLE -> "🌪️"; Item.ROW -> "⚡"; Item.COL -> "🌊" }
private fun itemName(it: Item) = when (it) { Item.HAMMER -> L.t("مطرقة"); Item.SHUFFLE -> L.t("إعصار"); Item.ROW -> L.t("برق"); Item.COL -> L.t("موجة") }

@Composable
private fun ItemPick(it: Item, selected: Boolean, enabled: Boolean, count: Int?, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier.clip(shape).background(if (selected) Color(0x6600B4D8) else Color(0x33FFFFFF))
            .border(if (selected) 2.dp else 1.dp, if (selected) Color(0xFF90E0EF) else Color(0x44FFFFFF), shape)
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(itemEmoji(it), fontSize = 20.sp, color = Color.White.copy(alpha = if (enabled) 1f else .4f))
        Text(itemName(it), fontSize = 10.sp, color = Color.White.copy(alpha = if (enabled) 1f else .4f))
        if (count != null) Text("×${fa(count)}", fontSize = 10.sp, color = Color(0xFFFFD166).copy(alpha = if (enabled) 1f else .4f))
    }
}

@Composable
private fun PortPanel(engine: IslandEngine, now: Long, onChanged: (IslandEngine.() -> Unit) -> Unit, onAdBoat: (Int) -> Unit, bagCount: (Item) -> Int) {
    val lv = engine.lvOf(Sites.PORT)
    val qty = engine.tripQty()
    val all = Item.values().toList()
    Text(L.f("⚓ المراكب {0} · حمولة الرحلة {1} قطع · مدة الرحلة {2}", fa(engine.boatCount()), fa(qty), fmtMs(engine.tripMs())), color = Color(0xFFBFE9FF), fontSize = 13.sp)
    if (lv < 20) {
        val nb = engine.boatCount(lv + 1); val nq = engine.tripQty(lv + 1)
        val perks = buildList {
            if (nb > engine.boatCount()) add(L.t("مركب إضافي"))
            if (nq > qty) add(L.f("حمولة {0} قطع", fa(nq)))
            add(L.t("رحلة أسرع"))
        }
        Text(L.f("⬆ المستوى {0}: {1}", fa(lv + 1), perks.joinToString(" · ")), color = Color(0xFF7FD184), fontSize = 12.sp)
    }
    for (i in 0 until engine.boatCount()) {
        val b = engine.s.boats.getOrNull(i)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0x22FFFFFF)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (b != null) {
                val total = engine.tripMs().coerceAtLeast(1)
                val left = (b.end - now).coerceAtLeast(0)
                Text(L.f("⛵ مركب {0} في البحر — يصل بعد {1}", fa(i + 1), fmtMs(left)), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                val route = if (b.sell) "${fa(b.n)}×${itemEmoji(b.give)}  ←  💎${fa(b.n * b.give.sell)}" else "${fa(b.n)}×${itemEmoji(b.give)}  ←  ${fa(b.n)}×${itemEmoji(b.get!!)}"
                Text(route, color = Color(0xFFFFD166), fontSize = 14.sp)
                LinearProgressIndicator(progress = { (1f - left.toFloat() / total).coerceIn(0f, 1f) }, Modifier.fillMaxWidth())
                com.example.ui.components.AdGlowButton(L.t("يصل المركب فورًا"), { onAdBoat(i) }, Modifier.fillMaxWidth())
            } else {
                var mode by remember(i) { mutableStateOf(0) }
                var give by remember(i) { mutableStateOf(Item.HAMMER) }
                var get by remember(i) { mutableStateOf(Item.SHUFFLE) }
                Text(L.f("⛵ مركب {0} جاهز للإبحار", fa(i + 1)), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (mode == 0) Button(onClick = { mode = 0 }) { Text(L.t("💎 بيع")) } else OutlinedButton(onClick = { mode = 0 }) { Text(L.t("💎 بيع")) }
                    if (mode == 1) Button(onClick = { mode = 1 }) { Text(L.t("🔄 تبادل")) } else OutlinedButton(onClick = { mode = 1 }) { Text(L.t("🔄 تبادل")) }
                }
                Text(if (mode == 0) L.f("اختر ما تبيعه ({0} قطع في الرحلة):", fa(qty)) else L.t("أعطِ:"), color = Color(0xFFBFE9FF), fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (it in all) ItemPick(it, give == it, bagCount(it) >= qty, bagCount(it)) { give = it; if (get == it) get = all.first { x -> x != it } }
                }
                if (mode == 1) {
                    Text(L.t("خذ بدلها:"), color = Color(0xFFBFE9FF), fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (it in all) ItemPick(it, get == it, it != give, null) { get = it }
                    }
                }
                val canGo = bagCount(give) >= qty && (mode == 0 || get != give)
                Button(
                    enabled = canGo, modifier = Modifier.fillMaxWidth(),
                    onClick = { onChanged { if (mode == 0) boatGo(i, true, give, null, qty, System.currentTimeMillis()) else boatGo(i, false, give, get, qty, System.currentTimeMillis()) } }
                ) {
                    Text(if (mode == 0) L.f("أبحر: {0}×{1} ← 💎{2}", fa(qty), itemEmoji(give), fa(qty * give.sell)) else L.f("أبحر: {0}×{1} ← {2}×{3}", fa(qty), itemEmoji(give), fa(qty), itemEmoji(get)))
                }
                if (bagCount(give) < qty) Text(L.f("ينقصك {0} من {1} في الحقيبة", fa(qty - bagCount(give)), itemName(give)), color = Color(0xFFFFD166), fontSize = 12.sp)
            }
        }
    }
}
