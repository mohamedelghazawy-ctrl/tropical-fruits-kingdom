package com.example.model

import com.example.i18n.L

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

enum class GameStatus {
    PLAYING,
    WON,
    LOST,
    PAUSED
}

enum class BoosterType(val titleAr: String, val icon: String, val descriptionAr: String) {
    HAMMER(L.t("مطرقة جوز الهند"), "🔨", L.t("إزالة أي فاكهة بلمسة واحدة")),
    SHUFFLE(L.t("إعصار الفواكه"), "🌪️", L.t("خلط كل الفواكه في اللوحة")),
    ROW_BLAST(L.t("شعاع الشمس"), "⚡", L.t("تدمير صف أفقي كامل")),
    COL_BLAST(L.t("شلال البرق"), "🌊", L.t("تدمير عمود كامل"))
}

/** مؤثر بصري لأداة قيد الاستخدام (يُرسم فوق اللوحة). */
data class BoosterEffect(
    val id: Long,
    val type: BoosterType,
    val row: Int,
    val col: Int
)

/** المدة الكلية للمؤثر بالمللي ثانية. */
val BoosterType.fxDurationMs: Int
    get() = when (this) {
        BoosterType.HAMMER -> 950
        BoosterType.ROW_BLAST -> 1050
        BoosterType.COL_BLAST -> 950
        BoosterType.SHUFFLE -> 1250
    }

/** لحظة التأثير (الضربة) التي يبدأ عندها التدمير الفعلي. */
val BoosterType.fxImpactMs: Long
    get() = when (this) {
        BoosterType.HAMMER -> 470L
        BoosterType.ROW_BLAST -> 480L
        BoosterType.COL_BLAST -> 340L
        BoosterType.SHUFFLE -> 620L
    }

/** بذرة تطير من خلية فاكهة هدف إلى سلة فتاتها (المنارة). n = عدد الفواكه التي تمثلها. */
data class SeedFx(
    val id: Long,
    val type: FruitType,
    val row: Int,
    val col: Int,
    val n: Int = 1
)

data class ScorePopup(
    val id: Long,
    val text: String,
    val row: Int,
    val col: Int,
    val color: Color,
    val startTimestamp: Long = System.currentTimeMillis()
)

data class GameState(
    val levelConfig: LevelConfig,
    val board: List<List<Tile>> = emptyList(),
    val score: Int = 0,
    val movesRemaining: Int = 20,
    val collectedFruits: Map<FruitType, Int> = emptyMap(),
    val status: GameStatus = GameStatus.PLAYING,
    val selectedTile: Tile? = null,
    val activeBooster: BoosterType? = null,
    val comboCount: Int = 0,
    val comboMessage: String? = null,
    val scorePopups: List<ScorePopup> = emptyList(),
    val boosterInventory: Map<BoosterType, Int> = mapOf(
        BoosterType.HAMMER to 3,
        BoosterType.SHUFFLE to 2,
        BoosterType.ROW_BLAST to 2,
        BoosterType.COL_BLAST to 2
    ),
    val isBusyAnimating: Boolean = false,
    val boosterEffect: BoosterEffect? = null,
    /** يتغير مع كل بداية/إعادة مستوى ليشغّل مؤثر ظهور اللوحة. */
    val levelSession: Long = 0L,
    /** يتغير عندما تلوّح الملكة (خمول)، و0 = لا تلويح. */
    val queenWaveId: Long = 0L,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val highScores: Map<Int, Int> = emptyMap(),
    val levelStars: Map<Int, Int> = emptyMap(),
    val levelCompletions: Map<Int, Int> = emptyMap(),
    val hintedTiles: Set<Pair<Int, Int>> = emptySet(),
    /** التلميحات مفعّلة في هذه المحاولة (مجانية في المستويات الأولى، وإلا بإعلان أو بعد خسارتين متتاليتين). */
    val hintsUnlocked: Boolean = true,
    val shakeTimestamp: Long = 0L,
    val shakeIntensity: Float = 1f,
    /** استُخدم إعلان الإنقاذ في هذه المحاولة (مرة واحدة). */
    val revived: Boolean = false,
    /** المنارة مفتوحة: تظهر فتيات الأهداف وتطير البذور. */
    val farmOn: Boolean = false,
    val seedFx: List<SeedFx> = emptyList(),
    /** رسالة قصيرة (بذور مكتسبة / نسيم الجزيرة) ومعرّفها ليعاد عرضها. */
    val seedToast: String? = null,
    val seedToastId: Long = 0L,
    /** جواهر الفوز الأخيرة + هدية الزعيم، وهل ضوعفت بالإعلان. */
    val winGems: Int = 0,
    val winGift: Int = 0,
    val winDoubled: Boolean = false
) {
    val currentStars: Int
        get() {
            val (oneStar, twoStar, threeStar) = levelConfig.starThresholds
            return when {
                score >= threeStar -> 3
                score >= twoStar -> 2
                score >= oneStar -> 1
                else -> 0
            }
        }

    val isGoalsMet: Boolean
        get() {
            val scoreMet = score >= levelConfig.targetScore
            val fruitsMet = levelConfig.targetFruits.all { (fruit, target) ->
                (collectedFruits[fruit] ?: 0) >= target
            }
            return scoreMet && fruitsMet
        }
}
