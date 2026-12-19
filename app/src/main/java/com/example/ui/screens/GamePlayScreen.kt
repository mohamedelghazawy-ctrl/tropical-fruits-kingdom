package com.example.ui.screens

import com.example.i18n.L

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.drawBehind
import com.example.R
import com.example.model.BoosterType
import com.example.model.GameState
import com.example.model.GameStatus
import com.example.model.LevelConfig
import com.example.model.Tile
import com.example.game.ParticleSystem
import com.example.ui.components.BoosterBar
import com.example.ui.components.HintAdButton
import com.example.ui.components.ComboBanner
import com.example.ui.components.DefeatDialog
import com.example.ui.components.GameBoard
import com.example.ui.components.GameTopBar
import com.example.ui.components.PauseDialog
import com.example.ui.components.QueenPeek
import com.example.ui.components.FarmGirlsOverlay
import com.example.ui.components.VictoryDialog
import kotlinx.coroutines.launch

@Composable
fun GamePlayScreen(
    gameState: GameState,
    particleSystem: ParticleSystem,
    onTileClicked: (Tile) -> Unit,
    onSwipe: (fromRow: Int, fromCol: Int, toRow: Int, toCol: Int) -> Unit,
    onBoosterClick: (BoosterType) -> Unit,
    onPauseClick: () -> Unit,
    onResumeClick: () -> Unit,
    onRestartClick: () -> Unit,
    onNextLevelClick: () -> Unit,
    onMainMenuClick: () -> Unit,
    onSoundToggle: (Boolean) -> Unit,
    onHapticsToggle: (Boolean) -> Unit,
    onReviveWithAd: () -> Unit = {},
    freeReviveAvailable: Boolean = false,
    onReviveWithStable: () -> Unit = {},
    onUnlockHints: () -> Unit = {},
    onDoubleReward: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showAd by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var girlsShown by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(true) }
    var showDoubleAd by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var showHintAd by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    // وضع ملء الشاشة: إخفاء أزرار النظام (تظهر مؤقتًا عند السحب من الحافة، وزر الرجوع يفتح قائمة الإيقاف)
    val view = androidx.compose.ui.platform.LocalView.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    fun hideBars() {
        val w = findAct(ctx)?.window ?: return
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(w, false)
        if (android.os.Build.VERSION.SDK_INT >= 28) w.attributes = w.attributes.also { it.layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES }
        androidx.core.view.WindowInsetsControllerCompat(w, view).let {
            it.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            it.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
    }
    DisposableEffect(Unit) {
        hideBars()
        onDispose { }
    }
    LaunchedEffect(gameState.status) { hideBars() }
    // Android Back button handler
    BackHandler {
        if (gameState.status == GameStatus.PLAYING) {
            onPauseClick()
        } else {
            onMainMenuClick()
        }
    }

    // High-impact screen shake animations for clearing large groups (> 4 fruits)
    val shakeOffsetX = remember { Animatable(0f) }
    val shakeOffsetY = remember { Animatable(0f) }
    val shakeRotation = remember { Animatable(0f) }
    val impactFlashAlpha = remember { Animatable(0f) }

    LaunchedEffect(gameState.shakeTimestamp) {
        if (gameState.shakeTimestamp > 0L) {
            val intensity = gameState.shakeIntensity.coerceIn(0.8f, 2.5f)
            val maxOffset = 18f * intensity
            val maxAngle = 1.6f * intensity

            // Impact flash overlay
            launch {
                impactFlashAlpha.snapTo(0.26f * (intensity / 1.5f).coerceAtMost(1f))
                impactFlashAlpha.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
            }

            // Rapid decaying multi-directional spring oscillation for tactile power
            launch {
                shakeOffsetX.animateTo(maxOffset, tween(25, easing = LinearEasing))
                shakeOffsetX.animateTo(-maxOffset * 0.85f, tween(30, easing = LinearEasing))
                shakeOffsetX.animateTo(maxOffset * 0.65f, tween(35, easing = LinearEasing))
                shakeOffsetX.animateTo(-maxOffset * 0.45f, tween(40, easing = LinearEasing))
                shakeOffsetX.animateTo(maxOffset * 0.25f, tween(45, easing = LinearEasing))
                shakeOffsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh))
            }
            launch {
                shakeOffsetY.animateTo(-maxOffset * 0.75f, tween(25, easing = LinearEasing))
                shakeOffsetY.animateTo(maxOffset * 0.65f, tween(30, easing = LinearEasing))
                shakeOffsetY.animateTo(-maxOffset * 0.45f, tween(35, easing = LinearEasing))
                shakeOffsetY.animateTo(maxOffset * 0.25f, tween(40, easing = LinearEasing))
                shakeOffsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh))
            }
            launch {
                shakeRotation.animateTo(maxAngle, tween(30, easing = LinearEasing))
                shakeRotation.animateTo(-maxAngle * 0.7f, tween(35, easing = LinearEasing))
                shakeRotation.animateTo(maxAngle * 0.4f, tween(40, easing = LinearEasing))
                shakeRotation.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh))
            }
        }
    }

    // مؤثر ظهور اللوحة عند بداية المستوى أو إعادة المحاولة
    val intro = remember { Animatable(1f) }
    val bannerP = remember { Animatable(1f) }
    val ringP = remember { Animatable(1f) }
    LaunchedEffect(gameState.levelSession) {
        if (gameState.levelSession == 0L) return@LaunchedEffect
        intro.snapTo(0f)
        bannerP.snapTo(0f)
        ringP.snapTo(0f)
        launch { bannerP.animateTo(1f, tween(1250, easing = LinearEasing)) }
        launch {
            kotlinx.coroutines.delay(380)
            ringP.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        }
        intro.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                // Subtle global screen shake for camera feel
                translationX = shakeOffsetX.value * 0.35f
                translationY = shakeOffsetY.value * 0.35f
            }
    ) {
        // Jungle Background image
        com.example.ui.components.JungleBackdrop(calm = true)

        // Backdrop gradient
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xCC051812),
                            Color(0x9908241A),
                            Color(0xEE051812)
                        )
                    )
                )
        )

        // Impact shockwave flash overlay for large group clears
        if (impactFlashAlpha.value > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFFD166).copy(alpha = impactFlashAlpha.value))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .displayCutoutPadding()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top HUD Bar
            GameTopBar(
                levelConfig = gameState.levelConfig,
                score = gameState.score,
                movesRemaining = gameState.movesRemaining,
                collectedFruits = gameState.collectedFruits,
                currentStars = gameState.currentStars,
                onPauseClick = onPauseClick,
                showGoals = !girlsShown
            )

            // Center: Game Board & Combo Banner with powerful shockwave animation
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .graphicsLayer {
                        val i = intro.value
                        val sc = 0.3f + 0.7f * i
                        scaleX = sc
                        scaleY = sc
                        alpha = (i * 3f).coerceIn(0f, 1f)
                        translationX = shakeOffsetX.value
                        translationY = shakeOffsetY.value + (1f - i) * -260f
                        rotationZ = shakeRotation.value + (1f - i) * -10f
                    }
                    .drawBehind {
                        // حلقة ذهبية تتسع عند هبوط اللوحة
                        val r = ringP.value
                        if (r > 0f && r < 1f) {
                            drawCircle(
                                color = Color(0xFFFFD166).copy(alpha = 0.7f * (1f - r)),
                                radius = size.minDimension * (0.35f + 0.75f * r),
                                center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 10f * (1f - r) + 2f)
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                // اللوحة تنزل بمقدار صف فواكه واحد (إن وُجد فراغ) ليتسع المكان للملكة والفتيات
                BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val side: Dp = minOf(maxWidth - 8.dp, 440.dp, maxHeight)
                    val free: Dp = (maxHeight - side) / 2
                    val shift: Dp = minOf(side / 8f, free / 2f - 2.dp).coerceAtLeast(0.dp)

                    QueenPeek(gameState, shift)
                    FarmGirlsOverlay(gameState, side, shift, onVisible = { girlsShown = it })

                    GameBoard(
                        board = gameState.board,
                        selectedTile = gameState.selectedTile,
                        scorePopups = gameState.scorePopups,
                        particleSystem = particleSystem,
                        hintedTiles = gameState.hintedTiles,
                        boosterEffect = gameState.boosterEffect,
                        onTileClicked = onTileClicked,
                        onSwipe = onSwipe,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 440.dp)
                            .padding(horizontal = 4.dp)
                            .offset(y = shift)
                    )
                }

                // عنوان المستوى يظهر لحظة الانتقال
                val bp = bannerP.value
                if (bp > 0f && bp < 1f) {
                    val a = minOf(bp / 0.15f, (1f - bp) / 0.3f).coerceIn(0f, 1f)
                    Text(
                        text = L.f("المستوى {0}", gameState.levelConfig.levelNumber),
                        color = Color(0xFFFFD166),
                        fontSize = 38.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .graphicsLayer {
                                val sc = 0.7f + 0.4f * (1f - (1f - minOf(bp / 0.3f, 1f)) * (1f - minOf(bp / 0.3f, 1f)))
                                scaleX = sc
                                scaleY = sc
                                this.alpha = a
                            }
                    )
                }

                // Combo banner floating on center
                ComboBanner(
                    comboText = gameState.comboMessage,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // زر التلميحات بإعلان (يظهر فقط حين تكون التلميحات مقفولة في هذه المحاولة)
            if (gameState.status == GameStatus.PLAYING && !gameState.hintsUnlocked) {
                Box(Modifier.fillMaxWidth().padding(bottom = 4.dp), contentAlignment = Alignment.Center) {
                    HintAdButton(onClick = { showHintAd = true })
                }
            }

            // Bottom: Tropical Boosters
            BoosterBar(
                inventory = gameState.boosterInventory,
                activeBooster = gameState.activeBooster,
                onBoosterClick = onBoosterClick
            )
        }

        if (showHintAd) {
            com.example.ads.AdGateDialog(
                title = L.t("شاهد الإعلان لإظهار تلميحات هذا المستوى"),
                onReward = { showHintAd = false; onUnlockHints() },
                onCancel = { showHintAd = false }
            )
        }

        // Dialogs Overlay
        when (gameState.status) {
            GameStatus.WON -> {
                val hasNext = gameState.levelConfig.levelNumber < 50
                VictoryDialog(
                    score = gameState.score,
                    stars = gameState.currentStars,
                    levelConfig = gameState.levelConfig,
                    hasNextLevel = hasNext,
                    onNextLevel = onNextLevelClick,
                    onRestart = onRestartClick,
                    onMainMenu = onMainMenuClick,
                    gems = gameState.winGems,
                    gift = gameState.winGift,
                    doubled = gameState.winDoubled,
                    onDouble = { showDoubleAd = true }
                )
                if (showDoubleAd) {
                    com.example.ads.AdGateDialog(
                        title = L.t("شاهد الإعلان لمضاعفة جواهرك وجوائزك"),
                        onReward = { showDoubleAd = false; onDoubleReward() },
                        onCancel = { showDoubleAd = false }
                    )
                }
            }
            GameStatus.LOST -> {
                DefeatDialog(
                    score = gameState.score,
                    targetScore = gameState.levelConfig.targetScore,
                    onRestart = onRestartClick,
                    onMainMenu = onMainMenuClick,
                    canWatchAd = !gameState.revived,
                    freeRevive = freeReviveAvailable,
                    onWatchAd = { if (freeReviveAvailable) onReviveWithStable() else showAd = true }
                )
                if (showAd) {
                    com.example.ads.AdGateDialog(
                        title = L.t("شاهد الإعلان للحصول على حركات إضافية"),
                        onReward = { showAd = false; onReviveWithAd() },
                        onCancel = { showAd = false }
                    )
                }
            }
            GameStatus.PAUSED -> {
                PauseDialog(
                    soundEnabled = gameState.soundEnabled,
                    hapticsEnabled = gameState.hapticsEnabled,
                    onSoundToggle = onSoundToggle,
                    onHapticsToggle = onHapticsToggle,
                    onResume = onResumeClick,
                    onRestart = onRestartClick,
                    onMainMenu = onMainMenuClick,
                    onExit = { findAct(ctx)?.finishAffinity() }
                )
            }
            GameStatus.PLAYING -> {
                // No dialog
            }
        }
    }
}

private fun findAct(c: android.content.Context): android.app.Activity? {
    var x: android.content.Context? = c
    while (x is android.content.ContextWrapper) { if (x is android.app.Activity) return x; x = x.baseContext }
    return null
}
