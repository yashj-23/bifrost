package com.yashj.bifrost.reminders

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.yashj.bifrost.MainActivity
import com.yashj.bifrost.R
import com.yashj.bifrost.domain.ReminderText
import com.yashj.bifrost.domain.Slot
import com.yashj.bifrost.domain.mainLine

/** Posts a reminder. One channel; the phone's own notification sound (Yash can change it in phone settings). */
object Notifier {
    const val CHANNEL = "reminders"

    fun ensureChannel(context: Context) {
        context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CHANNEL, "Reminders", NotificationManager.IMPORTANCE_DEFAULT))
    }

    fun show(context: Context, slot: Slot, t: ReminderText) {
        val nm = context.getSystemService(NotificationManager::class.java)
        if (!nm.areNotificationsEnabled()) return
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val b = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notify)
            .setColor(0xFFA78BFA.toInt())
            .setContentTitle(t.title)
            .setContentIntent(open)
            .setAutoCancel(true)
        t.text?.let { b.setContentText(mainLine(it)).setStyle(Notification.BigTextStyle().bigText(it)) }
        nm.notify(slot.ordinal + 1, b.build())
    }
}
