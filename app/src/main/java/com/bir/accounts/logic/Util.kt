package com.bir.accounts.logic

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.bir.accounts.security.TimerState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun Long.money(): String = String.format(Locale.US, "%,d", this) + " ريال"
fun Long.dateStr(): String = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US).format(Date(this))
fun Long.durationStr(): String = "${this / 60} ساعة و ${this % 60} دقيقة"

fun clockStr(ms: Long): String {
    val s = ms / 1000
    return String.format(Locale.US, "%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60)
}

fun monthRange(year: Int, month: Int): Pair<Long, Long> {
    val c = Calendar.getInstance().apply { clear(); set(year, month, 1, 0, 0, 0) }
    val from = c.timeInMillis
    c.add(Calendar.MONTH, 1)
    return from to (c.timeInMillis - 1)
}

/**
 * مدة التشغيل تعتمد على SystemClock.elapsedRealtime() فلا تتأثر بتغيير وقت الهاتف.
 * elapsedRealtime يُصفَّر عند إعادة التشغيل؛ لذلك نخزن عدّاد الإقلاع (BOOT_COUNT)،
 * وإن تغيّر نرجع احتياطياً لفرق الساعة العادية (أفضل تقدير ممكن بعد إعادة التشغيل).
 */
object ClockUtil {
    fun bootCount(ctx: Context): Int =
        Settings.Global.getInt(ctx.contentResolver, Settings.Global.BOOT_COUNT, -1)

    fun elapsed(ctx: Context, s: TimerState): Long {
        val now = SystemClock.elapsedRealtime()
        return if (s.bootCount == bootCount(ctx) && now >= s.startElapsed) now - s.startElapsed
        else maxOf(0L, System.currentTimeMillis() - s.startWall)
    }
}
