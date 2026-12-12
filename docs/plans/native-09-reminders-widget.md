# N9: reminders, the W1 widget, and 4 N8 leftovers — implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or
> superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Three daily reminders carrying the day's Playbook cards, a 2×2 "days going" widget, and four fixes from
the N8 review, all before 1.0.

**Architecture:**
- **Pure parts, unit-tested on the JVM:** reminder times, reminder text, and the widget's model.
- **Android parts, each thin, device-tested:**
  - an `AlarmManager` scheduler with one receiver;
  - a notifier;
  - a widget provider that shows a bitmap the app draws itself.
- **Hooks in Boot:** keep alarms in step with the reminder settings, and the widget in step with the document.

**Tech stack:** Kotlin, Compose (foundation only), kotlinx.serialization, framework `AlarmManager`,
`NotificationManager`, `AppWidgetProvider` + `RemoteViews`. No new libraries.

**Spec:** `docs/superpowers/specs/2026-12-12-n9-reminders-widget-design.md` (approved 2026-12-12).

## Global Constraints
- Package `com.yashj.bifrost`; app id stays `com.yashj.bifrost.next`; minSdk 31, targetSdk 36.
- **No new dependencies.** Device tests use the existing `ui-test-junit4` + `androidx.test:runner`.
- **Saved file:** must stay byte-identical to the web app's when the new `afternoon` field is unchanged:
  - `@EncodeDefault(NEVER)`, default `"14:00"`;
  - null = off.
- **Default times:** morning `"08:00"`, afternoon `"14:00"`, night `"21:30"` (existing `DEFAULT_SETTINGS`).
- **Copy (exact):**
  - Reminder titles:
    - `"Next: <step text>"`
    - `"Day <N> · open Bifrost"`
    - `"From your Playbook"`
    - `"Tonight's check-in · <k> of <n> done"`
  - Widget lines: `"days going"`, `"Check in tonight"`, `"Done today ✓"`, `"Open Bifrost"`.
  - Settings group `"Reminders"`; rows `"Morning"`, `"Afternoon"`, `"Night"`.
  - Permission-off row `"Notifications are off for Bifrost"` with button `"Turn on"`.
  - Samsung hint: `"If reminders come late, set Bifrost's battery use to Unrestricted."`
  - Widget picker label: `"Bifrost · days going"`.
- **"Counted today":** `ticksOf(s, id, today).count { it } >= s.settings.streakMinTicks`.
- **Day count:** `homeDayN(s, today, zone)`.
- **Alarm window:** `REMINDER_WINDOW_MS = 10 * 60_000`. Widget pushes are debounced to at most one every `2_000` ms.
- **Widget colours** (from the board):
  - background `#0D0D13` at 94 % with a top-left violet light (`#8B5CF6` at 20 %);
  - rim `#FFFFFF` at 8 %, corner 24 dp;
  - number white with a violet glow;
  - line red `#FB7185` / green `#86EFAC`;
  - muted `#A3A5AF`.
- **Phone rules** (every on-device step):
  - check Bifrost is in front before any tap;
  - never open the photo picker;
  - undo every check-in made;
  - keep Flowers mode and font_scale 1.0;
  - don't touch the Day 1 check-in.
- **Scripts:**
  - JVM tests: `native/test.sh`.
  - Device tests: `native/atest.sh [Class…]`. It uninstalls the app, so run `native/install.sh` afterwards.

## Review Focus
1. Reminder at a time already past today → it must go to tomorrow, never fire at once. Also across a DST day.
2. The app never opened today, so there is no saved plan for today → the reminder uses the same 3 cards the app will plan (`planDays` in memory), not "no cards".
3. The document can't load (Boot is not Ready) when a reminder fires or the day alarm runs → skip quietly, never crash, still reschedule.
4. Reminders turned off in Settings, or the phone restarted, or the clock changed → no stale alarm fires; the remaining ones are set again.
5. The widget after a restore, an identity archived or taken off Home, or with 0 Home identities → correct count and dots, no crash.

Each line's test lives in the task that owns the code (marked RF1–RF5).

---

### Task 1: `afternoon` reminder in the saved settings

**Files:**
- Modify: `app/src/main/java/com/yashj/bifrost/domain/Model.kt` (`Reminders`)
- Test: `app/src/test/java/com/yashj/bifrost/domain/RemindersJsonTest.kt`

**Interfaces:**
- Produces: `data class Reminders(val morning: String?, val night: String?, @EncodeDefault(NEVER) val afternoon: String? = "14:00")`

- [ ] **Step 1: Write the failing tests**
  - `webSettingsDecodeWithAfternoonDefault`: decode `{"morning":"08:00","night":"21:30"}` → `afternoon == "14:00"`.
  - `unchangedAfternoonIsNotWritten`: `AppJson.encodeToString(DEFAULT_SETTINGS.reminders)` has no `"afternoon"`.
  - `afternoonOffIsWrittenAsNull`: `copy(afternoon = null)` encodes `"afternoon":null` and decodes back to null.
  - The existing web byte-equivalence tests stay green.
- [ ] **Step 2:** `./test.sh` → FAIL (no `afternoon`).
- [ ] **Step 3:** Add the field as in Interfaces.
- [ ] **Step 4:** `./test.sh` → PASS, whole suite.
- [ ] **Step 5:** Commit `feat(n9): afternoon reminder time in settings (web-identical when unchanged)`.

### Task 2: reminder times (pure)

**Files:**
- Create: `app/src/main/java/com/yashj/bifrost/domain/ReminderTimes.kt`
- Test: `app/src/test/java/com/yashj/bifrost/domain/ReminderTimesTest.kt`

**Interfaces:**
- Produces:
  - `enum class Slot { Morning, Afternoon, Night }`
  - `fun timeOf(r: Reminders, slot: Slot): LocalTime?`: parses "HH:MM"; null or malformed → null.
  - `fun withTime(r: Reminders, slot: Slot, t: LocalTime?): Reminders`: writes "HH:MM" (zero-padded) or null.
  - `fun nextFire(now: ZonedDateTime, t: LocalTime): ZonedDateTime`: today at `t` if strictly after `now`, else tomorrow at `t`. Built with `ZonedDateTime.of(date, t, zone)`, so a time inside a DST gap moves forward, as java.time does.
  - `fun nextDayStart(now: ZonedDateTime, dayStartHour: Int): ZonedDateTime`: next `dayStartHour:00` strictly after `now`.

- [ ] **Step 1: Failing tests**
  - `laterTodayFiresToday` (now 07:00, t 08:00 → today 08:00).
  - `pastOrEqualGoesToTomorrow` (now 08:00 → tomorrow; now 22:00, t 21:30 → tomorrow) — RF1.
  - `dstSpringForwardDay` (Europe/London 2027-03-28, t 01:30 → 02:30 local).
  - `malformedTimeIsOff` ("8am" → null).
  - `withTimePadsAndRoundTrips`.
  - `nextDayStartAt4`.
- [ ] **Step 2:** FAIL (unresolved). **Step 3:** implement. **Step 4:** `./test.sh` PASS.
- [ ] **Step 5:** Commit `feat(n9): reminder times and next fire (pure)`.

### Task 3: reminder text (pure)

**Files:**
- Create: `app/src/main/java/com/yashj/bifrost/domain/ReminderText.kt`
- Test: `app/src/test/java/com/yashj/bifrost/domain/ReminderTextTest.kt`

**Interfaces:**
- Consumes: `Slot` (Task 2), `planDays`, `todaysCards`, `homeTodoArea`, `nextStep`, `ticksOf`, `homeDayN`.
- Produces:
  - `data class ReminderText(val title: String, val text: String?)`
  - `fun reminderText(s: AppState, slot: Slot, today: DayKey, zone: ZoneId): ReminderText?`: null means skip this one.
  - `fun checkedIn(s: AppState, today: DayKey): Pair<Int, Int>`: (counted, Home identities), using the Global Constraints rule.
- **Rules:**
  - Cards = `todaysCards(planDays(s, today), today)`. In memory only, never saved: Review Focus RF2.
  - Slot k uses card k (0, 1, 2) if it exists. The text is the card's full `text`, trimmed.
  - **Morning:** title `"Next: ${step.text}"` when `homeTodoArea` has a `nextStep`, else `"Day $N · open Bifrost"`.
  - **Afternoon:** `"From your Playbook"`; null when it has no card.
  - **Night:** with n > 0 and counted < n → `"Tonight's check-in · $counted of $n done"`, else `"From your Playbook"`. Null only when it would be "From your Playbook" with no card.

- [ ] **Step 1: Failing tests** (build states with the seed helpers the domain tests already use):
  - `morningShowsFirstStepAndCard1`
  - `morningWithoutStepShowsDayN`
  - `afternoonShowsCard2`
  - `afternoonWithoutCardIsSkipped`
  - `nightBeforeCheckInCountsHomeIdentities` ("1 of 4")
  - `nightAfterAllCountedIsPlaybook`
  - `noPlanForTodayUsesTheCardsTheAppWillPlan` (RF2): equal to `todaysCards(planDays(s,today),today)[k]`.
  - `streakRuleAppliesToCheckedIn` (`streakMinTicks = 3`, 2 ticks → not counted).
- [ ] **Steps 2–4:** RED, implement, `./test.sh` GREEN.
- [ ] **Step 5:** Commit `feat(n9): what each reminder says (pure)`.

### Task 4: widget model (pure)

**Files:**
- Create: `app/src/main/java/com/yashj/bifrost/domain/WidgetModel.kt`
- Test: `app/src/test/java/com/yashj/bifrost/domain/WidgetModelTest.kt`

**Interfaces:**
- Consumes: `checkedIn` and its rule (Task 3), `homeDayN`.
- Produces:
  - `data class WidgetDot(val color: String, val counted: Boolean)`
  - `data class WidgetModel(val dayN: Int, val dots: List<WidgetDot>, val done: Boolean, val line: String)`
  - `fun widgetModel(s: AppState, today: DayKey, zone: ZoneId): WidgetModel`
- **Rules:**
  - Dots: Home identities (not archived, `onHome`, by `order`, max 4), in their colours.
  - `done` = dots non-empty and all counted.
  - `line`: "Open Bifrost" when there are no dots; "Done today ✓" when done; else "Check in tonight".

- [ ] **Step 1: Failing tests** (RF5):
  - `countAndDotsMatchHome`
  - `doneWhenAllCounted`
  - `archivedOrOffHomeLeavesTheDots`
  - `noHomeIdentitiesSaysOpenBifrost`
  - `dayNEqualsHome` (== `homeDayN`)
- [ ] **Steps 2–4:** RED, implement, GREEN.
- [ ] **Step 5:** Commit `feat(n9): widget model (pure)`.

### Task 5: alarms, receiver and notifications

**Files:**
- Create in `app/src/main/java/com/yashj/bifrost/reminders/`:
  - `ReminderScheduler.kt`
  - `ReminderReceiver.kt`
  - `Notifier.kt`
- Create: `app/src/main/res/drawable/ic_notify.xml` (a monochrome three-band arc vector, 24 dp).
- Modify: `app/src/main/AndroidManifest.xml`
  - permissions `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`;
  - receiver `.reminders.ReminderReceiver`, `exported=false`, with intent-filters for `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, `MY_PACKAGE_REPLACED`.
- Modify: `app/src/main/java/com/yashj/bifrost/app/Boot.kt`: when Ready, collect `state.map { it.settings.reminders to it.settings.dayStartHour }.distinctUntilChanged()` → `ReminderScheduler.scheduleAll`.
- Test: `app/src/androidTest/java/com/yashj/bifrost/reminders/ReminderTest.kt`

**Interfaces:**
- Consumes: Tasks 2–3.
- Produces:
  - `object ReminderScheduler`:
    - `fun scheduleAll(context: Context, r: Reminders, dayStartHour: Int, now: ZonedDateTime = ZonedDateTime.now())`:
      - for each slot, `setWindow(RTC_WAKEUP, nextFire, REMINDER_WINDOW_MS, pi(slot))`, or `cancel(pi(slot))` when off;
      - plus the day alarm `setWindow(RTC_WAKEUP, nextDayStart, REMINDER_WINDOW_MS, piDay)`.
    - `fun pendingFor(context: Context, slot: Slot?, create: Boolean): PendingIntent?`: `slot == null` is the day alarm. Request codes 1–3 for the slots, 9 for the day alarm; `FLAG_IMMUTABLE`; `FLAG_NO_CREATE` when `!create`.
  - `ReminderReceiver : BroadcastReceiver`:
    - actions `com.yashj.bifrost.REMIND` (extra `slot`) and `com.yashj.bifrost.DAY`, plus the system ones;
    - runs in `goAsync()` on the app scope;
    - `(applicationContext as BifrostApp).boot()`. Not Ready → skip the work but still `scheduleAll` from `DEFAULT_SETTINGS` (RF3).
    - REMIND → `Notifier.show(slot, reminderText(...))`;
    - DAY and the system actions (restart, time change, update) → `pushWidget` (Task 6; until Task 6 lands, a no-op hook), so the widget is right after a restart;
    - always `scheduleAll` again afterwards (RF4).
  - `object Notifier`:
    - `fun ensureChannel(context: Context)`: id `"reminders"`, name `"Reminders"`, `IMPORTANCE_DEFAULT`.
    - `fun show(context: Context, slot: Slot, t: ReminderText)`:
      - notification id = `slot.ordinal + 1`;
      - `BigTextStyle(t.text)`;
      - tap → `MainActivity` (`FLAG_IMMUTABLE`, `NEW_TASK or CLEAR_TOP`);
      - `setAutoCancel(true)`.
      - When `areNotificationsEnabled()` is false: does nothing.

- [ ] **Step 1: Failing device tests** (grant `POST_NOTIFICATIONS` through `uiAutomation.grantRuntimePermission` in `@Before`):
  - `scheduleAllSetsEnabledSlotsAndDay`: `pendingFor(slot, create=false) != null` for the 3 slots and the day alarm.
  - `turningAfternoonOffCancelsIt` (RF4).
  - `firingMorningPostsNotification`: send the REMIND broadcast to the receiver; within 5 s `activeNotifications` has id 1 with the expected title.
  - `bootActionReschedules` (RF4).
- [ ] **Step 2:** `./atest.sh com.yashj.bifrost.reminders.ReminderTest` → FAIL.
- [ ] **Step 3:** Implement. Boot hook as in Files.
- [ ] **Step 4:** Tests PASS; `./test.sh` PASS.
- [ ] **Step 5:** Commit `feat(n9): three daily reminders (alarms, receiver, notifications)`.

### Task 6: the W1 widget

**Files:**
- Create in `app/src/main/java/com/yashj/bifrost/widget/`:
  - `WidgetArt.kt`
  - `DaysWidget.kt`
  - `WidgetPush.kt`
- Create in `app/src/main/res/`:
  - `layout/widget_days.xml`: a `FrameLayout` with one `ImageView` `@+id/art`, scaleType `fitCenter`.
  - `xml/widget_days_info.xml`:
    - `minWidth`/`minHeight` 110dp;
    - `targetCellWidth`/`targetCellHeight` 2;
    - `resizeMode="none"`;
    - `updatePeriodMillis="0"`;
    - `previewLayout="@layout/widget_days_preview"`;
    - `description`.
  - `layout/widget_days_preview.xml`: shows `@drawable/widget_preview`, a vector that sketches W1.
  - `values/strings.xml`: `widget_label` = "Bifrost · days going".
- Modify: `AndroidManifest.xml`: a receiver `.widget.DaysWidget` with the `APPWIDGET_UPDATE` filter and its meta-data.
- Modify: `Boot.kt`: when Ready, `combine(store.state, store.today) { s, d -> widgetModel(s, d, zone()) }.distinctUntilChanged().debounce(2_000).collect { pushWidget(context, it) }`.
- Modify: `ReminderReceiver` DAY and system actions → `pushWidget`.
- Test: `app/src/androidTest/java/com/yashj/bifrost/widget/WidgetTest.kt`

**Interfaces:**
- Consumes: `WidgetModel` (Task 4).
- Produces:
  - `fun drawWidget(context: Context, m: WidgetModel, sizePx: Int): Bitmap`: draws W1 as on the board, in Global Constraints colours.
    - Fonts from `resources.getFont(R.font.doto)` / `R.font.geist`.
    - Glow with `Paint.setShadowLayer`.
    - Dots 9 dp: hollow 1.5 dp ring when not counted, filled with a glow when counted.
  - `fun pushWidget(context: Context, m: WidgetModel)`:
    - every `DaysWidget` id gets `RemoteViews(widget_days)` with the bitmap;
    - size from `OPTION_APPWIDGET_MIN_WIDTH`, else 150 dp;
    - click → `MainActivity`.
  - `class DaysWidget : AppWidgetProvider`: `onUpdate`/`onAppWidgetOptionsChanged` → boot, then `pushWidget(widgetModel(...))`.

- [ ] **Step 1: Failing device tests:**
  - `drawsNonBlankArt`: the centre-top area has bright pixels; the corner is transparent.
  - `countedDotIsFilled`: the pixel at the dot's centre is close to its colour when counted, and near the background when not.
  - `providerIsInstalled`: `AppWidgetManager.getInstalledProvidersForPackage` lists `DaysWidget`.
  - `pushWithNoWidgetsDoesNothing` (no crash).
  - `dayAndBootActionsPushTheWidget`: sending DAY and `BOOT_COMPLETED` to the receiver calls `onPush`.
  - `tickUpdatesModel`: `act` a tick through `TestApp`, advance 2 s, then the latest pushed model (captured through a test hook `var onPush: ((WidgetModel) -> Unit)?` in `WidgetPush.kt`) has the dot counted.
- [ ] **Steps 2–4:** RED, implement, GREEN; `./test.sh` PASS.
- [ ] **Step 5:** Commit `feat(n9): W1 home-screen widget (days going, check-in dots)`.

### Task 7: Reminders in Settings, and asking for permission

**Files:**
- Create: `app/src/main/java/com/yashj/bifrost/screens/settings/RemindersGroup.kt`
- Modify: `SettingsSheet.kt`: `Label("Reminders")` + `RemindersGroup(store)` after Vibration, before Streak rule.
- Create: `app/src/main/java/com/yashj/bifrost/app/NotifAsk.kt`:
  - `fun shouldAskNotifications(sdk: Int, granted: Boolean, askedBefore: Boolean): Boolean` = `sdk >= 33 && !granted && !askedBefore`;
  - `askedBefore` is kept in `SharedPreferences("bifrost", "askedNotif")`.
- Modify: `MainActivity.kt`: when Ready, on the first start, `registerForActivityResult(RequestPermission())` for `POST_NOTIFICATIONS` if `shouldAskNotifications(...)`; set `askedNotif = true`.
- Tests:
  - `app/src/test/java/com/yashj/bifrost/app/NotifAskTest.kt`
  - `app/src/androidTest/java/com/yashj/bifrost/screens/settings/RemindersGroupTest.kt`

**Interfaces:**
- Consumes: `Slot`, `timeOf`, `withTime` (Task 2).
- Produces: `@Composable fun RemindersGroup(store: AppStore)`.
  - **Rows:**
    - three rows, each a `Toggle(name, on)` with the time on the right ("08:00", tag `"time-<slot>"`);
    - tapping the time opens `android.app.TimePickerDialog` (24 h, dark theme) and saves through `withTime`;
    - turning a reminder on again restores its default time.
  - **Permission off** (`NotificationManagerCompat`-free check: `NotificationManager.areNotificationsEnabled()`):
    - shows the off row;
    - `"Turn on"` opens `Settings.ACTION_APP_NOTIFICATION_SETTINGS`.
  - **Always:** the Samsung hint in muted 12.5 sp.

- [ ] **Step 1: Failing tests:**
  - JVM `asksOnlyOnApi33PlusWhenNotGrantedAndNotAsked` (4 cases).
  - Device:
    - `showsThreeRowsWithDefaultTimes`
    - `turningAfternoonOffSavesNull`
    - `turningItBackOnRestores1400`
    - `hintIsShown`
- [ ] **Steps 2–4:** RED, implement, GREEN.
- [ ] **Step 5:** Commit `feat(n9): Reminders settings and the notification permission`.

### Task 8: closing the note twice (N8 leftover 1)

**Files:**
- Modify: `screens/identity/IdentityPage.kt`:
  - `closeNote()` returns at once when `closing`;
  - opening the note returns when `noteOpen && !closing`.
- Test: `androidTest/.../screens/identity/NoteCardTest.kt` or `NoteHoldTest.kt`.

- [ ] **Step 1: Failing tests:**
  - `secondCloseDuringCloseDoesNothing`: open, click "Close note", advance 200 ms, press Back via `Espresso.pressBack` or `onBackPressedDispatcher` on the activity, advance 1 s. Then: `Moment.Close` played once (count through `TestApp.feel`, the `FakeFeel` the device tests already use), and the note is gone.
  - `openNoteWhileOpenDoesNotRestart`: TalkBack "Open note" action while open → the note is still shown and `Moment.NoteOpen` played once.
- [ ] **Steps 2–4:** RED, fix, GREEN.
- [ ] **Step 5:** Commit `fix(n8): a second close or open during the note's motion does nothing`.

### Task 9: TopLayer owner (N8 leftover 2)

**Files:**
- Modify: `ui/TopLayer.kt`:
  - `var owner: Any? by mutableStateOf(null)` (private set);
  - `fun show(owner: Any, content: @Composable () -> Unit)`;
  - `fun clear(owner: Any)`: clears only if `this.owner === owner`.
- Modify: `app/Root.kt`: `top.content?.let { c -> key(top.owner) { c() } }`.
- Modify: `IdentityPage.kt`: `SideEffect { top.show(id, layer) }`, `DisposableEffect(top) { onDispose { top.clear(id) } }`. The owner token is a `remember { Any() }`, not `id`, so two pages of the same identity can't share it.
- Test: `app/src/test/java/com/yashj/bifrost/ui/TopLayerTest.kt`

- [ ] **Step 1: Failing test** `clearByOldOwnerKeepsNewContent`: `show(a, …)`, `show(b, …)`, `clear(a)` → content is b's, owner b; `clear(b)` → null.
- [ ] **Steps 2–4:** RED, implement, GREEN; the identity device classes stay green.
- [ ] **Step 5:** Commit `fix(n8): TopLayer clears only its own owner's content`.

### Task 10: SwipeTabs tap-then-drag (N8 leftover 3)

**Files:**
- Modify: `ui/SwipeTabs.kt`: replace the `settledPage` collector with `snapshotFlow { pager.isScrollInProgress to pager.settledPage }.filter { !it.first }.collect { (_, p) -> if (p != current) change(options[p].first) }`. Any stop, including one where a drag cancelled a tap's animation, makes the saved tab match the page.
- Test: `androidTest/.../screens/todo/TodoSectionTest.kt`

- [ ] **Step 1: Failing test** `tapThenDragBackKeepsTabAndPageTogether`:
  - with `mainClock.autoAdvance = false`, tap "Brain dump";
  - advance 80 ms;
  - swipe the pager right (back toward Areas) from mid-page y=900;
  - advance 1 s;
  - assert `app.s.settings.todoTab` matches the page whose content is displayed (Areas content shown ⇔ `TodoTab.Areas`).
- [ ] **Steps 2–4:** RED, fix, GREEN; Streaks swipe tests stay green.
- [ ] **Step 5:** Commit `fix(n8): a drag that cancels a tab tap leaves tab and page in agreement`.

### Task 11: the scroll test gap (N8 leftover 4)

**Files:** Modify `androidTest/.../screens/identity/NoteHoldTest.kt`.

- [ ] **Step 1:** In `verticalScrollFromRingDoesNotOpen`:
  - read the ring's `boundsInRoot.top` before the gesture and after it;
  - assert it moved up by at least 40 px.
  - Watch it fail first by temporarily making the gesture move 0 px (`moveBy(Offset(0f, 0f))`): the assert must fail. Then restore it.
- [ ] **Step 2:** Run → PASS.
- [ ] **Step 3:** Commit `test(n8): the ring scroll test checks that the page scrolled`.

### Task 12: version, full suites, phone check

**Files:** Modify `app/build.gradle.kts`: `versionCode = 900`, `versionName = "0.9.0-next"`.

- [ ] **Step 1:** `./test.sh` → all pass. `./atest.sh` (whole, in the background) → all pass. Then `./install.sh`.
- [ ] **Step 2:** On the M13, keeping the phone rules, check:
  - [ ] the "Allow notifications?" prompt appears once;
  - [ ] Settings shows Reminders with 08:00 / 14:00 / 21:30;
  - [ ] a reminder set 2 min ahead arrives within the window, with the right title and card, then restore its time;
  - [ ] Yash adds the widget (or `adb` can't: ask him), and it shows Day N and the dots;
  - [ ] a tick and its undo flip one dot within ~3 s;
  - [ ] the hold and the note still run at about 60 fps (`hold.sh`).
- [ ] **Step 3:** Commit `chore(n9): version 0.9.0`.
