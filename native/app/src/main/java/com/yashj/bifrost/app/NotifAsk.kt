package com.yashj.bifrost.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

// N9: "Allow notifications?" once, on the first start after the update. Refused: Settings > Reminders says so and
// links to the phone's settings; it is never asked again.

fun shouldAskNotifications(sdk: Int, granted: Boolean, askedBefore: Boolean): Boolean = sdk >= 33 && !granted && !askedBefore

private const val PREFS = "bifrost"
private const val ASKED = "askedNotif"

/** True when the app should ask now; marks it asked, so it is asked at most once. */
fun takeNotificationAsk(context: Context): Boolean {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val granted = context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    val ask = shouldAskNotifications(Build.VERSION.SDK_INT, granted, prefs.getBoolean(ASKED, false))
    if (ask) prefs.edit().putBoolean(ASKED, true).apply()
    return ask
}
