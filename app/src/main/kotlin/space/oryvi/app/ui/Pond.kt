package space.oryvi.app.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.oryvi.app.R
import space.oryvi.app.TILT
import space.oryvi.app.TURN
import space.oryvi.app.leafEdge
import space.oryvi.app.tr
import space.oryvi.core.Phase
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** The rest of the home screen's pond, for every other screen: lily pads, beads and the wave. No flowers, because the lotus is a reading. */

/** What fills the flow vessel, and every switch that's on. */
private val Wine = listOf(Color(0xFF8E2F62), Color(0xFFC04A7C))

/** The topics in Settings, one lily pad each. [turn] is which way its notch points. */
enum class Pad(val icon: Int, val turn: Float) {
    Cycle(R.drawable.ic_set_cycle, -.55f), Reminders(R.drawable.ic_set_bell, 2.5f), Care(R.drawable.ic_set_pill, -2.2f),
    Signs(R.drawable.ic_set_signs, .75f), Safe(R.drawable.ic_set_lock, 2.1f), Look(R.drawable.ic_set_look, -.9f);

    val title: String get() = when (this) {
        Cycle -> tr("Your cycle"); Reminders -> tr("Reminders"); Care -> tr("Medicine and kit")
        Signs -> tr("Body signs"); Safe -> tr("Privacy and backup"); Look -> tr("Look and language")
    }
}

private class PadInk(val light: Color, val deep: Color, val rim: Color, val vein: Color)
@Composable
private fun padInk() = if (isSystemInDarkTheme()) PadInk(Color(0xFF4B3870), Color(0xFF33254F), Color(0xFF110A20), Color.White.copy(alpha = .13f))
    else PadInk(Color(0xFFE2D3EE), Color(0xFFC6AFDC), Color(0xFFA98CC6), Color.White.copy(alpha = .55f))

/** One pad's outline and veins, rebuilt only when its size changes. [turn] is which way its notch points, and [n] keeps neighbours from looking or moving alike. */
internal class Leaf(val turn: Float, val n: Int) {
    private var size = 0f
    var edge = Path(); private set
    var veins = Path(); private set

    fun update(r: Float) {
        if (r == size) return
        size = r
        edge = Path().apply { leafEdge(turn, n * 1.7f, r) { first, x, y -> if (first) moveTo(x, y) else lineTo(x, y) }; close() }
        veins = Path().apply {
            for (i in 1..8) {
                val at = turn + TURN * i / 9; val end = at + if (i < 5) .10f else -.10f
                moveTo(cos(at) * r * .12f, sin(at) * r * .12f)
                quadraticTo(cos(at) * r * .5f, sin(at) * r * .5f, cos(end) * r * .9f, sin(end) * r * .9f)
            }
        }
    }
}

/** Up and down on the water, as a share of the pad's radius. */
private fun bob(leaf: Leaf, clock: Float) = sin(TURN * clock + leaf.n * 1.1f) * .03f

/** [press] is 0 at rest and 1 with a finger on it, which pushes the pad down and sends a ripple out. */
private fun DrawScope.lilyPad(leaf: Leaf, ink: PadInk, c: Offset, r: Float, clock: Float, press: Float = 0f) {
    leaf.update(r)
    val water = Phase.EarlyLuteal.color
    for (i in 0..1) {
        val k = r * (1.15f + .17f * i + .03f * sin(TURN * clock + leaf.n + i) + .12f * press)
        drawOval(water.copy(alpha = (.28f - .12f * i) * (1 + press)), Offset(c.x - k, c.y + r * .06f - k * TILT), Size(2 * k, 2 * k * TILT), style = Stroke(1.dp.toPx()))
    }
    val y = c.y + r * (bob(leaf, clock) + .05f * press)
    val sway = sin(TURN * clock + leaf.n * 2f) * 1.6f
    fun DrawScope.lying(down: Float, draw: DrawScope.() -> Unit) = withTransform({
        translate(c.x, y + down); scale(1f, TILT, Offset.Zero); rotate(sway, Offset.Zero)
    }) { draw() }
    lying(r * .07f * (1 - .6f * press)) { drawPath(leaf.edge, ink.rim) }
    lying(0f) {
        drawPath(leaf.edge, Brush.radialGradient(listOf(ink.light, ink.deep), Offset(-r * .25f, -r * .35f), r * 1.25f))
        drawPath(leaf.veins, ink.vein, style = Stroke(1.dp.toPx()))
    }
}

/** A pad to tap, its topic, and how things stand: a filled bead when it's set up, an open one when it isn't. */
@Composable
fun PadTile(pad: Pad, state: String, set: Boolean, clock: State<Float>, modifier: Modifier = Modifier, open: () -> Unit) {
    val touch = remember { MutableInteractionSource() }
    val pressed by touch.collectIsPressedAsState()
    val press = animateFloatAsState(if (pressed) 1f else 0f, spring(.5f, Spring.StiffnessMediumLow), label = "pad")
    val haptics = LocalHapticFeedback.current
    val ink = padInk(); val leaf = remember(pad) { Leaf(pad.turn, pad.ordinal) }
    val type = MaterialTheme.typography
    val leafy = @Composable { m: Modifier ->
        Box(m, Alignment.Center) {
            Canvas(Modifier.matchParentSize()) { lilyPad(leaf, ink, center, min(size.width * .41f, 64.dp.toPx()), clock.value, press.value) }
            Icon(
                painterResource(pad.icon), null, Modifier.size(32.dp).graphicsLayer { translationY = (bob(leaf, clock.value) + .05f * press.value) * 64.dp.toPx() },
                MaterialTheme.colorScheme.primary,
            )
        }
    }
    val tap = modifier.clickable(touch, null, role = Role.Button) { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); open() }
    val told = @Composable { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Bead(set); Text(state, Modifier.weight(1f, fill = false), style = type.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } }
    // Large text needs the whole width, so the words move beside the pad.
    if (bigText()) Row(tap.fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        leafy(Modifier.width(120.dp).height(104.dp)); Column(Modifier.weight(1f)) { Text(pad.title, style = type.titleMedium); told() }
    } else Column(tap.padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        leafy(Modifier.fillMaxWidth().height(116.dp)); Text(pad.title, style = type.titleMedium, textAlign = TextAlign.Center); told()
    }
}

/** The same pad, larger, at the top of its own page. */
@Composable
fun PadHeader(pad: Pad, clock: State<Float>, modifier: Modifier = Modifier) { PadHeader(pad.icon, pad.turn, pad.ordinal, clock, modifier) }

@Composable
fun PadHeader(icon: Int, turn: Float, n: Int, clock: State<Float>, modifier: Modifier = Modifier) {
    val ink = padInk(); val leaf = remember(turn, n) { Leaf(turn, n) }
    Box(modifier) {
        Canvas(Modifier.matchParentSize()) { lilyPad(leaf, ink, Offset(size.width - 56.dp.toPx(), 74.dp.toPx()), 88.dp.toPx(), clock.value) }
        Icon(
            painterResource(icon), null,
            Modifier.align(Alignment.TopEnd).padding(top = 52.dp, end = 38.dp).size(38.dp).graphicsLayer { translationY = bob(leaf, clock.value) * 88.dp.toPx() }, MaterialTheme.colorScheme.primary,
        )
    }
}

/** A pad on its own with something lying on it: an icon, or a number. */
@Composable
fun PadSpot(turn: Float, n: Int, radius: Dp, clock: State<Float>, modifier: Modifier = Modifier, press: () -> Float = { 0f }, on: @Composable () -> Unit) {
    val ink = padInk(); val leaf = remember(turn, n) { Leaf(turn, n) }
    Box(modifier, Alignment.Center) {
        Canvas(Modifier.matchParentSize()) { lilyPad(leaf, ink, center, radius.toPx(), clock.value, press()) }
        Box(Modifier.graphicsLayer { translationY = (bob(leaf, clock.value) + .05f * press()) * radius.toPx() }) { on() }
    }
}

/**
 * Days on a string, bleeding first and in pink. The string sags a little, like something floating.
 * With [today], the last bead is today. Beads are open when the cycle isn't counted.
 * A string longer than [longest] fades out at the edge, so one forgotten period can't squash the others.
 */
@Composable
fun BeadString(days: Int, bleeding: Int, longest: Int, grow: () -> Float, modifier: Modifier = Modifier, counted: Boolean = true, today: Boolean = false) {
    val c = MaterialTheme.colorScheme; val quiet = if (isSystemInDarkTheme()) Color(0xFF8571AE) else Color(0xFFB39AD0)
    Canvas(modifier) {
        val edge = 7.dp.toPx(); val pitch = min((size.width - 2 * edge) / (longest - 1).coerceAtLeast(1), 9.dp.toPx()); val small = min(pitch * .36f, 2.4.dp.toPx())
        val room = days.coerceAtMost(longest); val over = days > longest && !today
        val shown = ceil(room * grow()).toInt().coerceAtMost(room)
        for (d in 0 until shown) {
            val at = Offset(edge + d * pitch, center.y + size.height * .20f * sin(d / 27f * TURN * 1.05f + days))
            val seen = if (over) ((room - d) / 9f).coerceAtMost(1f) else 1f
            val pink = d < bleeding; val color = if (pink) Phase.Menstrual.color else quiet; val r = if (pink) min(pitch * .52f, 3.4.dp.toPx()) else small
            if (counted) drawCircle(color.copy(alpha = seen), r, at)
            // Short of room, open beads would only blur.
            else if (small > 1.4.dp.toPx()) drawCircle(color.copy(alpha = seen), r, at, style = Stroke(1.dp.toPx())) else drawCircle(color.copy(alpha = .45f * seen), r, at)
            if (today && d == room - 1) drawCircle(c.onSurface, 5.5.dp.toPx(), at, style = Stroke(1.3.dp.toPx()))
        }
    }
}

/** Where in the cycle something falls: a small ring with those days lit. */
@Composable
fun MomentRing(first: Int, count: Int, color: Color, modifier: Modifier = Modifier) {
    val rest = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier.size(66.dp, 48.dp)) {
        val rx = size.width / 2 - 5.dp.toPx(); val ry = size.height / 2 - 5.dp.toPx()
        for (d in 0 until 28) {
            val a = d / 28f * TURN; val lit = d in first until first + count
            drawCircle(if (lit) color else rest, (if (lit) 3.6f else 1.7f).dp.toPx(), Offset(center.x + rx * sin(a), center.y - ry * cos(a)))
        }
    }
}

/** Filled for done, open for still to come, like the days on the home screen. */
@Composable
fun Bead(on: Boolean, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Canvas(modifier.size(10.dp)) { if (on) drawCircle(c.primary) else drawCircle(c.outline, size.minDimension / 2 - .8.dp.toPx(), style = Stroke(1.6.dp.toPx())) }
}

/** A switch made of the flow vessel and one bead. The row around it is what gets tapped and read aloud. */
@Composable
fun BeadSwitch(on: Boolean) {
    val c = MaterialTheme.colorScheme
    val at = animateFloatAsState(if (on) 1f else 0f, spring(.62f, Spring.StiffnessMediumLow), label = "switch")
    Canvas(Modifier.size(54.dp, 30.dp)) {
        val k = at.value; val full = k.coerceIn(0f, 1f); val round = size.height / 2
        val shape = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(round))) }
        drawPath(shape, c.surfaceVariant)
        if (full < 1f) drawRoundRect(c.outline.copy(alpha = 1 - full), Offset(.7.dp.toPx(), .7.dp.toPx()), Size(size.width - 1.4.dp.toPx(), size.height - 1.4.dp.toPx()), CornerRadius(round), Stroke(1.4.dp.toPx()))
        val x = round + (size.width - 2 * round) * k
        clipPath(shape) {
            if (full > .01f) {
                val edge = (x + round) * full; val swell = 3.dp.toPx() * sin(full * PI.toFloat())
                drawPath(Path().apply {
                    moveTo(0f, 0f)
                    for (i in 0..12) lineTo(edge + swell * sin(i / 12f * TURN + full * 6), size.height * i / 12)
                    lineTo(0f, size.height); close()
                }, Brush.horizontalGradient(Wine))
                for (i in 1..2) drawCircle(Color.White.copy(alpha = .34f * full / i), round * (.62f + .30f * i * full), Offset(x, round), style = Stroke(1.dp.toPx()))
            }
        }
        if (full < 1f) drawCircle(c.outline.copy(alpha = 1 - full), 7.dp.toPx(), Offset(x, round), style = Stroke(2.dp.toPx()))
        if (full > 0f) drawCircle(Color.White.copy(alpha = full), (7 + 2 * full).dp.toPx(), Offset(x, round))
    }
}

/** A small number of days, chosen by tapping a bead. */
@Composable
fun DayBeads(value: Int, range: IntRange, change: (Int) -> Unit) {
    val c = MaterialTheme.colorScheme; val haptics = LocalHapticFeedback.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp).selectableGroup()) {
        for (n in range) {
            val here = n == value
            val grow = animateFloatAsState(if (here) 1f else 0f, spring(.55f, Spring.StiffnessMedium), label = "bead")
            Box(
                Modifier.weight(1f).height(48.dp).selectable(here, role = Role.RadioButton) { if (!here) { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); change(n) } }
                    .semantics { contentDescription = days(n) },
                Alignment.Center,
            ) {
                Canvas(Modifier.matchParentSize()) {
                    val r = (8 + 9 * grow.value).dp.toPx()
                    if (n > value) drawCircle(c.outline, r, style = Stroke(1.5.dp.toPx())) else drawCircle(if (here) c.primary else c.secondaryContainer, r)
                }
                Text("$n", Modifier.clearAndSetSemantics { }, style = MaterialTheme.typography.labelLarge, color = if (here) c.onPrimary else Color.Transparent)
            }
        }
    }
}

/** The home screen's ring for a cycle that's only described: one bead a day, bleeding in pink. Open beads mean nobody has said yet. */
@Composable
fun MonthRing(cycle: Int?, period: Int?, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val length = animateFloatAsState((cycle ?: 28).toFloat(), spring(1f, Spring.StiffnessMediumLow), label = "length")
    val quiet = if (isSystemInDarkTheme()) Phase.EarlyLuteal.color else Color(0xFFB39AD0)
    // The rows under it say the same in words, so screen readers skip this.
    Box(modifier.fillMaxWidth().height(168.dp).clearAndSetSemantics { }, Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val rx = min(size.width * .42f, 170.dp.toPx()); val ry = rx * .36f; val bleeding = period ?: 5; val n = length.value
            for (i in 1..2) drawOval(Phase.EarlyLuteal.color.copy(alpha = .20f / i), Offset(center.x - rx * (1 + .10f * i), center.y - ry * (1 + .16f * i)), Size(rx * 2 * (1 + .10f * i), ry * 2 * (1 + .16f * i)), style = Stroke(1.dp.toPx()))
            for (d in 1..ceil(n).toInt()) {
                val angle = (d - 1 - (bleeding - 1) / 2f) / n * TURN; val near = (cos(angle) + 1) / 2
                val p = Offset(center.x + rx * sin(angle), center.y + ry * cos(angle)); val r = rx * (.018f + .024f * near) * min(1f, 34f / n + .2f)
                val color = (if (d <= bleeding) Phase.Menstrual.color else quiet).copy(alpha = .45f + .55f * near)
                if (cycle == null || d <= bleeding && period == null) drawCircle(color, r, p, style = Stroke(1.4.dp.toPx())) else drawCircle(color, r, p)
            }
        }
        Text(if (cycle == null) tr("Not sure") else days(cycle), style = MaterialTheme.typography.headlineMedium.copy(fontSize = if (cycle == null) 20.sp else 28.sp, fontWeight = FontWeight.Light))
    }
}
