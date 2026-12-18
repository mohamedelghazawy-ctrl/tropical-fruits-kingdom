package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.i18n.L
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToLong

/** رقم بحسب لغة اللعبة (٠١٢ أو 012). */
internal fun fmNum(n: Int): String = L.digits(n.toString())

/** مدة بالدقائق/الساعات: «٣٠ د» أو «٢ س ١٥ د». */
internal fun fmDur(ms: Long): String {
    val m = (ms / 60000.0).roundToLong()
    return if (m >= 60) L.f("{0} س {1} د", fmNum((m / 60).toInt()), fmNum((m % 60).toInt())) else L.f("{0} د", fmNum(m.toInt()))
}

/** عدّاد: ساعات:دقائق:ثوانٍ أو دقائق:ثوانٍ. */
internal fun fmClock(ms: Long): String {
    val s = max(0L, ceil(ms / 1000.0).toLong())
    val h = s / 3600; val m = (s % 3600) / 60; val sec = s % 60
    fun p(x: Long) = if (x < 10) "0$x" else "$x"
    return L.digits(if (h > 0) "$h:${p(m)}:${p(sec)}" else "${p(m)}:${p(sec)}")
}

/** نسبة عرض/ارتفاع صورة drawable. */
@Composable
internal fun fmRatio(res: Int): Float {
    val p = painterResource(res)
    val s = p.intrinsicSize
    return if (s.isSpecified && s.height > 0f) s.width / s.height else 1f
}

@Composable
internal fun fmRes(name: String): Int {
    val ctx = LocalContext.current
    return remember(name) { ctx.resources.getIdentifier(name, "drawable", ctx.packageName).takeIf { it != 0 } ?: android.R.drawable.ic_menu_gallery }
}

/**
 * عالم بنسبة ثابتة يملأ الشاشة بأسلوب "cover" (يُقصّ الزائد) ويُرسم دائمًا LTR كي تتطابق الإحداثيات مع الصورة.
 * content تستقبل عرض وارتفاع العالم بالـ dp.
 */
@Composable
internal fun CoverWorld(wUnits: Float, hUnits: Float, modifier: Modifier = Modifier, content: @Composable BoxScope.(Dp, Dp) -> Unit) {
    BoxWithConstraints(modifier.then(Modifier.clipToBounds())) {
        val k = max(maxWidth.value / wUnits, maxHeight.value / hUnits)
        val wD = (wUnits * k).dp
        val hD = (hUnits * k).dp
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(Modifier.align(androidx.compose.ui.Alignment.Center).requiredSize(wD, hD)) { content(wD, hD) }
        }
    }
}

/** صندوق مركزه (cx, cy) بنسبة من العالم، وعرضه w نسبة من عرض العالم، ونسبته ar (عرض/ارتفاع). */
@Composable
internal fun PctBox(
    cx: Float, cy: Float, w: Float, ar: Float, worldW: Dp, worldH: Dp,
    modifier: Modifier = Modifier, content: @Composable BoxScope.(Dp) -> Unit
) {
    val bw = worldW * w
    val bh = bw / ar
    // الترتيب مهم: الإزاحة والحجم أولًا ثم modifier (النقر/التحويل) كي تتبع منطقة اللمس موضع الصندوق فعلًا
    Box(Modifier.offset(x = worldW * cx - bw / 2f, y = worldH * cy - bh / 2f).size(bw, bh).then(modifier)) { content(bw) }
}

/** نافذة المنارة/المزرعة: خلفية خضراء داكنة وإطار ذهبي. */
@Composable
internal fun FmDialog(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxWidth(0.94f).clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF0E5A45), Color(0xFF08362A))))
                .border(2.dp, Color(0xFFFFD36B), RoundedCornerShape(20.dp))
                .verticalScroll(rememberScrollState()).padding(12.dp),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
            content = content
        )
    }
}

@Composable
internal fun FmBtn(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = Color(0xFF2A8AA8), enabled: Boolean = true) {
    Button(
        onClick = onClick, enabled = enabled, shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, disabledContainerColor = Color(0xFF59635F)),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp), modifier = modifier
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, textAlign = TextAlign.Center)
    }
}
