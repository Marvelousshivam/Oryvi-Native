package space.oryvi.app

import android.app.UiAutomation
import android.content.Context
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.view.FrameMetrics
import android.view.InputDevice
import android.view.MotionEvent
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.runner.RunWith
import space.oryvi.core.DayLog
import space.oryvi.core.Flow
import space.oryvi.core.OryviData
import java.io.File
import java.time.LocalDate
import java.util.Collections

/** Real touches at real speed, with every frame timed. Test builds are slower than the released app will be. */
@RunWith(AndroidJUnit4::class)
class SmoothTest {
    private val hands: UiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation

    /** When a finger was on the screen, in microseconds. */
    private val moving = mutableListOf<LongRange>()
    private fun swipe(x0: Float, y0: Float, x1: Float, y1: Float, ms: Long) {
        val down = SystemClock.uptimeMillis(); val began = System.nanoTime() / 1000
        fun send(action: Int, k: Float) {
            val e = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x0 + (x1 - x0) * k, y0 + (y1 - y0) * k, 0).apply { source = InputDevice.SOURCE_TOUCHSCREEN }
            hands.injectInputEvent(e, action != MotionEvent.ACTION_MOVE); e.recycle()
        }
        send(MotionEvent.ACTION_DOWN, 0f)
        while (true) { val k = (SystemClock.uptimeMillis() - down) / ms.toFloat(); if (k >= 1f) break; send(MotionEvent.ACTION_MOVE, k); SystemClock.sleep(8) }
        send(MotionEvent.ACTION_UP, 1f); moving += began..System.nanoTime() / 1000
    }

    @Test fun howSmoothItFeels() {
        val context: Context = ApplicationProvider.getApplicationContext(); val today = LocalDate.now()
        var d = OryviData()
        for (c in 0L..12L) for (i in 0L..4L) d = d.withLog(today.minusDays(12 + c * 28 - i), DayLog(Flow.Medium, setOf("Cramps")))
        Store(context).save(Saved(d, Prefs(onboarded = true)))
        val frames = Collections.synchronizedList(mutableListOf<Long>()); val thread = HandlerThread("frames").apply { start() }
        var w = 0f; var h = 0f; var rate = 60f
        ActivityScenario.launch(MainActivity::class.java).use { app ->
            app.onActivity { a ->
                w = a.window.decorView.width.toFloat(); h = a.window.decorView.height.toFloat()
                @Suppress("DEPRECATION") run { rate = a.windowManager.defaultDisplay.refreshRate }
                a.window.addOnFrameMetricsAvailableListener({ _, m, _ -> frames += m.getMetric(FrameMetrics.VSYNC_TIMESTAMP) / 1000 }, Handler(thread.looper))
            }
            if (w == 0f) { val m = context.resources.displayMetrics; w = m.widthPixels.toFloat(); h = m.heightPixels.toFloat() }
            val out = StringBuilder("screen ${rate.toInt()} Hz, so each frame has ${"%.1f".format(1000 / rate)} ms\n")
            fun measure(what: String, act: () -> Unit) {
                frames.clear(); moving.clear(); val began = SystemClock.uptimeMillis(); act(); val took = SystemClock.uptimeMillis() - began
                val f = frames.toList().sorted(); if (f.isEmpty()) { out.append("$what: no frames\n"); return }
                // The gap between drawn frames is what the eye sees. While something moves, a gap of two or more is a stutter.
                val all = frames.toList().zipWithNext()
                // Between swipes the pond draws 24 times a second on purpose, so only the time a finger is moving counts.
                val counted = if (moving.isEmpty()) all else all.filter { (a, b) -> moving.any { a in it && b in it } }
                val gaps = counted.map { (a, b) -> (b - a) / 1000.0 }.filter { it < 200 }.sorted()
                val one = 1000 / rate
                out.append("%-20s %4d frames in %4.1f s (%4.1f a second), stutters %4.1f%%, worst gap %5.1f ms\n".format(what, f.size, took / 1000.0, f.size * 1000.0 / took, 100.0 * gaps.count { it > one * 1.6 } / gaps.size.coerceAtLeast(1), gaps.lastOrNull() ?: 0.0))
            }
            measure("opening the app") { SystemClock.sleep(2500) }
            measure("just watching") { SystemClock.sleep(3000) }
            measure("turning the pond") { repeat(4) { swipe(w * .85f, h * .36f, w * .15f, h * .36f, 600); SystemClock.sleep(250); swipe(w * .15f, h * .36f, w * .85f, h * .36f, 600); SystemClock.sleep(250) } }
            measure("scrolling") { repeat(4) { swipe(w * .5f, h * .75f, w * .5f, h * .3f, 350); SystemClock.sleep(300); swipe(w * .5f, h * .3f, w * .5f, h * .75f, 350); SystemClock.sleep(300) } }
            InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")?.let { File(it, "timing.txt").appendText(out.toString()) }
        }
        thread.quitSafely()
    }
}
