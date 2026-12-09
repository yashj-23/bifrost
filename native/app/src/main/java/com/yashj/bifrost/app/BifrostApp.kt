package com.yashj.bifrost.app

import android.app.Application
import kotlinx.coroutines.MainScope

/** The process: owns the scope that saves and daily jobs run in, so they outlive any one activity. */
class BifrostApp : Application() {
    val scope = MainScope()
}
