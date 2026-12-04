package com.example.ui.components

import com.example.i18n.L

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * زر "أظهر تلميحات هذا المستوى" (مصباح داخل شاشة تلفاز = إعلان). يتوهج وينبض كل ٨ ثوانٍ لينبّه اللاعب.
 */
@Composable
fun HintAdButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val pulse = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(8000)
            pulse.snapTo(0f)
            pulse.animateTo(1f, tween(1500))
        }
    }
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier
            .graphicsLayer {
                val s = 1f + 0.08f * sin(PI.toFloat() * pulse.value)
                scaleX = s; scaleY = s
            }
            .clip(shape)
            .background(Color(0xCC0B2E3A))
            .border(1.5.dp, Color(0xFFFFD166).copy(alpha = 0.55f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            // هالة التوهج خلف الأيقونة
            Canvas(Modifier.size(44.dp)) {
                val p = pulse.value
                if (p > 0f && p < 1f) {
                    drawCircle(Color(0xFFFFE066).copy(alpha = 0.55f * (1f - p)), radius = size.minDimension * (0.35f + 0.65f * p))
                }
            }
            Text("📺", fontSize = 32.sp)
            Text("💡", fontSize = 15.sp, modifier = Modifier.padding(bottom = 2.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text(L.t("أظهر تلميحات هذا المستوى"), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}
