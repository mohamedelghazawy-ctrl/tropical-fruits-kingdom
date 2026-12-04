package com.example.i18n

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.app.Activity
import java.util.Locale

/**
 * طبقة اللغة. النصوص مكتوبة في الكود بالعربية (المفتاح)، وتُترجَم وقت العرض:
 *  - [t] نص ثابت، [f] نص بقالب {0} {1}… (يُترجَم القالب ثم تُملأ القيم).
 * اللغة تُحدَّد عند تشغيل العملية (من تفضيل اللاعب أو لغة الجهاز) ولا تتغير أثناء التشغيل؛
 * تغييرها من الإعدادات يعيد تشغيل اللعبة ([switchTo]).
 */
object L {
    private const val PREFS = "tropical_crush_prefs"
    @Volatile var lang: String = if (Locale.getDefault().language == "ar") "ar" else "en"
        private set
    val isAr: Boolean get() = lang == "ar"

    fun init(ctx: Context) {
        try {
            val saved = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("lang", null)
            if (saved == "ar" || saved == "en") lang = saved
        } catch (e: Throwable) { }
    }

    fun t(ar: String): String = if (lang == "ar") ar else (EN_STRINGS[ar] ?: ar)

    fun f(pattern: String, vararg args: Any?): String {
        var s = t(pattern)
        for (i in args.indices) s = s.replace("{" + i + "}", args[i].toString())
        return s
    }

    /** أرقام عربية-هندية (٠١٢٣) في العربية، ولاتينية (0123) في الإنجليزية؛ يقبل أي نوع أرقام في المدخل. */
    fun digits(s: String): String {
        val ind = "٠١٢٣٤٥٦٧٨٩"
        val sb = StringBuilder(s.length)
        for (c in s) {
            sb.append(
                when {
                    isAr && c in '0'..'9' -> ind[c - '0']
                    !isAr && c in ind -> '0' + ind.indexOf(c)
                    else -> c
                }
            )
        }
        return sb.toString()
    }

    private fun unwrap(ctx: Context): Activity? {
        var c: Context? = ctx
        while (c is ContextWrapper) { if (c is Activity) return c; c = c.baseContext }
        return null
    }

    /** يحفظ اللغة ويعيد تشغيل اللعبة بنفس طريقة استرجاع السحابة (PhoenixActivity). */
    fun switchTo(ctx: Context, code: String) {
        try {
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("lang", code).commit()
            val a = unwrap(ctx) ?: return
            val launch = a.packageManager.getLaunchIntentForPackage(a.packageName)!!
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            a.startActivity(Intent(a, com.example.PhoenixActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("next", launch))
            Runtime.getRuntime().exit(0)
        } catch (e: Throwable) { }
    }
}
