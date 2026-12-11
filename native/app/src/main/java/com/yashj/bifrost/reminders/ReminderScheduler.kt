package com.yashj.bifrost.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import com.yashj.bifrost.domain.Reminders
import com.yashj.bifrost.domain.Slot
import com.yashj.bifrost.domain.nextDayStart
import com.yashj.bifrost.domain.nextFire
import com.yashj.bifrost.domain.timeOf
import java.time.ZonedDateTime

/** How late Android may deliver a reminder. A window needs no special permission (exact alarms do, on Android 14). */
const val REMINDER_WINDOW_MS = 10 * 60_000L

/** Sets the three reminders' next alarms (cancelling the ones turned off) and the day-start alarm for the widget. */
object ReminderScheduler {
    fun scheduleAll(context: Context, r: Reminders, dayStartHour: Int, now: ZonedDateTime = ZonedDateTime.now()) {
        val am = context.getSystemService(AlarmManager::class.java)
        for (slot in Slot.entries) {
            val t = timeOf(r, slot)
            if (t == null) cancel(context, am, slot)
            else am.setWindow(AlarmManager.RTC_WAKEUP, nextFire(now, t).toInstant().toEpochMilli(), REMINDER_WINDOW_MS, pendingFor(context, slot, true)!!)
        }
        am.setWindow(AlarmManager.RTC_WAKEUP, nextDayStart(now, dayStartHour).toInstant().toEpochMilli(), REMINDER_WINDOW_MS, pendingFor(context, null, true)!!)
    }

    fun cancelAll(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java)
        for (slot in Slot.entries) cancel(context, am, slot)
        cancel(context, am, null)
    }

    /** The alarm's intent for `slot` (null = the day-start alarm); with `create` false, null when none is set. */
    fun pendingFor(context: Context, slot: Slot?, create: Boolean): PendingIntent? = PendingIntent.getBroadcast(
        context,
        slot?.let { it.ordinal + 1 } ?: 9,
        if (slot == null) ReminderReceiver.day(context) else ReminderReceiver.remind(context, slot),
        PendingIntent.FLAG_IMMUTABLE or (if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE),
    )

    private fun cancel(context: Context, am: AlarmManager, slot: Slot?) {
        pendingFor(context, slot, false)?.let { am.cancel(it); it.cancel() }
    }
}
