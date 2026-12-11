package com.yashj.bifrost.reminders

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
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

    private fun <T> waitFor(f: () -> T?): T {
        val end = System.currentTimeMillis() + 8000
        while (System.currentTimeMillis() < end) { f()?.let { return it }; Thread.sleep(100) }
        throw AssertionError("timed out")
    }
}
