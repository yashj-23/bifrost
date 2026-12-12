package com.yashj.bifrost.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import android.util.Log
import com.yashj.bifrost.app.BifrostApp
import com.yashj.bifrost.app.Boot
import com.yashj.bifrost.domain.WidgetModel
import com.yashj.bifrost.domain.dayKey
import com.yashj.bifrost.domain.widgetModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

/** W1 (2×2): placed, resized, or asked to refresh by Android. Loads the document as the app does and draws it. */
class DaysWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) = refresh(context)

    override fun onAppWidgetOptionsChanged(context: Context, mgr: AppWidgetManager, id: Int, options: Bundle) = refresh(context)

    private fun refresh(context: Context) {
        val app = context.applicationContext as BifrostApp
        val pending = goAsync()
        app.scope.launch(Dispatchers.Default) {
            try { pushWidget(app, modelNow(app)) } catch (e: Throwable) { Log.w("Bifrost", "widget failed", e) } finally { pending.finish() }
        }
    }
}

/** The widget's model from the saved document now; "Open Bifrost" when it can't be read. */
suspend fun modelNow(app: BifrostApp): WidgetModel {
    val s = (runCatching { app.boot() }.getOrNull() as? Boot.Ready)?.store?.state?.value
        ?: return WidgetModel(0, emptyList(), false, "Open Bifrost")
    val zone = ZoneId.systemDefault()
    return widgetModel(s, dayKey(Instant.now(), zone, s.settings.dayStartHour), zone)
}
