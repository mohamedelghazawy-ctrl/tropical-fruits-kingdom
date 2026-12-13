package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GameState
import com.example.model.GameStatus

private enum class QueenPose { IDLE, CHEER, WAVE, SCARED, RELIEF }

private fun poseFor(s: GameState, waving: Boolean): QueenPose = when {
    s.status == GameStatus.WON -> QueenPose.RELIEF
    s.status == GameStatus.LOST -> QueenPose.SCARED
    s.boosterEffect != null || s.comboMessage != null -> QueenPose.CHEER
    s.movesRemaining <= 3 -> QueenPose.SCARED
    waving -> QueenPose.WAVE
    else -> QueenPose.IDLE
}

// الوقفة العادية (ماسكة الصولجان) = queen_wave0
private fun poseRes(p: QueenPose): Int = when (p) {
    QueenPose.IDLE, QueenPose.CHEER, QueenPose.WAVE -> R.drawable.queen_wave0
    QueenPose.SCARED -> R.drawable.queen_scared
    QueenPose.RELIEF -> R.drawable.queen_relief
}

private fun waveRes(frame: Int): Int = when (frame) {
    1 -> R.drawable.queen_wave1
    2 -> R.drawable.queen_wave2
    else -> R.drawable.queen_wave0
}

/**
 * الملكة تطل من خلف حافة صندوق الفواكه (فوق اللوحة)، وتتفاعل مع اللعب.
 * لا تأخذ مساحة من اللوحة: تظهر فقط لو فيه فراغ فوقها.
 */
@Composable
fun QueenPeek(gameState: GameState, shift: Dp = 0.dp) {
    val wavingState = remember { mutableStateOf(false) }
    val frameState = remember { mutableIntStateOf(0) }

    // تلويح "باي": عدة دورات ثم تعود للوقفة العادية
    LaunchedEffect(gameState.queenWaveId) {
        if (gameState.queenWaveId == 0L) {
            wavingState.value = false
            frameState.intValue = 0
        } else {
            wavingState.value = true
            val seq = intArrayOf(1, 0, 2, 0)
            for (round in 0 until 4) {
                for (f in seq) {
                    frameState.intValue = f
                    delay(200)
                }
            }
            frameState.intValue = 0
            wavingState.value = false
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val side: Dp = minOf(maxWidth - 8.dp, 440.dp, maxHeight)
        val slack: Dp = (maxHeight - side) / 2 + shift
        if (slack < 36.dp) return@BoxWithConstraints
        val overlap = 12.dp
        val visible: Dp = minOf(slack + overlap, 150.dp)
        val fullH: Dp = visible / 0.74f

        val bob = rememberInfiniteTransition(label = "queenBob")
        val dyState = bob.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Reverse),
            label = "queenBobY"
        )
        val hopState = bob.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(280, easing = LinearEasing), RepeatMode.Reverse),
            label = "queenHop"
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(x = side * 0.26f, y = slack + overlap - visible)
                .requiredHeight(visible)
                .clipToBounds(),
            contentAlignment = Alignment.TopCenter
        ) {
            Crossfade(targetState = poseFor(gameState, wavingState.value), label = "queenPose") { pose ->
                val res = if (pose == QueenPose.WAVE) waveRes(frameState.intValue) else poseRes(pose)
                Image(
                    painter = painterResource(id = res),
                    contentDescription = null,
                    contentScale = ContentScale.FillHeight,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier
                        // محاذاة للأعلى: requiredHeight وحده كان يوسّط الصورة الأطول من الصندوق فيُقصّ التاج
                        .wrapContentHeight(align = Alignment.Top, unbounded = true)
                        .height(fullH)
                        .graphicsLayer {
                            translationY = if (pose == QueenPose.CHEER) -22f * hopState.value
                            else -3f * dyState.value
                        }
                )
            }
        }
    }
}

/** أوراق نخيل صغيرة تطل من أركان الصندوق الخشبي. */
fun DrawScope.drawCornerLeaves() {
    val len = 26.dp.toPx()
    val wid = 7.dp.toPx()
    val leafPath = Path().apply {
        moveTo(0f, 0f)
        quadraticTo(len * 0.5f, -wid, len, 0f)
        quadraticTo(len * 0.5f, wid, 0f, 0f)
        close()
    }
    val inset = 4.dp.toPx()
    val corners = listOf(
        Triple(Offset(inset, inset), -135f, 1),
        Triple(Offset(size.width - inset, inset), -45f, 1),
        Triple(Offset(inset, size.height - inset), 135f, 1),
        Triple(Offset(size.width - inset, size.height - inset), 45f, 1)
    )
    for ((origin, base, _) in corners) {
        for (d in floatArrayOf(-32f, 0f, 32f)) {
            withTransform({
                translate(origin.x, origin.y)
                rotate(base + d, Offset.Zero)
            }) {
                drawPath(leafPath, Color(0xFF2E7D32))
                drawLine(
                    color = Color(0xFF81C784),
                    start = Offset.Zero,
                    end = Offset(len * 0.9f, 0f),
                    strokeWidth = 1.2.dp.toPx()
                )
            }
        }
    }
}
