package com.example.notify

import com.example.i18n.L

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat

/** عنصر "جاهز الآن" يظهر في جرس القائمة الرئيسية. target: 0 الجزيرة، 1 عجلة الحظ، 2 المهام اليومية. */
data class ReadyItem(val text: String, val target: Int)

/**
 * إشعارات "جاهز": اكتمال البناء، وصول المراكب، عجلة الحظ، جاهزية السوق/الورشة/المعصرة، أمنية النافورة.
 * تُجدوَل بمنبّه غير دقيق (لا يحتاج إذنًا خاصًا). لكل نوع مفتاح تشغيل/إيقاف، وساعات هدوء ليلية (١١م–٨ص).
 */
object ReadyNotifier {
    const val CHANNEL = "ready"
    const val ID_BUILD = 1001
    const val ID_BOAT = 1002
    const val ID_WHEEL = 1003
    const val ID_MARKET = 1004
    const val ID_WORKSHOP = 1005
    const val ID_MILL = 1006
    const val ID_WISH = 1007

    /** مفاتيح الأنواع: build, boat, wheel, prod, wish. */
    fun keyOf(id: Int) = when (id) {
        ID_BUILD -> "build"; ID_BOAT -> "boat"; ID_WHEEL -> "wheel"; ID_WISH -> "wish"; else -> "prod"
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("tropical_crush_prefs", Context.MODE_PRIVATE)
    fun enabled(ctx: Context, key: String) = prefs(ctx).getBoolean("notif_$key", true)
    fun setEnabled(ctx: Context, key: String, on: Boolean) { prefs(ctx).edit().putBoolean("notif_$key", on).apply() }

    /** هل يسمح النظام بإظهار الإشعارات (الإذن + إعدادات التطبيق)؟ */
    fun systemAllowed(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        return androidx.core.app.NotificationManagerCompat.from(ctx).areNotificationsEnabled()
    }

    fun openSystemSettings(ctx: Context) {
        try {
            ctx.startActivity(
                Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) { }
    }

    /** ساعات الهدوء: أي إشعار بين ١١م و٨ص يُؤجَّل إلى ٨ص بتوقيت اللاعب. */
    private fun quiet(atMs: Long): Long {
        val c = java.util.Calendar.getInstance().apply { timeInMillis = atMs }
        val h = c.get(java.util.Calendar.HOUR_OF_DAY)
        if (h >= 23) c.add(java.util.Calendar.DAY_OF_YEAR, 1)
        if (h >= 23 || h < 8) {
            c.set(java.util.Calendar.HOUR_OF_DAY, 8); c.set(java.util.Calendar.MINUTE, 0); c.set(java.util.Calendar.SECOND, 0)
        }
        return c.timeInMillis
    }

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel(CHANNEL, L.t("الجاهزية"), NotificationManager.IMPORTANCE_DEFAULT))
        }
    }

    private fun pending(ctx: Context, id: Int, text: String): PendingIntent {
        val i = Intent(ctx, ReadyReceiver::class.java).putExtra("id", id).putExtra("text", text)
        return PendingIntent.getBroadcast(ctx, id, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun schedule(ctx: Context, id: Int, atMs: Long, text: String) {
        try {
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = pending(ctx, id, text)
            if (atMs <= System.currentTimeMillis() || !enabled(ctx, keyOf(id))) am.cancel(pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quiet(atMs), pi)
        } catch (e: Exception) { }
    }

    fun cancel(ctx: Context, id: Int) {
        try {
            (ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending(ctx, id, ""))
        } catch (e: Exception) { }
    }
}

class ReadyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val text = intent.getStringExtra("text") ?: return
        val id = intent.getIntExtra("id", 0)
        if (!ReadyNotifier.enabled(context, ReadyNotifier.keyOf(id))) return
        ReadyNotifier.ensureChannel(context)
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val open = PendingIntent.getActivity(context, id, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(context, ReadyNotifier.CHANNEL)
            .setSmallIcon(android.R.drawable.star_on)
            .setContentTitle(L.t("مملكة الفواكه الاستوائية"))
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(id, n)
    }
}
