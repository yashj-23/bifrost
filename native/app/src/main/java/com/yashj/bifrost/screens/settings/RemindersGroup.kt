package com.yashj.bifrost.screens.settings

import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.domain.DEFAULT_SETTINGS
import com.yashj.bifrost.domain.Slot
import com.yashj.bifrost.domain.timeOf
import com.yashj.bifrost.domain.withTime
import com.yashj.bifrost.nav.collectShown
import com.yashj.bifrost.ui.Card2
import com.yashj.bifrost.ui.Mut
import com.yashj.bifrost.ui.RubyLight
import com.yashj.bifrost.ui.Sky
import com.yashj.bifrost.ui.Toggle
import com.yashj.bifrost.ui.txt
import java.time.LocalTime

private val NAMES = mapOf(Slot.Morning to "Morning", Slot.Afternoon to "Afternoon", Slot.Night to "Night")

/** Settings > Reminders: each of the three on or off, its time (tap to change), and whether the phone lets them show. */
@Composable
fun RemindersGroup(store: AppStore) {
    val s by store.state.collectShown()
    val r = s.settings.reminders
    val context = LocalContext.current
    fun save(slot: Slot, t: LocalTime?) = store.act { it.copy(settings = it.settings.copy(reminders = withTime(it.settings.reminders, slot, t))) }

    Column {
        NotificationsOff()
        for (slot in Slot.entries) {
            val name = NAMES.getValue(slot)
            val t = timeOf(r, slot)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Toggle(name, t != null, { on -> save(slot, if (on) timeOf(DEFAULT_SETTINGS.reminders, slot) else null) }, Modifier.weight(1f))
                if (t != null) {
                    val label = "%02d:%02d".format(t.hour, t.minute)
                    BasicText(
                        label,
                        Modifier.padding(start = 12.dp).widthIn(min = 64.dp).clip(RoundedCornerShape(12.dp)).background(Card2)
                            .semantics { contentDescription = "$name reminder at $label. Change time" }
                            .clickable(role = Role.Button) {
                                TimePickerDialog(context, android.R.style.Theme_DeviceDefault_Dialog_Alert, { _, h, m -> save(slot, LocalTime.of(h, m)) }, t.hour, t.minute, true).show()
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        style = txt(15, FontWeight.SemiBold, Sky),
                    )
                }
            }
        }
        BasicText(
            "If reminders come late, set Bifrost's battery use to Unrestricted.",
            Modifier.padding(top = 4.dp),
            style = txt(12.5f, color = Mut, align = TextAlign.Start),
        )
    }
}

/** Shown only while the phone blocks Bifrost's notifications; checked again each time the app comes back. */
@Composable
private fun NotificationsOff() {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    fun enabled() = context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
    var on by remember { mutableStateOf(enabled()) }
    DisposableEffect(owner) {
        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) on = enabled() }
        owner.lifecycle.addObserver(o)
        onDispose { owner.lifecycle.removeObserver(o) }
    }
    if (on) return
    Row(Modifier.padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicText("Notifications are off for Bifrost", Modifier.weight(1f), style = txt(14, FontWeight.SemiBold, RubyLight, TextAlign.Start))
        BasicText(
            "Turn on",
            Modifier.clip(RoundedCornerShape(12.dp)).background(Card2)
                .clickable(role = Role.Button) {
                    context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                }
                .padding(horizontal = 14.dp, vertical = 8.dp),
            style = txt(14, FontWeight.SemiBold, Sky),
        )
    }
}
