package com.yashj.bifrost.app

import android.content.Context
import com.yashj.bifrost.reminders.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Keeps what lives outside the app in step with the document: the reminder alarms (N9). */
fun watchOutside(context: Context, store: AppStore, scope: CoroutineScope) {
    val app = context.applicationContext
    scope.launch {
        store.state.map { it.settings.reminders to it.settings.dayStartHour }.distinctUntilChanged()
            .collect { (r, h) -> ReminderScheduler.scheduleAll(app, r, h) }
    }
}
