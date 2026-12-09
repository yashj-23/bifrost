package com.yashj.bifrost.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/** What the once-a-day work touches: the daily snapshot, photo clean-up and the daily backup file. */
class DailyJobs(
    val snaps: Snapshots,
    val photos: Photos,
    val backups: BackupDir,
    val appVersion: String,
    val io: CoroutineDispatcher = Dispatchers.IO,
)
