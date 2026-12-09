package com.yashj.bifrost.ui

import com.yashj.bifrost.domain.DayLevel
import kotlin.test.Test
import kotlin.test.assertEquals

// Day labels (web FlowerCalendar.tsx shortDate/dayLabel).
class FlowerCalendarTest {
    @Test fun `short date is weekday day month`() = assertEquals("Thu 26 Nov", shortDate("2026-11-26"))

    @Test fun `labels name the stage, the start and days off`() {
        assertEquals("Thu 26 Nov · 3 · bud", dayLabel(DayLevel("2026-11-26", 3, active = true, beforeStart = false)))
        assertEquals("Thu 26 Nov · 0 · Slipped", dayLabel(DayLevel("2026-11-26", 0, active = true, beforeStart = false)))
        assertEquals("Thu 26 Nov · not started", dayLabel(DayLevel("2026-11-26", 0, active = true, beforeStart = true)))
        assertEquals("Thu 26 Nov · day off", dayLabel(DayLevel("2026-11-26", 0, active = false, beforeStart = false)))
    }
}
