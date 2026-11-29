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
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.runtime.Composable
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

private enum class QueenPose { IDLE, CHEER, SCARED, RELIEF }

private fun poseFor(s: GameState): QueenPose = when {
    s.status == GameStatus.WON -> QueenPose.RELIEF
    s.status == GameStatus.LOST -> QueenPose.SCARED
    s.boosterEffect != null || s.comboMessage != null -> QueenPose.CHEER
    s.movesRemaining <= 3 -> QueenPose.SCARED
    else -> QueenPose.IDLE
}

private fun poseRes(p: QueenPose): Int = when (p) {
    QueenPose.IDLE -> R.drawable.queen_idle
    QueenPose.CHEER -> R.drawable.queen_cheer
    QueenPose.SCARED -> R.drawable.queen_scared
    QueenPose.RELIEF -> R.drawable.queen_relief
}

/**
 * الملكة تطل من خلف حافة صندوق الفواكه (فوق اللوحة)، وتتفاعل مع اللعب.
 * لا تأخذ مساحة من اللوحة: تظهر فقط لو فيه فراغ فوقها.
 */
@Composable
fun QueenPeek(gameState: GameState) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val side: Dp = minOf(maxWidth - 8.dp, 440.dp, maxHeight)
        val slack: Dp = (maxHeight - side) / 2
        if (slack < 36.dp) return@BoxWithConstraints
        val overlap = 12.dp
        val visible: Dp = minOf(slack + overlap, 120.dp)
        val fullH: Dp = visible / 0.74f

        val bob = rememberInfiniteTransition(label = "queenBob")
        val dyState = bob.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Reverse),
            label = "queenBobY"
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(x = side * 0.26f, y = slack + overlap - visible)
                .requiredHeight(visible)
                .clipToBounds(),
            contentAlignment = Alignment.TopCenter
        ) {
            Crossfade(targetState = poseFor(gameState), label = "queenPose") { pose ->
                Image(
                    painter = painterResource(id = poseRes(pose)),
                    contentDescription = null,
                    contentScale = ContentScale.FillHeight,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier
                        .requiredHeight(fullH)
                        .graphicsLayer { translationY = -3f * dyState.value }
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
