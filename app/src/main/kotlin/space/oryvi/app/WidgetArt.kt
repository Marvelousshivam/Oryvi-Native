package space.oryvi.app

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import space.oryvi.core.CycleEngine
import space.oryvi.core.CycleState
import space.oryvi.core.Phase
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

internal enum class Kind { Pond, Ring, Ahead, Mood, Log }

/** What a widget has to show. [open] is false when it may only show a number. */
internal class Sight(val state: CycleState?, val open: Boolean, /** The next date in words. */ val line: String = "", val title: String = "", val question: String = "", val today: String = "", val mood: String? = null)

/** Draws the widgets as pictures, in dp. The caller scales the canvas to the screen. */
internal class WidgetArt(private val light: Typeface, private val regular: Typeface, private val medium: Typeface, private val night: Boolean, fontScale: Float) {
    // Larger text up to what still fits. Screen readers get the words from the widget's description.
    private val grow = fontScale.coerceIn(.9f, 1.3f)
    private val ink = if (night) 0xFFF3ECF8.toInt() else 0xFF2A1636.toInt()
    private val mist = if (night) 0xFFC9BCDC.toInt() else 0xFF5B4568.toInt()
    private val petal = if (night) 0xFFF7A1B5.toInt() else 0xFF9A3568.toInt()
    private val onPetal = if (night) 0xFF3A1030.toInt() else Color.WHITE
    /** Beads that say nothing about phases. */
    private val quiet = if (night) 0xFF9C88C4.toInt() else 0xFF9A7DBD.toInt()
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }

    fun draw(g: Canvas, kind: Kind, w: Float, h: Float, s: Sight) {
        if (kind != Kind.Log) tile(g, w, h, if (kind == Kind.Ahead) DAY else DAWN)
        when (kind) {
            Kind.Pond -> pond(g, w, h, s); Kind.Ring -> ring(g, w, h, s); Kind.Ahead -> ahead(g, w, h, s)
            Kind.Mood -> mood(g, w, h, s)
            Kind.Log -> { val r = min(w, h / TILT) * .39f; pad(g, w / 2, h / 2, r); plus(g, w / 2, h / 2 - r * .04f, r * .24f, petal) }
        }
    }

    private fun flat(color: Int, alpha: Float = 1f): Paint = p.apply { shader = null; style = Paint.Style.FILL; this.color = faded(color, alpha) }
    private fun line(color: Int, width: Float, alpha: Float = 1f): Paint = flat(color, alpha).apply { style = Paint.Style.STROKE; strokeWidth = width }
    private fun filled(s: Shader, alpha: Float = 1f): Paint = flat(Color.BLACK, alpha).apply { shader = s }

    /** Light through water: warm by day, deep by night. */
    private fun tile(g: Canvas, w: Float, h: Float, day: IntArray) {
        val box = RectF(0f, 0f, w, h); val round = min(26f, min(w, h) / 2)
        g.drawRoundRect(box, round, round, filled(LinearGradient(0f, 0f, w * .35f, h, if (night) NIGHT else day, null, Shader.TileMode.CLAMP)))
        val glow = if (night) 0xFFF7E1BE.toInt() else 0xFFFFF4DC.toInt()
        g.drawRoundRect(box, round, round, filled(RadialGradient(w * .78f, h * .1f, w * .6f, faded(glow, if (night) .15f else .75f), faded(glow, 0f), Shader.TileMode.CLAMP)))
    }

    private fun text(g: Canvas, s: String, x: Float, y: Float, size: Float, face: Typeface, color: Int, room: Float, align: Paint.Align = Paint.Align.LEFT) {
        flat(color).apply { typeface = face; textSize = size; textAlign = align }
        // Long words in some languages get smaller instead of running off the edge.
        val wide = p.measureText(s); if (wide > room) p.textSize = size * room / wide
        g.drawText(s, x, y, p)
    }
    /** Broken at spaces, and made smaller until it fits in [most] lines, so one line never looks smaller than the rest. */
    private fun lines(g: Canvas, s: String, x: Float, y: Float, size: Float, color: Int, room: Float, most: Int = 3) {
        flat(color).typeface = regular
        var at = size; var out: List<String>
        do {
            p.textSize = at
            out = s.split(' ').fold(emptyList()) { done, word -> val joined = "${done.lastOrNull()} $word"; if (done.isNotEmpty() && p.measureText(joined) <= room) done.dropLast(1) + joined else done + word }
            val fits = out.size <= most && out.all { p.measureText(it) <= room }; if (!fits) at *= .95f
        } while (!fits && at > size * .6f)
        out.forEachIndexed { i, l -> text(g, l, x, y + i * at * 1.42f, at, regular, color, room) }
    }

    private fun pad(g: Canvas, x: Float, y: Float, r: Float, turn: Float = -.7f, seed: Float = 2f) {
        for (i in 0..1) { val k = r * (1.15f + .17f * i); g.drawOval(RectF(x - k, y + r * .06f - k * TILT, x + k, y + r * .06f + k * TILT), line(RIPPLE, 1f, .28f - .12f * i)) }
        val edge = Path(); leafEdge(turn, seed, r) { first, a, b -> if (first) edge.moveTo(a, b) else edge.lineTo(a, b) }; edge.close()
        g.save(); g.translate(x, y + r * .07f); g.scale(1f, TILT); g.drawPath(edge, flat(if (night) 0xFF110A20.toInt() else 0xFFA98CC6.toInt())); g.restore()
        g.save(); g.translate(x, y); g.scale(1f, TILT)
        val leaf = if (night) intArrayOf(0xFF4B3870.toInt(), 0xFF33254F.toInt()) else intArrayOf(0xFFE2D3EE.toInt(), 0xFFC6AFDC.toInt())
        g.drawPath(edge, filled(RadialGradient(-r * .25f, -r * .35f, r * 1.25f, leaf[0], leaf[1], Shader.TileMode.CLAMP)))
        for (i in 1..8) {
            val at = turn + TURN * i / 9; val end = at + if (i < 5) .10f else -.10f
            val vein = Path(); vein.moveTo(cos(at) * r * .12f, sin(at) * r * .12f); vein.quadTo(cos(at) * r * .5f, sin(at) * r * .5f, cos(end) * r * .9f, sin(end) * r * .9f)
            g.drawPath(vein, line(Color.WHITE, 1f, if (night) .13f else .55f))
        }
        g.restore()
    }

    private fun plus(g: Canvas, x: Float, y: Float, r: Float, color: Int) { g.drawLine(x - r, y, x + r, y, line(color, r * .28f)); g.drawLine(x, y - r, x, y + r, line(color, r * .28f)) }

    private fun flower(g: Canvas, r: Float, open: Float, tint: Int, light: Float, alpha: Float) {
        for (ring in PETALS) {
            val mid = (ring.count - 1) / 2f; val spread = ring.closed + (ring.spread - ring.closed) * open
            val base = mix(0xFF6B3FA0.toInt(), 0xFFB05AA8.toInt(), ring.tone); val tip = mix(mix(0xFFD878A8.toInt(), 0xFFF9BCC9.toInt(), ring.tone), tint, light)
            for (i in (0 until ring.count).sortedByDescending { abs(it - mid) }) {
                val t = (i - mid) / mid; val l = r * ring.length * (1 - .16f * abs(t) * open) * (.86f + .14f * open); val w = r * .40f * (.62f + .38f * open)
                val petal = Path().apply { moveTo(0f, 0f); cubicTo(w * .75f, -l * .18f, w * .95f, -l * .62f, 0f, -l); cubicTo(-w * .95f, -l * .62f, -w * .75f, -l * .18f, 0f, 0f); close() }
                g.save(); g.rotate(t * spread)
                g.drawPath(petal, filled(LinearGradient(0f, 0f, 0f, -l, faded(base, alpha), faded(tip, alpha), Shader.TileMode.CLAMP)))
                g.drawPath(petal, line(mix(0xFF4A2078.toInt(), tip, .45f), max(.5f, l * .006f), .55f * alpha))
                g.restore()
            }
        }
    }

    /** The home screen's pond, with today at the front. Closed, it's a pad and one colour of bead, because an open lotus says a lot. */
    private fun water(g: Canvas, x: Float, y: Float, rx: Float, s: Sight) {
        val state = s.state; val flower = s.open && state != null
        // Seen from higher up when there's only a pad, so the number on it stays clear of the beads.
        val ry = rx * if (flower) .34f else .56f
        for (i in 1..2) { val a = rx * (1 + .12f * i); val b = ry * (1 + .18f * i); g.drawOval(RectF(x - a, y - b, x + a, y + b), line(RIPPLE, 1f, .30f / i)) }
        if (state == null) { pad(g, x, y, rx * .68f); return }
        val beads = max(state.expectedLength, state.day)
        fun put(front: Boolean) { for (d in 1..beads) {
            val a = (d - state.day) / beads.toFloat() * TURN; val c = cos(a); if (c >= 0 != front) continue
            val near = (c + 1) / 2; val now = d == state.day; val r = rx * (.017f + .023f * near + if (now) .032f else 0f); val color = if (s.open) CycleEngine.phaseOn(state, d).ink else quiet
            val px = x + rx * sin(a); val py = y + ry * c
            if (d > state.day) g.drawCircle(px, py, r, line(color, max(1f, rx * .014f), .4f + .6f * near)) else g.drawCircle(px, py, r, flat(color, .4f + .6f * near))
            if (now) g.drawCircle(px, py, r + rx * .034f, line(ink, max(1f, rx * .014f)))
        } }
        put(false)
        if (flower) {
            val open = CycleEngine.bloom(state, state.day.toFloat()); val tint = state.phase.ink; val touch = if (state.phase == Phase.Follicular) .12f else .30f
            g.save(); g.translate(x, y); g.save(); g.scale(1f, -.28f); flower(g, rx * .88f, open, tint, touch, .16f); g.restore(); flower(g, rx * .88f, open, tint, touch, 1f); g.restore()
        } else pad(g, x, y - rx * .02f, rx * .68f)
        put(true)
    }

    private fun pond(g: Canvas, w: Float, h: Float, s: Sight) {
        val wide = w > h * 1.35f; val state = s.state
        if (!wide) {
            val rx = min(w * .37f, h * .44f); val y = h * if (s.open && state != null) .68f else .5f
            water(g, w / 2, y, rx, s)
            if (!s.open && state != null) text(g, "${state.day}", w / 2, y + rx * .15f, rx * .5f, light, ink, w, Paint.Align.CENTER)
            return
        }
        val rx = min(w * .225f, h * .46f); val x = w - rx * 1.32f - 8
        water(g, x, h * if (s.open && state != null) .72f else .54f, rx, s)
        val room = x - rx * 1.05f - 20
        if (s.open && state != null) {
            val size = min(30f * grow, h * .22f)
            // The lotus is narrow at the top, so the first line may reach over the pond.
            text(g, s.title, 20f, 18 + size, size, light, ink, room + rx * .45f)
            lines(g, s.line, 20f, 18 + size + min(23f * grow, h * .16f), min(12.5f * grow, h * .1f), mist, room + rx * .12f)
        } else text(g, state?.day?.toString() ?: "Oryvi", 22f, h / 2 + min(h * .16f, 17f), min(h * .42f, if (state == null) 32f else 46f), light, ink, room)
    }

    private fun ring(g: Canvas, w: Float, h: Float, s: Sight) {
        val state = s.state; val side = min(w, h); val number = state?.day?.toString() ?: "Oryvi"
        val beads = state?.let { max(it.expectedLength, it.day) } ?: 28
        fun bead(d: Int, x: Float, y: Float, r: Float) {
            val day = state?.day ?: 0; val color = if (s.open && state != null) CycleEngine.phaseOn(state, d).ink else quiet
            if (d > day) g.drawCircle(x, y, r, line(color, max(1f, r * .42f))) else g.drawCircle(x, y, if (d == day) r * 1.75f else r, flat(color))
        }
        if (side < 92) { // One row high: the number over a string of days.
            val pitch = min((w - 36) / (beads - 1), 9f); val room = pitch > 3.4f
            text(g, number, w / 2, h * if (room) .56f else .64f, min(h * .46f, 34f), light, ink, w - 24, Paint.Align.CENTER)
            if (!room) return
            val x = w / 2 - pitch * (beads - 1) / 2
            for (d in 1..beads) bead(d, x + pitch * (d - 1), h * .78f, min(pitch * .32f, 2.6f)); return
        }
        val r = side * .37f
        for (d in 1..beads) { val a = (d - 1) / beads.toFloat() * TURN; bead(d, w / 2 + r * sin(a), h / 2 - r * cos(a), min(side * .023f, r * TURN / beads * .33f)) }
        val size = side * if (state == null) .15f else .25f
        text(g, number, w / 2, h / 2 + size * .36f, size, light, ink, r * 1.5f, Paint.Align.CENTER)
    }

    /** The days to come, one bead each. The bigger the bead, the likelier the day. */
    private fun ahead(g: Canvas, w: Float, h: Float, s: Sight) {
        val state = s.state; val odds = state?.odds.orEmpty(); val top = min(21f * grow, h * .24f); val y = h - max(22f, h * if (h >= 88) .36f else .30f)
        val range = state?.nextPeriodRange
        if (s.open && state != null && range != null && odds.isNotEmpty()) {
            text(g, s.title, 20f, min(16 + top, h * .42f), top, light, ink, w - 40)
            // The engine leaves out days that are next to impossible, so each day is looked up by its date.
            val chance = odds.associate { it.date to it.chance }; val today = state.cycleStart.plusDays(state.day - 1L)
            val n = max((ChronoUnit.DAYS.between(today, range.end) + 3).toInt(), 12); val pitch = (w - 48) / (n - 1)
            val best = odds.maxOf { it.chance }; val most = min(pitch * .47f, 10f); val least = min(pitch * .24f, 3.4f)
            for (i in 0 until n) {
                val x = 24 + i * pitch; val by = y + 2.5f * sin(i * .7f); val day = today.plusDays(i.toLong()); val likely = day in range
                g.drawCircle(x, by, if (likely) least + (most - least) * ((chance[day] ?: 0.0) / best).toFloat() else least, flat(if (likely) Phase.Menstrual.ink else quiet, if (likely) 1f else .75f))
                if (i == 0) g.drawCircle(x, by, max((if (likely) most else least) + 3f, 6.5f), line(ink, 1.3f))
            }
            if (h >= 88) text(g, s.today, 17f, y + 24, 10.5f * grow, regular, mist, w * .3f)
        } else {
            // No dates to give, or none that may be shown.
            text(g, if (s.open && state != null) s.title else state?.day?.toString() ?: "Oryvi", 20f, min(16 + top, h * .42f), top, light, ink, w - 40)
            val beads = state?.let { max(it.expectedLength, it.day) } ?: 28; val pitch = (w - 48) / (beads - 1); val r = min(pitch * .34f, 4f)
            for (d in 1..beads) { val x = 24 + pitch * (d - 1); val by = y + 2.5f * sin(d * .4f); if (d > (state?.day ?: 0)) g.drawCircle(x, by, r, line(quiet, max(1f, r * .4f))) else g.drawCircle(x, by, r, flat(quiet)) }
        }
    }

    /** Four faces and a plus, in five equal columns. The layout puts a button over each. */
    private fun mood(g: Canvas, w: Float, h: Float, s: Sight) {
        val titled = h >= 86; val column = (w - 2 * MOOD_EDGE) / 5; val r = min(column * .40f, if (titled) h * .235f else h * .34f); val y = if (titled) h - r - 14 else h / 2
        if (titled) text(g, s.question, 20f, min(29f, h - 2 * r - 21), min(15f * grow, h * .17f), medium, ink, w - 40)
        QUICK_MOODS.forEachIndexed { i, m ->
            val on = s.open && m == s.mood
            face(g, MOOD_EDGE + column * (i + .5f), y, if (on) r * 1.1f else r, FACES.getValue(m), if (on) petal else Color.WHITE, if (on) 1f else if (night) .13f else .62f, if (on) onPetal else ink)
        }
        val x = MOOD_EDGE + column * 4.5f; g.drawCircle(x, y, r * 1.06f, flat(petal)); plus(g, x, y, r * .32f, onPetal)
    }

    private fun face(g: Canvas, x: Float, y: Float, r: Float, f: Face, fill: Int, alpha: Float, ink: Int) {
        g.drawCircle(x, y, r, flat(fill, alpha)); val thick = r * .085f
        for (side in listOf(-1f, 1f)) {
            val ex = x + side * r * .33f; val ey = y - r * .14f
            when (f.eyes) {
                Eyes.Dot -> g.drawCircle(ex, ey, r * .085f, flat(ink)); Eyes.Wide -> g.drawCircle(ex, ey, r * .125f, flat(ink))
                Eyes.Shut -> g.drawArc(RectF(ex - r * .14f, ey - r * .19f, ex + r * .14f, ey + r * .09f), 20f, 140f, false, line(ink, thick))
                Eyes.Half -> { g.drawLine(ex - r * .16f, ey, ex + r * .16f, ey, line(ink, thick)); g.drawArc(RectF(ex - r * .09f, ey - r * .07f, ex + r * .09f, ey + r * .11f), 0f, 180f, true, flat(ink)) }
            }
            if (f.brows != 0f) g.drawLine(ex - side * r * .15f, ey - r * (.13f + .1f * f.brows), ex + side * r * .15f, ey - r * (.13f - .1f * f.brows), line(ink, thick))
        }
        val my = y + r * .34f; val wide = r * .34f
        g.drawPath(Path().apply { moveTo(x - wide, my - f.mouth * r * .1f); quadTo(x, my + f.mouth * r * .36f, x + wide, my - f.mouth * r * .1f) }, line(ink, thick))
    }

    companion object {
        /** Matches the padding of widget_taps in widget_picture.xml. */
        const val MOOD_EDGE = 12f
        private val RIPPLE = 0xFFA78BFA.toInt()
        private val DAWN = intArrayOf(0xFFFCE3D4.toInt(), 0xFFF3D3E4.toInt(), 0xFFE3D3F0.toInt())
        private val DAY = intArrayOf(0xFFF9EEF4.toInt(), 0xFFEDE1F5.toInt(), 0xFFDCCDEB.toInt())
        private val NIGHT = intArrayOf(0xFF3A2558.toInt(), 0xFF241640.toInt(), 0xFF170E2B.toInt())
        private fun faded(c: Int, alpha: Float) = (c and 0xFFFFFF) or ((255 * alpha.coerceIn(0f, 1f)).toInt() shl 24)
        private fun mix(a: Int, b: Int, t: Float): Int { var out = 0xFF shl 24; for (k in listOf(16, 8, 0)) { val x = a shr k and 255; val y = b shr k and 255; out = out or ((x + (y - x) * t).toInt() shl k) }; return out }
    }
}
