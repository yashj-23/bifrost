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
    /** Sets every alarm afresh: after a restart, a clock or timezone change, or an update. */
    fun scheduleAll(context: Context, r: Reminders, dayStartHour: Int, now: ZonedDateTime = ZonedDateTime.now()) =
        schedule(context, r, dayStartHour, Slot.entries, day = true, now)

    /**
     * Sets the alarms for `slots` (cancelling those turned off) and, with `day`, the day-start alarm. Only the alarms
     * that need it: setting one again just after its time, before Android has delivered it (up to 10 min late), would
     * move today's reminder to tomorrow.
     */
    fun schedule(context: Context, r: Reminders, dayStartHour: Int, slots: Collection<Slot>, day: Boolean, now: ZonedDateTime = ZonedDateTime.now()) {
        val am = context.getSystemService(AlarmManager::class.java)
        for (slot in slots) {
            val t = timeOf(r, slot)
            if (t == null) cancel(context, am, slot)
            else am.setWindow(AlarmManager.RTC_WAKEUP, nextFire(now, t).toInstant().toEpochMilli(), REMINDER_WINDOW_MS, pendingFor(context, slot, true)!!)
        }
        if (day) am.setWindow(AlarmManager.RTC_WAKEUP, nextDayStart(now, dayStartHour).toInstant().toEpochMilli(), REMINDER_WINDOW_MS, pendingFor(context, null, true)!!)
    }

    /** The app started: set only what Android isn't already holding (alarms outlive the app's process, not a restart). */
    fun onStart(context: Context, r: Reminders, dayStartHour: Int, now: ZonedDateTime = ZonedDateTime.now()) = schedule(
        context, r, dayStartHour,
        Slot.entries.filter { timeOf(r, it) == null || pendingFor(context, it, false) == null },
        day = pendingFor(context, null, false) == null, now,
    )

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
