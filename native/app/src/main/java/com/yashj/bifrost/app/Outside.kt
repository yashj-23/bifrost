package com.yashj.bifrost.app

import android.content.Context
import com.yashj.bifrost.domain.Reminders
import com.yashj.bifrost.domain.changedSlots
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
        // At start, keep the alarms Android already holds; after that, set again only the slots whose time changed.
        var prev: Pair<Reminders, Int>? = null
        store.state.map { it.settings.reminders to it.settings.dayStartHour }.distinctUntilChanged().collect { (r, h) ->
            val p = prev
            prev = r to h
            if (p == null) ReminderScheduler.onStart(app, r, h)
            else ReminderScheduler.schedule(app, r, h, changedSlots(p.first, r), day = p.second != h)
        }
    }
    scope.launch(Dispatchers.Default) {
        combine(store.state, store.today) { s, day -> widgetModel(s, day, store.zone()) }
            .distinctUntilChanged().debounce(WIDGET_DEBOUNCE_MS)
            .collect { pushWidget(app, it) }
    }
}
