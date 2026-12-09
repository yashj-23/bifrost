package com.yashj.bifrost.domain

import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

// Port of src/domain/streaks.test.ts, streaks.london.test.ts and streaks.preview.test.ts.
class StreaksTest {
    private val now = at(2026, 12, 8, 10)
    private val today = "2026-12-08" // a Tuesday

    /** One character per day, oldest first, ending at `end`: '0'–'4' a level, '-' before the start, '.' a day off. */
    private fun levels(pattern: String, end: String = today) = pattern.mapIndexed { i, c ->
        DayLevel(addDays(end, i - pattern.length + 1), if (c == '-' || c == '.') 0 else c.digitToInt(), c != '.', c == '-')
    }

    @Test fun `the 15 pattern cases`() {
        val cases = listOf(
            Triple("no data", "", listOf(1, 0, 0)), Triple("all zero", "0000", listOf(1, 0, 0)),
            Triple("today only counts", "0001", listOf(1, 1, 1)), Triple("today not yet, yesterday counts", "01110", listOf(1, 3, 3)),
            Triple("today counts, run continues", "01111", listOf(1, 4, 4)), Triple("yesterday missed, today not yet", "11100", listOf(1, 0, 3)),
            Triple("one-day gap breaks", "11011", listOf(1, 2, 2)), Triple("best keeps the longest", "1111101", listOf(1, 1, 5)),
            Triple("min 3 ignores level 2", "3323", listOf(3, 1, 2)), Triple("min 3 counts 3 and 4", "3434", listOf(3, 4, 4)),
            Triple("min 4 needs full flowers", "4443", listOf(4, 3, 3)), Triple("before the start never breaks", "----11", listOf(1, 2, 2)),
            Triple("inactive days neither count nor break", "11.1.1", listOf(1, 4, 4)), Triple("missed active day breaks", "11.0.1", listOf(1, 1, 2)),
            Triple("today inactive keeps yesterday", "1111.", listOf(1, 4, 4)),
        )
        for ((name, pattern, want) in cases) {
            val r = streakStats(levels(pattern), want[0], today)
            assertEquals(want[1] to want[2], r.current to r.best, name)
        }
    }

    @Test fun `blooms, counted and activeDays skip days before the start and days off`() {
        val r = streakStats(levels("--4.3041"), 1, today)
        assertEquals(Triple(2, 4, 5), Triple(r.blooms, r.counted, r.activeDays))
    }

    @Test fun `month and year boundary runs carry across`() {
        assertEquals(4, streakStats(levels("1111", "2026-12-02"), 1, "2026-12-02").current)
        assertEquals(5, streakStats(levels("11111", "2027-01-02"), 1, "2027-01-02").current)
    }

    // ---- built from state ----
    private fun seed() = seedAt(now)
    private fun withTicks(s: AppState, id: Id, days: List<String>, k: Int) =
        days.fold(s) { acc, d -> (0 until k).fold(acc) { a, t -> toggleTick(a, id, t, d) } }

    /** A fresh identity created `daysAgo` days before today at 10:00. */
    private fun fresh(s: AppState, daysAgo: Int): Pair<AppState, Id> {
        val out = createIdentity(s, NewIdentity("New", "", s.areas[0].id, null), at(2026, 12, 8, 10).minusSeconds(daysAgo * 86_400L))
        return out to out.identities.last().id
    }

    @Test fun `identityDays gives n days ending today with levels = number of ticks`() {
        val (s, id) = fresh(seed(), 40)
        val t = withTicks(withTicks(s, id, listOf(today), 3), id, listOf(addDays(today, -1)), 4)
        val days = identityDays(t, id, today, UTC)
        assertEquals(31, days.size)
        assertEquals(DayLevel(today, 3, true, false), days.last())
        assertEquals(4, days[29].level)
        assertEquals(addDays(today, -30), days[0].day)
    }

    @Test fun `created mid-month - earlier days are beforeStart, Day 0, best 0`() {
        val (s, id) = fresh(seed(), 0)
        val days = identityDays(s, id, today, UTC)
        assertEquals(true, days.take(30).all { it.beforeStart })
        assertFalse(days.last().beforeStart)
        val all = allIdentityDays(s, id, today, UTC)
        assertEquals(1, all.size)
        assertEquals(StreakStats(0, 0, 0, 0, 1), streakStats(all, 1, today))
    }

    @Test fun `ticks stored before the creation day do not count`() {
        val (s, id) = fresh(seed(), 2)
        val t = withTicks(s, id, listOf(addDays(today, -5), addDays(today, -2), today), 1)
        val r = streakStats(allIdentityDays(t, id, today, UTC), 1, today)
        assertEquals(listOf(1, 1, 2, 3), listOf(r.current, r.best, r.counted, r.activeDays))
    }

    @Test fun `1 am tick counts for the previous day (dayStartHour 4)`() {
        val day = dayKey(at(2026, 12, 7, 1), UTC, 4)
        assertEquals("2026-12-06", day)
        val (s, id) = fresh(seed(), 10)
        val t = toggleTick(s, id, 0, day)
        assertEquals(1, identityDays(t, id, "2026-12-06", UTC).last().level)
        assertEquals(0, identityDays(t, id, "2026-12-07", UTC).last().level)
    }

    @Test fun `a 20-day run from state`() {
        val (s, id) = fresh(seed(), 60)
        val t = withTicks(s, id, List(20) { addDays(today, -it) }, 2)
        assertEquals(20 to 20, streakStats(allIdentityDays(t, id, today, UTC), 1, today).let { it.current to it.best })
        assertEquals(0 to 0, streakStats(allIdentityDays(t, id, today, UTC), 3, today).let { it.current to it.best })
    }

    private fun routineFrom(s: AppState, daysAgo: Int, days: List<Int>): Pair<AppState, Id> {
        val out = addRoutine(s, "Walk", null, at(2026, 12, 8, 10).minusSeconds(daysAgo * 86_400L), days)
        return out to out.routines.last().id
    }

    @Test fun `routine day off neither counts nor breaks - Mon-Fri ticked for 2 weeks gives 10`() {
        val (s, id) = routineFrom(seed(), 30, listOf(1, 2, 3, 4, 5))
        val ticked = (0 until 14).map { addDays(today, -it) }.filter { weekday(it) != 0 && weekday(it) != 6 }
        val t = ticked.take(10).fold(s) { a, d -> toggleRoutine(a, id, d) }
        assertEquals(10, streakStats(allRoutineDays(t, id, today, UTC), 1, today).current)
        val window = routineDays(t, id, today, UTC)
        assertEquals(31, window.size)
        assertFalse(window.first { weekday(it.day) == 0 }.active)
        assertEquals(4, window.first { it.day == today }.level)
    }

    @Test fun `routine missed active day breaks`() {
        val (s, id) = routineFrom(seed(), 30, (0..6).toList())
        val t = listOf(0, 1, 3, 4).fold(s) { a, i -> toggleRoutine(a, id, addDays(today, -i)) }
        assertEquals(2 to 2, streakStats(allRoutineDays(t, id, today, UTC), 4, today).let { it.current to it.best })
    }

    @Test fun `perTickCounts counts each tick over the window`() {
        val (s, id) = fresh(seed(), 60)
        var t = toggleTick(s, id, 0, today)
        t = toggleTick(t, id, 0, addDays(today, -1))
        t = toggleTick(t, id, 3, addDays(today, -1))
        t = toggleTick(t, id, 1, addDays(today, -40))
        assertEquals(listOf(2, 0, 0, 1), perTickCounts(t, id, today, UTC))
    }

    @Test fun `homeDayN picks the max current among Home identities, 0 if none`() {
        val s0 = seed()
        val homes = s0.identities.filter { it.onHome }
        assertEquals(0, homeDayN(s0, today, UTC))
        val b = withTicks(withTicks(s0, homes[0].id, listOf(today), 1), homes[1].id, listOf(today), 1)
        assertEquals(1, homeDayN(b, today, UTC))
        assertEquals(0, homeDayN(homes.fold(b) { st, i -> setOnHome(st, i.id, false).first }, today, UTC))
    }

    @Test fun `homeDayN uses the streak rule`() {
        val s0 = seed()
        val t = withTicks(s0, s0.identities.first { it.onHome }.id, listOf(today), 2)
        assertEquals(1, homeDayN(t, today, UTC))
        assertEquals(0, homeDayN(t.copy(settings = t.settings.copy(streakMinTicks = 3)), today, UTC))
    }

    @Test fun `london - a 10-day run across the DST change gives current 10`() {
        val london = ZoneId.of("Europe/London")
        val day = "2027-04-02" // the clocks went forward on 2027-03-28
        val created = java.time.LocalDateTime.of(2027, 3, 1, 10, 0).atZone(london).toInstant()
        val s0 = createIdentity(createSeed(created, london), NewIdentity("New", "", "x", null), created)
        val id = s0.identities.last().id
        val s = (0 until 10).fold(s0) { a, i -> toggleTick(a, id, 0, addDays(day, -i)) }
        assertEquals(10 to 10, streakStats(allIdentityDays(s, id, day, london), 1, day).let { it.current to it.best })
    }

    // ---- previewRuleChange (streaks.preview.test.ts) ----
    /** Port of src/test/streakRun.ts: `days` days of ticks ending today, the last `hi` of them with 3 ticks. */
    private fun withRun(s: AppState, name: String, days: Int, hi: Int): AppState {
        val i = s.identities.first { it.name == name }
        val log = (0 until days).associate { k -> addDays(today, -k) to if (k < hi) listOf(true, true, true, false) else listOf(true, false, false, false) }
        return s.copy(
            identities = s.identities.map { if (it.id == i.id) it.copy(createdAt = iso(at(2026, 9, 1, 10))) else it },
            checkins = s.checkins + (i.id to log),
        )
    }

    @Test fun `preview lists changed streaks only`() {
        val s = withRun(withRun(seed(), "Strong Body", 40, 31), "Good Friend", 5, 5)
        assertEquals(listOf(RuleChange(s.identities.first { it.name == "Strong Body" }.id, "Strong Body", 40, 31)), previewRuleChange(s, 3, today, UTC))
        assertEquals(emptyList(), previewRuleChange(s, 1, today, UTC))
        assertEquals(listOf(Triple("Strong Body", 40, 0), Triple("Good Friend", 5, 0)), previewRuleChange(s, 4, today, UTC).map { Triple(it.name, it.from, it.to) })
    }

    @Test fun `archived identities are left out`() {
        val s = withRun(seed(), "Strong Body", 4, 0)
        val hidden = s.copy(identities = s.identities.map { if (it.name == "Strong Body") it.copy(archived = true) else it })
        assertEquals(emptyList(), previewRuleChange(hidden, 2, today, UTC))
    }
}
