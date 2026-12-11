package com.yashj.bifrost.app

import android.app.Application
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The process: owns the scope that saves and daily jobs run in, and the one store, so they outlive any activity. */
class BifrostApp : Application() {
    val scope = MainScope()
    private val lock = Mutex()
    private var booted: Boot? = null

    /** Loads once per process; a recreated activity gets the same store. */
    suspend fun boot(): Boot = lock.withLock { booted ?: boot(this, scope).also { booted = it } }

    /** Recovery adopted a copy: a recreated activity gets this store, not the recovery screen again. */
    fun adopted(b: Boot.Ready) { booted = b }
}
