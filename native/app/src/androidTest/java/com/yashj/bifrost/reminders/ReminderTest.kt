package com.yashj.bifrost.reminders

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.ParcelFileDescriptor
import com.yashj.bifrost.app.BifrostApp
import com.yashj.bifrost.app.Boot
import com.yashj.bifrost.domain.nextFire
import kotlinx.coroutines.runBlocking
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import androidx.test.platform.app.InstrumentationRegistry
import com.yashj.bifrost.domain.DEFAULT_SETTINGS
import com.yashj.bifrost.domain.Slot
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

// N9 Task 5: the three reminders are set as alarms, set again after a restart, and fire as notifications.
class ReminderTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val nm get() = context.getSystemService(NotificationManager::class.java)

    @Before fun grant() {
        InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        nm.cancelAll()
    }

    @After fun clean() {
        nm.cancelAll()
        ReminderScheduler.scheduleAll(context, DEFAULT_SETTINGS.reminders, 4)
    }

    @Test fun scheduleAllSetsEnabledSlotsAndDay() {
        ReminderScheduler.scheduleAll(context, DEFAULT_SETTINGS.reminders, 4)
        for (slot in Slot.entries) assertNotNull("$slot", ReminderScheduler.pendingFor(context, slot, create = false))
        assertNotNull("day", ReminderScheduler.pendingFor(context, null, create = false))
    }

    @Test fun turningAfternoonOffCancelsIt() {
        ReminderScheduler.scheduleAll(context, DEFAULT_SETTINGS.reminders, 4)
        ReminderScheduler.scheduleAll(context, DEFAULT_SETTINGS.reminders.copy(afternoon = null), 4)
        assertNull(ReminderScheduler.pendingFor(context, Slot.Afternoon, create = false))
        assertNotNull(ReminderScheduler.pendingFor(context, Slot.Morning, create = false))
    }

    @Test fun firingMorningPostsNotification() {
        context.sendBroadcast(ReminderReceiver.remind(context, Slot.Morning))
        val n = waitFor { nm.activeNotifications.firstOrNull { it.id == 1 } }
        val title = n.notification.extras.getString(Notification.EXTRA_TITLE) ?: ""
        assertTrue(title, title.startsWith("Next: ") || title.endsWith("· open Bifrost"))
        assertEquals(Notifier.CHANNEL, n.notification.channelId)
    }

    @Test fun bootActionReschedules() {
        ReminderScheduler.cancelAll(context)
        assertNull(ReminderScheduler.pendingFor(context, Slot.Night, create = false))
        context.sendBroadcast(Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.TEST_BOOT))
        waitFor { ReminderScheduler.pendingFor(context, Slot.Night, create = false) }
    }

    /** When each of Bifrost's reminder alarms is due (epoch ms), as Android holds them. */
    private fun remindAlarms(): Set<Long> {
        val pfd = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand("dumpsys alarm")
        val text = ParcelFileDescriptor.AutoCloseInputStream(pfd).bufferedReader().readText()
        return Regex("""origWhen (\d+) whenElapsed \d+ ${context.packageName}\}\s+tag=\*walarm\*:${ReminderReceiver.REMIND}""")
            .findAll(text).map { it.groupValues[1].toLong() }.toSet()
    }

    private fun tomorrowAt(h: Int, m: Int = 0) = ZonedDateTime.now().toLocalDate().plusDays(1).atTime(h, m).atZone(ZoneId.systemDefault())

    // Final review: a reminder firing set every alarm again, which moved another one still waiting to be delivered.
    @Test fun firingOneReminderKeepsTheOthers() {
        ReminderScheduler.scheduleAll(context, DEFAULT_SETTINGS.reminders, 4, tomorrowAt(13))
        val afternoon = tomorrowAt(14).toInstant().toEpochMilli()
        assertTrue(afternoon in remindAlarms())
        context.sendBroadcast(ReminderReceiver.remind(context, Slot.Morning))
        val morning = nextFire(ZonedDateTime.now(), LocalTime.of(8, 0)).toInstant().toEpochMilli()
        waitFor { remindAlarms().takeIf { morning in it } }
        assertTrue(afternoon in remindAlarms())
    }

    // ...and the app starting kept only what Android didn't hold.
    @Test fun appStartKeepsAPendingAlarm() {
        ReminderScheduler.scheduleAll(context, DEFAULT_SETTINGS.reminders, 4, tomorrowAt(13))
        ReminderScheduler.onStart(context, DEFAULT_SETTINGS.reminders, 4, tomorrowAt(14, 3))
        assertTrue(tomorrowAt(14).toInstant().toEpochMilli() in remindAlarms())
    }

    // Final review: a reminder turned off after its alarm was set must not show.
    @Test fun firingAReminderThatIsOffPostsNothing() {
        val store = (runBlocking { (context.applicationContext as BifrostApp).boot() } as Boot.Ready).store
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            store.act { it.copy(settings = it.settings.copy(reminders = it.settings.reminders.copy(afternoon = null))) }
        }
        try {
            context.sendBroadcast(ReminderReceiver.remind(context, Slot.Afternoon))
            Thread.sleep(3000)
            assertNull(nm.activeNotifications.firstOrNull { it.id == 2 })
        } finally {
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                store.act { it.copy(settings = it.settings.copy(reminders = it.settings.reminders.copy(afternoon = "14:00"))) }
            }
        }
    }

    private fun <T> waitFor(f: () -> T?): T {
        val end = System.currentTimeMillis() + 8000
        while (System.currentTimeMillis() < end) { f()?.let { return it }; Thread.sleep(100) }
        throw AssertionError("timed out")
    }
}
