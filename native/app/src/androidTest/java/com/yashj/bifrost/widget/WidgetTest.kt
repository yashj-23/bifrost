package com.yashj.bifrost.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import androidx.test.platform.app.InstrumentationRegistry
import com.yashj.bifrost.app.AppStore
import com.yashj.bifrost.data.SaveSink
import com.yashj.bifrost.app.watchOutside
import com.yashj.bifrost.domain.WidgetDot
import com.yashj.bifrost.domain.WidgetModel
import com.yashj.bifrost.domain.createSeed
import com.yashj.bifrost.domain.dayKey
import com.yashj.bifrost.domain.fillTicks
import com.yashj.bifrost.domain.homeIdentities
import com.yashj.bifrost.feel.FakeFeel
import com.yashj.bifrost.reminders.ReminderReceiver
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs

// N9 Task 6: the W1 home-screen widget.
class WidgetTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val size = 400
    private val pushed = mutableListOf<WidgetModel>()

    @After fun clean() { onPush = null }

    private fun model(counted: Boolean) = WidgetModel(12, listOf(WidgetDot("#22C55E", counted), WidgetDot("#3B82F6", false)), false, "Check in tonight")

    private fun bright(c: Int) = Color.red(c) + Color.green(c) + Color.blue(c) > 600

    @Test fun drawsNonBlankArt() {
        val b = drawWidget(context, model(false), size)
        assertEquals(size, b.width)
        assertEquals(0, Color.alpha(b.getPixel(0, 0))) // a rounded corner
        // The day count, top-left: some near-white pixels.
        assertTrue((0 until size / 2).any { x -> (size / 10 until size / 2).any { y -> bright(b.getPixel(x, y)) } })
    }

    @Test fun countedDotIsFilled() {
        val c = dotCenter(0, size)
        val on = drawWidget(context, model(true), size).getPixel(c.x.toInt(), c.y.toInt())
        val off = drawWidget(context, model(false), size).getPixel(c.x.toInt(), c.y.toInt())
        val green = Color.parseColor("#22C55E")
        assertTrue("filled", abs(Color.green(on) - Color.green(green)) < 40 && abs(Color.red(on) - Color.red(green)) < 40)
        assertTrue("hollow", Color.green(off) < 90)
    }

    @Test fun providerIsInstalled() {
        val ps = AppWidgetManager.getInstance(context).getInstalledProvidersForPackage(context.packageName, null)
        assertTrue(ps.any { it.provider.className == DaysWidget::class.java.name })
    }

    @Test fun pushWithNoWidgetsDoesNothing() {
        onPush = { pushed += it }
        pushWidget(context, model(true))
        assertEquals(1, pushed.size)
    }

    @Test fun tickUpdatesModel() {
        onPush = { synchronized(pushed) { pushed += it } }
        val now = Instant.parse("2026-12-10T09:00:00Z")
        val zone = ZoneId.of("UTC")
        val today = dayKey(now, zone, 4)
        val scope = MainScope()
        val store = AppStore(createSeed(now, zone), NoSave(), FakeFeel(), { now }, { zone }, scope)
        val first = homeIdentities(store.state.value)[0].id
        InstrumentationRegistry.getInstrumentation().runOnMainSync { watchOutside(context, store, scope) }
        waitFor { synchronized(pushed) { pushed.lastOrNull() } }
        InstrumentationRegistry.getInstrumentation().runOnMainSync { store.act { fillTicks(it, first, today) } }
        waitFor { synchronized(pushed) { pushed.lastOrNull()?.takeIf { it.dots[0].counted } } }
        scope.cancel()
    }

    @Test fun dayAndBootActionsPushTheWidget() {
        onPush = { synchronized(pushed) { pushed += it } }
        context.sendBroadcast(ReminderReceiver.day(context))
        waitFor { synchronized(pushed) { pushed.firstOrNull() } }
        synchronized(pushed) { pushed.clear() }
        context.sendBroadcast(Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.TEST_BOOT))
        waitFor { synchronized(pushed) { pushed.firstOrNull() } }
    }

    private class NoSave : SaveSink {
        override val pending = false
        override fun schedule() {}
        override fun important() {}
        override suspend fun flush() {}
    }

    private fun <T> waitFor(f: () -> T?): T {
        val end = System.currentTimeMillis() + 8000
        while (System.currentTimeMillis() < end) { f()?.let { return it }; Thread.sleep(100) }
        throw AssertionError("timed out")
    }
}
