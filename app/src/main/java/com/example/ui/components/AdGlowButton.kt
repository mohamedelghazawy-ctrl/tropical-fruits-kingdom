package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * زر موحّد لكل مكافأة إعلانية: تلفاز كبير + نص، بتدرّج ذهبي وهالة متوهجة نابضة ليبرز في أي مكان.
 * big = نص أكبر (مثلاً "×٢"). عند التعطيل يُعتَّم ويتوقف التوهج.
 */
@Composable
fun AdGlowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    big: Boolean = false
) {
    val tr = rememberInfiniteTransition(label = "adGlow")
    val g = tr.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "g"
    )
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .graphicsLayer {
                val s = if (enabled) 1f + 0.035f * g.value else 1f
                scaleX = s; scaleY = s
                alpha = if (enabled) 1f else 0.45f
            }
            .drawBehind {
                if (enabled) {
                    val pad = 5.dp.toPx() + 3.dp.toPx() * g.value
                    drawRoundRect(
                        color = Color(0xFFFFD166).copy(alpha = 0.22f + 0.38f * g.value),
                        topLeft = Offset(-pad, -pad),
                        size = Size(size.width + 2 * pad, size.height + 2 * pad),
                        cornerRadius = CornerRadius(16.dp.toPx() + pad)
                    )
                }
            }
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(Color(0xFFFFC13B), Color(0xFFFB8500))))
            .border(2.dp, Color.White.copy(alpha = if (enabled) 0.55f + 0.4f * g.value else 0.3f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("📺", fontSize = if (big) 32.sp else 26.sp)
            Spacer(Modifier.width(8.dp))
            Text(text, fontSize = if (big) 24.sp else 15.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF3A2400))
        }
    }
}
