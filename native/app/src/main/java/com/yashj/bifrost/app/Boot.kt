package com.yashj.bifrost.app

import com.yashj.bifrost.data.SnapshotMeta
import com.yashj.bifrost.data.encodeState
import com.yashj.bifrost.data.restoreSnapshot
import com.yashj.bifrost.domain.AppState
import com.yashj.bifrost.domain.createSeed
import com.yashj.bifrost.screens.recovery.Fixed
import android.content.Context
import com.yashj.bifrost.data.DailyJobs
import com.yashj.bifrost.data.FileDocStore
import com.yashj.bifrost.data.LoadResult
import com.yashj.bifrost.data.MediaStoreBackupDir
import com.yashj.bifrost.data.Photos
import com.yashj.bifrost.data.Saver
import com.yashj.bifrost.data.Snapshots
import com.yashj.bifrost.data.load
import com.yashj.bifrost.feel.Feel
import com.yashj.bifrost.feel.androidFeel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.ZoneId

/** What start-up found (TECH-DESIGN §4.2). */
sealed interface Boot {
    class Ready(val store: AppStore, val saver: Saver, val photos: Photos, val clock: DayClock) : Boot

    /** Saved by a newer app. No store is made, so nothing can ever save over it; `raw` is for Export backup. */
    class Newer(val version: Int, val raw: String) : Boot

    /**
     * Unreadable even after repair; the raw document is already pinned as a snapshot. `adopt` and `fresh` write the
     * chosen state and start the app with it; `adopt` throws if that copy can't be read either.
     */
    class Broken(
        val raw: String,
        val snaps: List<SnapshotMeta>,
        val adopt: suspend (id: String) -> Ready,
        val fresh: suspend () -> Ready,
    ) : Boot
}

/**
 * Loads the document (TECH-DESIGN §4.2) on the IO threads and builds the store and its saver.
 * Files (DESIGN.md): files/state.json, files/snapshots/, files/photos/.
 */
suspend fun boot(context: Context, scope: CoroutineScope, feel: Feel = androidFeel(context, scope), files: File = context.filesDir): Boot {
    val doc = FileDocStore(files)
    val snaps = Snapshots(File(files, "snapshots").apply { mkdirs() })
    val photos = Photos(File(files, "photos").apply { mkdirs() })
    val clock = { Instant.now() }
    val zone = { ZoneId.systemDefault() }
    val result = withContext(Dispatchers.IO) { load(doc, snaps, clock(), zone()) }
    val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"

    fun ready(initial: AppState): Boot.Ready {
        val daily = DailyJobs(snaps, photos, MediaStoreBackupDir(context), version)
        lateinit var store: AppStore
        val saver = Saver(scope, { store.state.value }, doc, { store.onSaveFail(it) }, { store.onSaveOk() })
        store = AppStore(initial, saver, feel, clock, zone, scope, daily)
        watchOutside(context, store, scope)
        return Boot.Ready(store, saver, photos, DayClock(store, saver, scope))
    }

    suspend fun adopt(state: AppState): Boot.Ready {
        withContext(Dispatchers.IO) { doc.write(encodeState(state)) }
        return ready(state)
    }

    return when (result) {
        is LoadResult.Loaded -> ready(result.state)
        is LoadResult.Seeded -> ready(result.state)
        is LoadResult.Repaired -> ready(result.state).also { it.store.openSheet(Fixed(result.fixes)) }
        is LoadResult.Newer -> Boot.Newer(result.version, withContext(Dispatchers.IO) { doc.read() } ?: "")
        is LoadResult.Broken -> Boot.Broken(
            result.raw, withContext(Dispatchers.IO) { snaps.list() },
            adopt = { id -> adopt(withContext(Dispatchers.IO) { restoreSnapshot(snaps, id, clock()) }) },
            fresh = { adopt(createSeed(clock(), zone())) },
        )
    }
}
