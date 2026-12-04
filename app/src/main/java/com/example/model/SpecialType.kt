package com.example.model

import com.example.i18n.L

enum class SpecialType(val arabicName: String, val description: String) {
    NONE(L.t("عادي"), L.t("فاكهة طبيعية")),
    STRIPED_HORIZONTAL(L.t("شعاع أفقي"), L.t("ينظف صفاً كاملاً بأشعة الشمس")),
    STRIPED_VERTICAL(L.t("شعاع عمودي"), L.t("ينظف عموداً كاملاً بأشعة الشمس")),
    BOMB(L.t("قنبلة استوائية"), L.t("تنفجر في مساحة 3x3 بتدفق عصائر منعشة")),
    STARFRUIT_RAINBOW(L.t("فاكهة النجمة الكونية"), L.t("تسحق كل الفواكه من نفس اللون في اللوحة!"))
}
