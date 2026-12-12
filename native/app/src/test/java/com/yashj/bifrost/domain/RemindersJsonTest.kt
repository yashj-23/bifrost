package com.yashj.bifrost.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// N9 Task 1: the afternoon reminder. Web files have only morning and night; the file stays web-identical until the
// afternoon time is changed.
class RemindersJsonTest {
    private fun encode(r: Reminders) = AppJson.encodeToString(Reminders.serializer(), r)
    private fun decode(t: String) = AppJson.decodeFromString(Reminders.serializer(), t)

    @Test fun webSettingsDecodeWithAfternoonDefault() {
        assertEquals("14:00", decode("""{"morning":"08:00","night":"21:30"}""").afternoon)
    }

    @Test fun unchangedAfternoonIsNotWritten() {
        assertFalse("afternoon" in encode(DEFAULT_SETTINGS.reminders))
    }

    @Test fun afternoonOffIsWrittenAsNull() {
        val t = encode(DEFAULT_SETTINGS.reminders.copy(afternoon = null))
        assertTrue("\"afternoon\":null" in t, t)
        assertNull(decode(t).afternoon)
    }
}
