package com.example.model

import com.example.i18n.L

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.FruitCoconutColor
import com.example.ui.theme.FruitDragonfruitColor
import com.example.ui.theme.FruitKiwiColor
import com.example.ui.theme.FruitMangoColor
import com.example.ui.theme.FruitPineappleColor
import com.example.ui.theme.FruitStarfruitColor
import com.example.ui.theme.FruitWatermelonColor

enum class FruitType(
    val arabicName: String,
    val englishName: String,
    val primaryColor: Color,
    val splashColor: Color,
    val emoji: String
) {
    PINEAPPLE(L.t("أناناس"), "Pineapple", FruitPineappleColor, Color(0xFFFFD166), "🍍"),
    DRAGONFRUIT(L.t("دراجون فروت"), "Dragonfruit", FruitDragonfruitColor, Color(0xFFFF70A6), "🌺"),
    WATERMELON(L.t("بطيخ"), "Watermelon", FruitWatermelonColor, Color(0xFFFF5964), "🍉"),
    MANGO(L.t("مانجو"), "Mango", FruitMangoColor, Color(0xFFFF9E00), "🥭"),
    COCONUT(L.t("جوز الهند"), "Coconut", FruitCoconutColor, Color(0xFFF4EDE4), "🥥"),
    KIWI(L.t("كيوي"), "Kiwi", FruitKiwiColor, Color(0xFF9EF01A), "🥝"),
    STRAWBERRY(L.t("فراولة"), "Strawberry", Color(0xFFFF1E56), Color(0xFFFF597B), "🍓");

    companion object {
        val standardFruits: List<FruitType> = entries
    }
}
