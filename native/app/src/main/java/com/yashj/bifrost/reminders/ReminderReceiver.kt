package com.yashj.bifrost.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.yashj.bifrost.app.BifrostApp
import com.yashj.bifrost.app.Boot
import com.yashj.bifrost.domain.DEFAULT_SETTINGS
import com.yashj.bifrost.domain.Slot
import com.yashj.bifrost.domain.dayKey
import com.yashj.bifrost.domain.reminderText
import com.yashj.bifrost.domain.timeOf
import com.yashj.bifrost.domain.widgetModel
import com.yashj.bifrost.widget.pushWidget
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * A reminder's alarm, the day-start alarm, or a phone event (restart, clock or timezone change, app update). Loads the
 * document as the app does, posts the reminder (worked out now, so never stale), then sets every alarm again. If the
 * document can't load, nothing is posted, but the alarms are still set.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as BifrostApp
        val pending = goAsync()
        app.scope.launch {
            try { handle(app, intent) } catch (e: Throwable) { Log.w(TAG, "reminder failed", e) } finally { pending.finish() }
        }
    }

    private suspend fun handle(app: BifrostApp, intent: Intent) {
        val ready = runCatching { app.boot() }.getOrNull() as? Boot.Ready
        val s = ready?.store?.state?.value
        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zone)
        if (s != null) {
            val today = dayKey(now.toInstant(), zone, s.settings.dayStartHour)
            if (intent.action == REMIND) {
                val slot = slotOf(intent)
                // Only while it is still on: an alarm set before it was turned off (or before the file could load) may still come.
                if (slot != null && timeOf(s.settings.reminders, slot) != null) reminderText(s, slot, today, zone)?.let { Notifier.show(app, slot, it) }
            } else {
                // The day alarm and phone events (restart, clock change, update): redraw the widget for the new day.
                pushWidget(app, widgetModel(s, today, zone))
            }
        }
        // Set again only what this event moved: the reminder that fired, the day alarm, or (phone events) everything.
        val set = s?.settings ?: DEFAULT_SETTINGS
        when (intent.action) {
            REMIND -> slotOf(intent)?.let { ReminderScheduler.schedule(app, set.reminders, set.dayStartHour, listOf(it), day = false, now) }
            DAY -> ReminderScheduler.schedule(app, set.reminders, set.dayStartHour, emptyList(), day = true, now)
            else -> ReminderScheduler.scheduleAll(app, set.reminders, set.dayStartHour, now)
        }
    }

    private fun slotOf(intent: Intent): Slot? = intent.getStringExtra(SLOT)?.let { n -> Slot.entries.find { it.name == n } }

    companion object {
        private const val TAG = "Bifrost"
        const val REMIND = "com.yashj.bifrost.REMIND"
        const val DAY = "com.yashj.bifrost.DAY"
        /** Sets the alarms again, as a restart does (apps can't send BOOT_COMPLETED; tests send this). */
        const val TEST_BOOT = "com.yashj.bifrost.RESCHEDULE"
        private const val SLOT = "slot"

        fun remind(context: Context, slot: Slot): Intent = Intent(context, ReminderReceiver::class.java).setAction(REMIND).putExtra(SLOT, slot.name)
        fun day(context: Context): Intent = Intent(context, ReminderReceiver::class.java).setAction(DAY)
    }
}
