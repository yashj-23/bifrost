package com.yashj.bifrost.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.annotation.VisibleForTesting
import com.yashj.bifrost.MainActivity
import com.yashj.bifrost.R
import com.yashj.bifrost.domain.WidgetModel

/** Tests see every model pushed. */
@VisibleForTesting var onPush: ((WidgetModel) -> Unit)? = null

/** Shows `m` on every W1 widget on the home screen (none placed: nothing to do). Call off the main thread. */
fun pushWidget(context: Context, m: WidgetModel) {
    onPush?.invoke(m)
    val mgr = AppWidgetManager.getInstance(context) ?: return
    val ids = mgr.getAppWidgetIds(ComponentName(context, DaysWidget::class.java))
    if (ids.isEmpty()) return
    val density = context.resources.displayMetrics.density
    val open = PendingIntent.getActivity(
        context, 0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE,
    )
    for (id in ids) {
        val o = mgr.getAppWidgetOptions(id)
        val dp = maxOf(o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH), o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT))
            .takeIf { it > 0 } ?: 150
        val px = (dp.coerceAtMost(220) * density).toInt()
        val views = RemoteViews(context.packageName, R.layout.widget_days).apply {
            setImageViewBitmap(R.id.art, drawWidget(context, m, px))
            setContentDescription(R.id.art, "${m.dayN} days going. ${m.line}")
            setOnClickPendingIntent(R.id.art, open)
        }
        mgr.updateAppWidget(id, views)
    }
}
