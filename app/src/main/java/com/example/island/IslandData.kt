package com.example.island

import com.example.i18n.L

/** بيانات عرض الجزيرة (إحداثيات المباني على صورة الجزيرة 1792×2400 وقياسات الصور). */
object IslandData {
    const val ISL_W = 1792f
    const val ISL_H = 2400f
    const val BDS = 0.83f
    const val WORLD_W = 1400f
    const val WORLD_H = 1875f
    /**
     * نافذة الكاميرا: المنطقة التي يستطيع اللاعب رؤيتها (بوحدات dp)، وهي أكبر من عالم الجزيرة (1400×1875)
     * لتشمل البحر حولها. الجزيرة تبدأ عند (WIN_X, WIN_Y) داخل النافذة.
     */
    const val VIEW_W = 1720f
    const val VIEW_H = 2395f
    const val WIN_X = 160f
    const val WIN_Y = 260f
    /** مطابقة فيديو البحر (720×1280) مع عالم الجزيرة: كل بكسل فيديو = 3.046 وحدة عالم، والبكسل (0,0) عند (-436,-978). */
    const val VIDEO_K = 3.046f
    const val VIDEO_OX = -436f + WIN_X
    const val VIDEO_OY = -978f + WIN_Y
    const val IFAC = WORLD_W / ISL_W

    /** مركز القاعدة لكل مبنى (id -> x,y). القصر id = 0. */
    val POS: Map<Int, Pair<Float, Float>> = mapOf(
        1 to (381f to 803f),
        8 to (1400f to 792f),
        3 to (549f to 1061f),
        4 to (1243f to 1061f),
        5 to (302f to 1280f),
        10 to (1467f to 1280f),
        6 to (874f to 1258f),
        2 to (470f to 1536f),
        9 to (1299f to 1536f),
        7 to (883f to 1849f),
        11 to (594f to 1782f),
        12 to (1165f to 1782f),
        0 to (873f to 497f)
    ).mapValues { (id, p) -> if (id == 0) p else p.first to (p.second + 48f) }

    /** قياسات صور المباني المرمَّمة (BMETA) والأطلال (RMETA): العرض والارتفاع وإزاحة القاعدة. */
    data class Meta(val w: Int, val h: Int, val off: Int)
    val BMETA: Map<Int, Meta> = mapOf(
        1 to Meta(460, 397, 96),
        2 to Meta(460, 421, 93),
        3 to Meta(366, 300, 68),
        4 to Meta(387, 436, 87),
        5 to Meta(404, 344, 78),
        6 to Meta(405, 280, 85),
        7 to Meta(231, 522, 51),
        8 to Meta(426, 383, 80),
        9 to Meta(468, 361, 87),
        10 to Meta(426, 472, 80),
        11 to Meta(332, 351, 67),
        12 to Meta(478, 489, 96)
    )
    val RMETA: Map<Int, Meta> = mapOf(
        1 to Meta(436, 366, 89),
        2 to Meta(455, 417, 92),
        3 to Meta(360, 304, 68),
        4 to Meta(392, 400, 80),
        5 to Meta(395, 346, 79),
        6 to Meta(394, 280, 85),
        7 to Meta(243, 509, 50),
        8 to Meta(427, 382, 80),
        9 to Meta(461, 351, 85),
        10 to Meta(400, 461, 78),
        11 to Meta(304, 307, 58),
        12 to Meta(545, 477, 94)
    )

    val RESIDENTS = listOf(
        L.t("مايا"), L.t("ديفيد"), L.t("عائشة"), L.t("روبرت"), L.t("سارة"), L.t("جيمس"), L.t("إيميلي"), L.t("بن"), L.t("كلوي"), L.t("آرثر"), L.t("أوليفيا"),
        L.t("مايكل"), L.t("صوفيا"), L.t("توم"), L.t("مارغريت"), L.t("جون"), L.t("إيزابيلا"), L.t("رايان"), L.t("أليس"), L.t("فرانك"), L.t("غريس")
    )

    val SPLASH_LINES = listOf(
        L.t("المملكة بانتظارك لإعادة ترميمها"), L.t("أنقذ الملكة وستحظى بالكثير…"), L.t("المعصرة تجهّز لك مشروب الفاكهة الذي تحبه"),
        L.t("لا تترك المباني بدون عمال… أرباح المباني لا تعوّض"), L.t("المركب في انتظار إشارتك لتبادل البضائع"),
        L.t("الحديقة تزيد جواهر نجومك"), L.t("ارفع قصر الملكة لتحصل على حركات إضافية"), L.t("المخبز يُطعم السكان فيسرعون في العمل")
    )
}
