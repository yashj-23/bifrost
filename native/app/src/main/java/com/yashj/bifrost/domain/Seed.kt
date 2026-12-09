package com.yashj.bifrost.domain

import java.time.Instant
import java.time.ZoneId

// First-run content, port of src/domain/seed.ts (the prototype's AREAS, IDS, ROUT, RULES, NOTES, PRIO, DUMP).
// No fake history: streaks start at 0 (TECH-DESIGN §3.2).

private class SeedArea(val key: String, val n: String, val c: String, val ic: String, val steps: List<String>, val later: List<String>, val done: Int, val rule: String, val keywords: List<String>)
private class SeedIdentity(val n: String, val area: String, val c: String, val iam: String, val lists: Lists)

private val AREAS = listOf(
    SeedArea("study", "Study", "#3B82F6", "book", listOf("Open Chapter 1, solve question 1", "Make 5 flash cards", "Explain it out loud once"), listOf("Chapter 1 exercises", "Solve 2023 PYQ paper", "Revise formulas sheet", "Chapter 2 reading"), 1, "Phone goes in the other room before I study.", listOf("chapter", "exam", "pyq", "revise", "study")),
    SeedArea("coding", "Coding", "#8B5CF6", "code", listOf("Fix the login bug", "Write my guess before asking AI", "Push one commit"), listOf("Add a settings screen", "Read about indexes"), 0, "No AI until I write my own guess.", listOf("code", "bug", "commit", "app", "deploy")),
    SeedArea("gym", "Gym", "#F97316", "gym", listOf("Leg day: 4 × 10 squats", "Stretch 10 minutes"), listOf("Book a form check"), 0, "Gym bag packed the night before.", listOf("gym", "workout", "squat", "run", "stretch")),
    SeedArea("friends", "Friends", "#EC4899", "users", listOf("Call Rahul at 7 pm"), listOf("Plan Sunday cricket"), 0, "Reply to messages after work, not during.", listOf("call", "message", "meet", "birthday")),
)

private val IDS = listOf(
    SeedIdentity("Independent Engineer", "coding", "#8B5CF6", "I am a software engineer who solves problems on my own.", Lists(listOf("What do I know so far?", "Bugs are puzzles, not proof I'm bad"), listOf("My guess before AI", "Read the error message fully"), listOf("Code 25 min, mood or not", "Push one commit a day"), listOf("Curious, not scared"), listOf("Fear of looking stupid", "Panic when nothing works"))),
    SeedIdentity("Focused Student", "study", "#3B82F6", "I am a student who starts before I feel ready.", Lists(listOf("Starting is the hard part, not the work"), listOf("Open the book before the phone"), listOf("Study 25 min, then a break"), listOf("Calm and steady"), listOf("Guilt about yesterday"))),
    SeedIdentity("Calm Learner", "study", "#06B6D4", "I am a learner who stays calm when it gets hard.", Lists(listOf("Hard means I am learning"), listOf("Slow down instead of quitting"), listOf("Re-read once, then try again"), listOf("Patient with myself"), listOf("Shame when I don't get it fast"))),
    SeedIdentity("Strong Body", "gym", "#F97316", "I am someone who shows up for my body.", Lists(listOf("Showing up is the workout"), listOf("Gym bag over the snooze button"), listOf("Warm up, then the first set"), listOf("Proud of the effort"), listOf("Comparing myself to others"))),
    SeedIdentity("Good Friend", "friends", "#EC4899", "I am a friend people can count on.", Lists(listOf("People remember who checked in"), listOf("Reply today, not \"later\""), listOf("One message or call a day"), listOf("Warm and present"), listOf("Awkward about the long gap"))),
)

private val ROUT = listOf("Water 2 L" to "#22D3EE", "Morning sunlight" to "#FACC15", "Read 10 pages" to "#A78BFA", "Walk 20 min" to "#34D399", "No reels before noon" to "#F472B6")

private class SeedFolder(val n: String, val c: String, val icon: String, val kind: FolderKind = FolderKind.Cards, val cards: List<String> = emptyList())

private val OVERVIEW = listOf(SeedFolder("Priorities", "#F59E0B", "star", FolderKind.Priorities), SeedFolder("Notes", "#A78BFA", "note", FolderKind.Notes))

private val RULES = listOf(
    SeedFolder("Environment", "#14B8A6", "home", cards = listOf("Work at the desk, never on the bed.", "Phone in another room while studying.", "Water bottle filled before I sit down.")),
    SeedFolder("Past mistakes", "#F59E0B", "mist", cards = listOf("I planned 10 tasks and did none. Max 3.", "I waited to feel ready. Start before ready.")),
    SeedFolder("Knowledge", "#60A5FA", "bulb", cards = listOf("Same thoughts lead to the same choices.", "Identity grows from small votes, daily.", "Never miss twice.")),
    SeedFolder("Rules", "#E879F9", "rule", cards = listOf("If I open my phone in study time, it goes in the other room.", "No coding with AI before my own guess.")),
)

private val NOTES = listOf("Engineers I admire debug calmly. Copy that." to "Independent Engineer", "Exam dates: maths 2 Jan, physics 5 Jan." to "General", "My best study time is 7 to 9 am." to "Focused Student")
private val PRIO = listOf("study" to "Exam in 3 weeks. Chapter 1 first.", "coding" to "Ship the login fix this week.", "gym" to "4 days a week, legs included.")
private val DUMP = listOf("Buy a new notebook" to DumpType.Task, "App idea: streaks for water" to DumpType.Idea, "Did I reply to Rahul?" to DumpType.Worry, "Ask sir how chapter 4 is marked" to DumpType.Question)

/** Keeps each colour on its first use; a repeat takes the first palette colour nothing in the seed wants. */
private fun uniqueColors(wanted: List<String>): ArrayDeque<String> {
    val taken = wanted.map { it.uppercase() }.toMutableSet()
    val seen = mutableSetOf<String>()
    return ArrayDeque(wanted.map { c ->
        if (seen.add(c.uppercase())) c else PALETTE.first { it !in taken }.also { taken += it }
    })
}

fun createSeed(now: Instant, zone: ZoneId): AppState {
    val createdAt = iso(now)
    val yesterday = addDays(dayKey(now, zone, DEFAULT_SETTINGS.dayStartHour), -1)
    val colors = uniqueColors(AREAS.map { it.c } + IDS.map { it.c } + ROUT.map { it.second } + OVERVIEW.map { it.c } + RULES.map { it.c })

    val areaId = AREAS.associate { it.key to newId() }
    val areas = AREAS.map { Area(areaId.getValue(it.key), it.n, colors.removeFirst(), it.ic, it.keywords, false, createdAt) }
    val steps = AREAS.flatMap { a ->
        (a.steps + a.later).mapIndexed { order, text -> Step(newId(), areaId.getValue(a.key), text, order.toDouble(), if (order < a.done) yesterday else null) }
    }
    val identities = IDS.mapIndexed { order, d ->
        Identity(newId(), d.n, areaId.getValue(d.area), colors.removeFirst(), d.iam, d.lists, null, order < 4, order.toDouble(), false, createdAt)
    }
    val routines = ROUT.mapIndexed { order, (name) -> Routine(newId(), name, colors.removeFirst(), (0..6).toList(), order.toDouble(), false, createdAt) }
    val overview = OVERVIEW.mapIndexed { order, f -> Folder(newId(), Section.Overview, f.n, colors.removeFirst(), f.icon, f.kind, order.toDouble(), null) }
    val playbook = RULES.mapIndexed { order, f -> Folder(newId(), Section.Playbook, f.n, colors.removeFirst(), f.icon, FolderKind.Cards, order.toDouble(), null) }

    fun card(folderId: Id, text: String, order: Int, identityId: Id? = null) =
        Card(newId(), folderId, text, identityId, PinAreas.Some(emptyList()), null, null, order.toDouble(), createdAt)

    val notes = overview.first { it.kind == FolderKind.Notes }
    val noteCards = NOTES.mapIndexed { order, (t, tag) -> card(notes.id, t, order, identities.firstOrNull { it.name == tag }?.id) }
    val playbookCards = playbook.flatMapIndexed { fi, f ->
        val own = RULES[fi].cards.mapIndexed { i, t -> card(f.id, t, i) }
        if (f.name != "Rules") own else own + AREAS.mapIndexed { i, a -> card(f.id, a.rule, own.size + i) }
    }

    return AppState(
        schemaVersion = CURRENT_SCHEMA,
        createdAt = createdAt,
        areas = areas,
        steps = steps,
        routines = routines,
        routineLog = emptyMap(),
        identities = identities,
        checkins = emptyMap(),
        priorities = PRIO.map { (a, line) -> Priority(areaId.getValue(a), line) },
        folders = overview + playbook,
        cards = noteCards + playbookCards,
        dump = DUMP.map { (t, type) -> DumpItem(newId(), t, type, createdAt) },
        dailyPlan = emptyList(),
        pinSeen = emptyMap(),
        ritual = Ritual(null, null, emptyList()),
        settings = DEFAULT_SETTINGS,
    )
}
