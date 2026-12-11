package com.yashj.bifrost.app

import android.content.Context
import com.yashj.bifrost.domain.widgetModel
import com.yashj.bifrost.reminders.ReminderScheduler
import com.yashj.bifrost.widget.pushWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** How long the widget waits for changes to settle before it is redrawn (a burst of ticks draws it once). */
const val WIDGET_DEBOUNCE_MS = 2_000L

/** Keeps what lives outside the app in step with the document: the reminder alarms and the W1 widget (N9). */
@OptIn(FlowPreview::class)
fun watchOutside(context: Context, store: AppStore, scope: CoroutineScope) {
    val app = context.applicationContext
    scope.launch {
        store.state.map { it.settings.reminders to it.settings.dayStartHour }.distinctUntilChanged()
            .collect { (r, h) -> ReminderScheduler.scheduleAll(app, r, h) }
    }
    scope.launch(Dispatchers.Default) {
        combine(store.state, store.today) { s, day -> widgetModel(s, day, store.zone()) }
            .distinctUntilChanged().debounce(WIDGET_DEBOUNCE_MS)
            .collect { pushWidget(app, it) }
    }
}
