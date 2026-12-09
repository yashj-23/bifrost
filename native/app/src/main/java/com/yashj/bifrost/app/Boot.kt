package com.yashj.bifrost.app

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

/** What start-up found. Newer and Broken get their own screens in N4; until then a plain line. */
sealed interface Boot {
    class Ready(val store: AppStore, val saver: Saver, val photos: Photos, val clock: DayClock) : Boot
    data class Newer(val version: Int) : Boot
    data object Broken : Boot
}

/**
 * Loads the document (TECH-DESIGN §4.2) on the IO threads and builds the store and its saver.
 * Files (DESIGN.md): files/state.json, files/snapshots/, files/photos/.
 */
suspend fun boot(context: Context, scope: CoroutineScope, feel: Feel = androidFeel(context, scope)): Boot {
    val files = context.filesDir
    val doc = FileDocStore(files)
    val snaps = Snapshots(File(files, "snapshots").apply { mkdirs() })
    val photos = Photos(File(files, "photos").apply { mkdirs() })
    val clock = { Instant.now() }
    val zone = { ZoneId.systemDefault() }
    val result = withContext(Dispatchers.IO) { load(doc, snaps, clock(), zone()) }
    val initial = when (result) {
        is LoadResult.Loaded -> result.state
        is LoadResult.Seeded -> result.state
        is LoadResult.Repaired -> result.state
        is LoadResult.Newer -> return Boot.Newer(result.version)
        is LoadResult.Broken -> return Boot.Broken
    }
    val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
    val daily = DailyJobs(snaps, photos, MediaStoreBackupDir(context), version)
    lateinit var store: AppStore
    val saver = Saver(scope, { store.state.value }, doc, { store.onSaveFail(it) }, { store.onSaveOk() })
    store = AppStore(initial, saver, feel, clock, zone, scope, daily)
    return Boot.Ready(store, saver, photos, DayClock(store, saver, scope))
}
