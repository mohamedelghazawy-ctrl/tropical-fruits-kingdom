package com.example.farm

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * محرّك جزيرة الفاكهة (المنارة): Kotlin نقي، مطابق لنسخة الويب (farm.js).
 * أنواع المحاصيل بحسب ترتيب FruitType: 0 أناناس 1 دراجون 2 بطيخ 3 مانجو 4 جوز هند 5 كيوي 6 فراولة.
 * الأرقام للضبط وليست نهائية. الجواهر في محرّك الجزيرة، فنمرّر دوال القراءة والإضافة.
 */
const val FARM_MIN = 60_000L
const val FARM_PLOTS = 6
const val FARM_FREE_PLOTS = 3
const val FARM_MAX_PLOT_LV = 15
const val FARM_MAX_STORE_LV = 15
const val FARM_SEED_FRUITS = 5
const val FARM_AD_MS = 30 * FARM_MIN
const val FARM_WIN_BOOST_MS = 10 * FARM_MIN
val FARM_PLOT_UNLOCK = intArrayOf(0, 0, 0, 80, 160, 260)

data class Crop(val growMin: Int, val yield: Int, val sell: Int)

val FARM_CROPS = listOf(
    Crop(120, 5, 2), Crop(360, 14, 4), Crop(180, 7, 2), Crop(240, 10, 3),
    Crop(480, 20, 6), Crop(45, 3, 1), Crop(20, 2, 1)
)

enum class PlotState { LOCKED, EMPTY, GROWING, READY, UPGRADING }

class Plot(var open: Boolean = false, var lv: Int = 1, var crop: Int = -1, var start: Long = 0L, var end: Long = 0L, var up: Long = 0L)

/** نتيجة الحصاد: full = المخزن لا يتسع (لا يُحصد شيء). */
data class HarvestResult(val crop: Int, val got: Int, val full: Boolean)

private fun r5(n: Double): Int = max(5, ((n / 5.0).roundToInt()) * 5)

class FarmEngine(
    private val gemsGet: () -> Int,
    private val gemsAdd: (Int) -> Unit,
    private val palGet: () -> Int
) {
    var cut = false
    var tut = 0           // 0 لم يزرع بعد · 1 زرع (أول حصاد ٣ ثوانٍ) · 2 حصد
    var storeLv = 1
    var storeUp = 0L
    val plots = MutableList(FARM_PLOTS) { Plot(open = it < FARM_FREE_PLOTS) }
    val seeds = IntArray(7)
    val store = IntArray(7)

    fun unlocked(): Boolean = palGet() >= 2
    fun gems(): Int = gemsGet()

    fun plotYield(crop: Int, lv: Int): Int = max(1, floor(FARM_CROPS[crop].yield * (1 + 0.25 * (lv - 1))).toInt())
    fun plotUpCost(lv: Int): Int = r5(40 * 1.35.pow(lv - 1))
    fun plotUpMs(lv: Int): Long = (10 * FARM_MIN * 1.6.pow(lv - 1)).roundToLong()
    fun storeCap(lv: Int): Int = 150 + 100 * (lv - 1)
    fun storeUpCost(lv: Int): Int = r5(60 * 1.5.pow(lv - 1))
    fun storeUpMs(lv: Int): Long = (15 * FARM_MIN * 1.6.pow(lv - 1)).roundToLong()
    fun finishCost(ms: Long): Int = max(1, ceil(ms / (10.0 * FARM_MIN)).toInt())
    fun seedsForGoal(goal: Int): Int = max(1, (goal.toDouble() / FARM_SEED_FRUITS).roundToInt())
    fun houseLook(): Int = if (storeLv >= 11) 3 else if (storeLv >= 6) 2 else 1

    fun stateOf(p: Plot, now: Long): PlotState = when {
        !p.open -> PlotState.LOCKED
        p.up > now -> PlotState.UPGRADING
        p.crop < 0 -> PlotState.EMPTY
        now >= p.end -> PlotState.READY
        else -> PlotState.GROWING
    }

    /** يُنهي الترقيات المنتهية. يعيد true لو تغيّر شيء. */
    fun tick(now: Long): Boolean {
        var ch = false
        for (p in plots) if (p.up != 0L && p.up <= now) { p.up = 0L; p.lv++; ch = true }
        if (storeUp != 0L && storeUp <= now) { storeUp = 0L; storeLv++; ch = true }
        return ch
    }

    private fun spend(n: Int): Boolean { if (gemsGet() < n) return false; gemsAdd(-n); return true }

    fun addSeeds(type: Int, n: Int) { if (type in 0..6) seeds[type] += n }

    /** هدية أول فتح للمنارة: بذور فراولة وكيوي. */
    fun firstOpen(): Boolean { if (cut) return false; cut = true; seeds[6] += 3; seeds[5] += 1; return true }

    fun plant(i: Int, crop: Int, now: Long): Boolean {
        val p = plots[i]
        if (stateOf(p, now) != PlotState.EMPTY || seeds[crop] < 1) return false
        seeds[crop]--; p.crop = crop; p.start = now
        val ms = if (tut == 0) 3000L else FARM_CROPS[crop].growMin * FARM_MIN   // أول زراعة تنضج في ٣ ثوانٍ كخطوة تعريفية
        p.end = now + ms; if (tut == 0) tut = 1
        return true
    }

    fun capLeft(crop: Int): Int = max(0, storeCap(storeLv) - store[crop])

    fun harvest(i: Int, now: Long): HarvestResult? {
        val p = plots[i]
        if (stateOf(p, now) != PlotState.READY) return null
        val c = p.crop; val q = plotYield(c, p.lv)
        if (q > capLeft(c)) return HarvestResult(c, 0, true)
        store[c] += q; p.crop = -1; p.start = 0L; p.end = 0L
        if (tut == 1) tut = 2
        return HarvestResult(c, q, false)
    }

    /** يبيع كل ما في المخزن من هذا المحصول ويعيد الجواهر. */
    fun sellAll(crop: Int): Int {
        val n = store[crop]; if (n < 1) return 0
        store[crop] = 0; val g = n * FARM_CROPS[crop].sell; gemsAdd(g); return g
    }
    fun sellValue(crop: Int): Int = store[crop] * FARM_CROPS[crop].sell

    fun startPlotUp(i: Int, now: Long): Boolean {
        val p = plots[i]
        if (stateOf(p, now) != PlotState.EMPTY || p.lv >= FARM_MAX_PLOT_LV) return false
        if (!spend(plotUpCost(p.lv))) return false
        p.up = now + plotUpMs(p.lv); return true
    }
    fun startStoreUp(now: Long): Boolean {
        if (storeUp != 0L || storeLv >= FARM_MAX_STORE_LV) return false
        if (!spend(storeUpCost(storeLv))) return false
        storeUp = now + storeUpMs(storeLv); return true
    }
    fun unlockPlot(i: Int): Boolean {
        val p = plots[i]; if (p.open || !spend(FARM_PLOT_UNLOCK[i])) return false
        p.open = true; return true
    }
    fun speedPlotAd(i: Int) { val p = plots[i]; if (p.up != 0L) p.up -= FARM_AD_MS else if (p.crop >= 0) p.end -= FARM_AD_MS }
    fun speedStoreAd() { if (storeUp != 0L) storeUp -= FARM_AD_MS }
    fun finishPlot(i: Int, now: Long): Boolean {
        val p = plots[i]; val ms = (if (p.up != 0L) p.up else p.end) - now
        if (ms <= 0) return true
        if (!spend(finishCost(ms))) return false
        if (p.up != 0L) p.up = now else p.end = now
        return true
    }
    fun finishStore(now: Long): Boolean {
        val ms = storeUp - now; if (ms <= 0) return true
        if (!spend(finishCost(ms))) return false
        storeUp = now; return true
    }

    /** فوز بمرحلة: نسيم الجزيرة يسرّع كل المحاصيل النامية. يعيد عدد الأراضي المسرَّعة. */
    fun onWin(now: Long): Int {
        if (!unlocked()) return 0
        var n = 0
        for (p in plots) if (p.crop >= 0 && p.end > now) { p.end -= FARM_WIN_BOOST_MS; n++ }
        return n
    }

    fun encode(): String {
        val sb = StringBuilder()
        sb.append("1;").append(if (cut) 1 else 0).append(';').append(tut).append(';').append(storeLv).append(';').append(storeUp).append(';')
        sb.append(seeds.joinToString(",")).append(';').append(store.joinToString(",")).append(';')
        sb.append(plots.joinToString("|") { "${if (it.open) 1 else 0},${it.lv},${it.crop},${it.start},${it.end},${it.up}" })
        return sb.toString()
    }

    companion object {
        fun decode(text: String, gemsGet: () -> Int, gemsAdd: (Int) -> Unit, palGet: () -> Int): FarmEngine {
            val f = FarmEngine(gemsGet, gemsAdd, palGet)
            try {
                val a = text.split(";")
                if (a.size >= 8 && a[0] == "1") {
                    f.cut = a[1] == "1"; f.tut = a[2].toInt(); f.storeLv = a[3].toInt(); f.storeUp = a[4].toLong()
                    a[5].split(",").forEachIndexed { i, s -> if (i < 7) f.seeds[i] = s.toInt() }
                    a[6].split(",").forEachIndexed { i, s -> if (i < 7) f.store[i] = s.toInt() }
                    a[7].split("|").forEachIndexed { i, s ->
                        if (i < FARM_PLOTS) {
                            val b = s.split(",")
                            f.plots[i] = Plot(b[0] == "1", b[1].toInt(), b[2].toInt(), b[3].toLong(), b[4].toLong(), b[5].toLong())
                        }
                    }
                }
            } catch (e: Exception) { /* ملف تالف: نبدأ من جديد */ return FarmEngine(gemsGet, gemsAdd, palGet) }
            return f
        }
    }
}
