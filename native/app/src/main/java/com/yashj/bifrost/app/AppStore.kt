package com.yashj.bifrost.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.yashj.bifrost.data.BackupRun
import com.yashj.bifrost.data.DailyJobs
import com.yashj.bifrost.data.SaveSink
import com.yashj.bifrost.data.bytesFor
import com.yashj.bifrost.data.encodeState
import com.yashj.bifrost.data.photoIdsOf
import com.yashj.bifrost.data.runDailyBackup
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.DayKey
import com.yashj.bifrost.domain.dayKey
import com.yashj.bifrost.domain.iso
import com.yashj.bifrost.domain.planDays
import com.yashj.bifrost.feel.Feel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId

const val SAVE_FAILED_TOAST = "Couldn't save. Trying again…"
const val BACKUP_FAILED_TOAST = "Daily backup couldn't be saved"
private const val BANNER_AFTER = 3

/**
 * The one store (TECH-DESIGN §5), port of src/store/store.ts: the AppState, the UI state and today's day key.
 * Every change goes through act(), which updates the state and schedules a save. Call it on the main thread.
 */
class AppStore(
    initial: AppState,
    private val saver: SaveSink,
    val feel: Feel,
    private val clock: () -> Instant,
    val zone: () -> ZoneId,
    private val scope: CoroutineScope,
    /** The files the daily jobs and a restore touch; null in screen tests. */
    val daily: DailyJobs? = null,
) {
    private val _state = MutableStateFlow(initial)
    val state: StateFlow<AppState> = _state.asStateFlow()

    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    private val _today = MutableStateFlow(dayNow())
    val today: StateFlow<DayKey> = _today.asStateFlow()

    /** The app-open intro has played (or was skipped) since the app started; it plays once per start. */
    var introPlayed by androidx.compose.runtime.mutableStateOf(false)

    private var nextToastId = 0L
    /** The day the once-a-day jobs last ran for; null until the first check. */
    private var ranFor: DayKey? = null

    private fun dayNow(): DayKey = dayKey(clock(), zone(), _state.value.settings.dayStartHour)

    fun act(important: Boolean = false, f: (AppState) -> AppState) {
        _state.update(f)
        if (important) saver.important() else saver.schedule()
    }

    /** Applies a removal and shows "message · Undo" for 5 s; Undo puts the item back into whatever the state is then. */
    fun actUndoable(message: String, f: (AppState) -> Pair<AppState, (AppState) -> AppState>) {
        var undo: (AppState) -> AppState = { it }
        act { s -> f(s).let { (next, u) -> undo = u; next } }
        toast(message, ToastAction("Undo") { act { undo(it) } })
    }

    fun toast(text: String, action: ToastAction? = null) {
        val id = ++nextToastId
        // The action also takes its toast away.
        val wrapped = action?.let { a -> a.copy(run = { a.run(); dismissToast(id) }) }
        // A queued toast with the same text gives way (only the latest Undo stays): repeats never pile up.
        _ui.update { u -> u.copy(toasts = u.toasts.filter { it.text != text } + Toast(id, text, wrapped)) }
    }

    /** For notices that repeat while typing ("Cut to 100 characters"): one in the queue at a time (web Field.tsx). */
    fun toastOnce(text: String) {
        if (_ui.value.toasts.none { it.text == text }) toast(text)
    }

    fun dismissToast(id: Long) = _ui.update { u -> u.copy(toasts = u.toasts.filter { it.id != id }) }

    fun openSheet(sheet: Sheet) = _ui.update { it.copy(sheet = sheet) }
    fun closeSheet() = _ui.update { it.copy(sheet = null) }

    /** The saver's onFail: a toast every time, the sticky banner from the 3rd. */
    fun onSaveFail(failures: Int) {
        toast(SAVE_FAILED_TOAST)
        if (failures >= BANNER_AFTER) _ui.update { it.copy(saveFailed = true) }
    }

    fun onSaveOk() = _ui.update { it.copy(saveFailed = false) }

    /**
     * Updates `today`. The first check of each day plans the Playbook, then (off the main thread) takes the daily
     * snapshot, deletes unused photos and writes the daily backup file. Each step guards itself against repeats.
     */
    fun onDayCheck() {
        val day = dayNow()
        _today.value = day
        if (day == ranFor) return
        ranFor = day
        act { planDays(it, day) }
        val jobs = daily ?: return
        val at = clock()
        val snapshot = _state.value
        scope.launch {
            val run = withContext(jobs.io) {
                // A missed snapshot waits for the next day (or the next start); the document itself is safe.
                runCatching { jobs.snaps.dailyIfNeeded(encodeState(snapshot), photoIdsOf(snapshot), day, at) }
                // Photos go only when no state or snapshot uses them: before the backup reads every photo.
                // The live state, not `snapshot`: a photo set since the jobs started must not be deleted.
                runCatching { jobs.photos.gc({ _state.value }, jobs.snaps, since = at.toEpochMilli() - 1000) }
                runCatching {
                    val photos = if (snapshot.settings.autoBackup) jobs.photos.bytesFor(snapshot) else emptyMap()
                    runDailyBackup(jobs.backups, snapshot, photos, day, at, zone(), jobs.appVersion)
                }.getOrDefault(BackupRun.Failed)
            }
            when (run) {
                BackupRun.Written -> act { it.copy(settings = it.settings.copy(lastBackupAt = iso(at))) }
                BackupRun.Failed -> toast(BACKUP_FAILED_TOAST)
                BackupRun.Skipped -> Unit
            }
        }
    }

    /** Puts a whole new document in (a restore) and writes it now. */
    suspend fun replace(s: AppState) {
        _state.value = s
        _today.value = dayNow()
        saver.important()
        saver.flush()
    }

    /** Work that must outlive the screen that started it (a photo still shrinking when the page closes). */
    fun launch(block: suspend kotlinx.coroutines.CoroutineScope.() -> Unit) = scope.launch(block = block)
}
