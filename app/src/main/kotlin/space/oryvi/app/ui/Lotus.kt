package space.oryvi.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import space.oryvi.core.CycleEngine
import space.oryvi.core.CycleState
import space.oryvi.core.Phase
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private class Layer(val count: Int, val length: Float, val spread: Float, val closed: Float, val tone: Float)

private val layers = listOf(Layer(7, 1f, 78f, 9f, 0f), Layer(6, .90f, 62f, 7f, .35f), Layer(5, .74f, 50f, 5f, .7f))
/** So the opening plays once per launch, not on every visit to the home screen. */
private var unfolded = false
private const val TURN = (2 * PI).toFloat()

/** A lotus on a pond. The ring holds one bead per day; dragging spins it so the chosen day comes to the front. */
@Composable
fun LotusPond(
    state: CycleState,
    position: Animatable<Float, AnimationVector1D>,
    reduceMotion: Boolean,
    showFlower: Boolean,
    ink: Color,
    description: String,
    modifier: Modifier = Modifier,
    /** Goes up by one each time something is logged, which sends a ripple across the pond. */
    logged: Int = 0,
    /** Nobody watches the pond while scrolling past it, so it rests and leaves the phone free for that. */
    resting: Boolean = false,
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val beads = max(state.expectedLength, state.day)
    val chosen by remember(position, beads) { derivedStateOf { position.value.roundToInt().coerceIn(1, beads) } }
    val phase = CycleEngine.phaseOn(state, chosen)
    val tint by animateColorAsState(phase.color, tween(if (reduceMotion) 0 else 500), label = "tint")

    LaunchedEffect(beads) {
        snapshotFlow { position.value.roundToInt() }.drop(1)
            .collect { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    }

    val clock = pondClock(reduceMotion, resting)
    // The lotus unfolds once, the first time it's seen after opening the app.
    val unfold = remember { Animatable(if (reduceMotion || unfolded) 1f else 0f) }
    LaunchedEffect(Unit) { unfolded = true; unfold.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
    val drop = remember { Animatable(1f) }
    LaunchedEffect(logged) { if (logged > 0 && !reduceMotion) { drop.snapTo(0f); drop.animateTo(1f, tween(1200, easing = LinearOutSlowInEasing)) } }
    val petals = remember { Petals() }

    Canvas(
        modifier
            .semantics {
                contentDescription = description
                progressBarRangeInfo = ProgressBarRangeInfo(chosen.toFloat(), 1f..max(2, beads).toFloat(), 0)
                setProgress { target -> scope.launch { position.snapTo(target.roundToInt().coerceIn(1, beads).toFloat()) }; true }
            }
            .pointerInput(beads) {
                val dayWidth = size.width * .40f * TURN / beads
                detectHorizontalDragGestures(
                    onDragEnd = { scope.launch { position.animateTo(position.value.roundToInt().toFloat(), spring(stiffness = Spring.StiffnessMediumLow)) } },
                    onDragCancel = { scope.launch { position.animateTo(position.value.roundToInt().toFloat()) } },
                ) { change, dx ->
                    change.consume()
                    scope.launch { position.snapTo((position.value - dx / dayWidth).coerceIn(1f, beads.toFloat())) }
                }
            },
    ) {
        val at = position.value
        val open = CycleEngine.bloom(state, at) * unfold.value
        val rx = min(size.width * .42f, size.height * if (showFlower) .64f else 1.1f)
        val c = Offset(size.width / 2, size.height * if (showFlower) .715f else .5f)
        val ry = rx * .34f
        val r = rx * .92f

        val light = if (showFlower) c.copy(y = c.y - r * .45f) else c
        drawCircle(
            Brush.radialGradient(listOf(tint.copy(alpha = .12f + .2f * open), tint.copy(alpha = 0f)), light, r * 1.22f), r * 1.22f, light,
        )
        ripples(c, rx, ry, tint, clock.value)
        if (drop.value < 1f) {
            val k = .2f + 1.25f * drop.value
            drawOval(tint.copy(alpha = .75f * (1 - drop.value)), Offset(c.x - rx * k, c.y - ry * k), Size(rx * k * 2, ry * k * 2), style = Stroke(rx * .022f))
        }

        fun bead(d: Int, angle: Float) {
            val near = (cos(angle) + 1) / 2
            val p = Offset(c.x + rx * sin(angle), c.y + ry * cos(angle))
            val focus = max(0f, 1 - abs(d - at))
            val radius = rx * (.015f + .021f * near + .03f * focus)
            val color = CycleEngine.phaseOn(state, d).color
            if (d > state.day) drawCircle(color.copy(alpha = .35f + .5f * near), radius, p, style = Stroke(rx * .01f))
            else drawCircle(color.copy(alpha = .4f + .6f * near), radius, p)
            if (d == state.day) drawCircle(ink.copy(alpha = .3f + .45f * near), radius + rx * .03f, p, style = Stroke(rx * .01f))
        }
        fun angle(d: Int) = (d - at) / beads * TURN

        for (d in 1..beads) if (cos(angle(d)) < 0) bead(d, angle(d))
        if (showFlower) {
            withTransform({ scale(1f, -.30f, c) }) { flower(petals, c, r, open, phase, tint, 0f, .16f) }
            flower(petals, c, r, open, phase, tint, sin(clock.value * TURN) * 1.1f, 1f)
        }
        for (d in 1..beads) if (cos(angle(d)) >= 0) bead(d, angle(d))
    }
}

/** The flower alone, for setup and the lock screen. */
@Composable
fun LotusMark(open: Float, reduceMotion: Boolean, modifier: Modifier = Modifier) {
    val clock = pondClock(reduceMotion)
    val petals = remember { Petals() }
    Canvas(modifier) {
        val r = min(size.width * .40f, size.height * .72f)
        val c = Offset(size.width / 2, size.height * .84f)
        ripples(c, r, r * .3f, Phase.EarlyLuteal.color, clock.value)
        flower(petals, c, r, open, Phase.Menstrual, Phase.Menstrual.color, sin(clock.value * TURN) * 1.1f, 1f)
    }
}

/** Runs from 0 to 1 every 14 seconds. While [paused] it holds still, and then carries on from the same place. */
@Composable
private fun pondClock(reduceMotion: Boolean, paused: Boolean = false): State<Float> {
    val shown = remember { mutableFloatStateOf(.25f) }
    LaunchedEffect(reduceMotion, paused) {
        if (reduceMotion || paused) return@LaunchedEffect
        var last = -1L; var at = shown.floatValue
        while (true) {
            withInfiniteAnimationFrameNanos { now -> if (last >= 0) at = (at + (now - last) / 14e9f) % 1f; last = now; shown.floatValue = at }
            // Movement this slow looks the same at 24 steps a second as at 60, and lets the phone rest in between.
            delay(20)
        }
    }
    return shown
}

private fun DrawScope.ripples(c: Offset, rx: Float, ry: Float, tint: Color, clock: Float) {
    for (i in 0..2) {
        val p = (clock * 2 + i / 3f) % 1f
        val k = .35f + .95f * p
        drawOval(
            tint.copy(alpha = .28f * (1 - p) * min(1f, p * 5)),
            Offset(c.x - rx * k, c.y - ry * k), Size(rx * k * 2, ry * k * 2), style = Stroke(rx * .01f),
        )
    }
}

/** Petal shapes and colours, rebuilt only when the flower itself changes. Swaying just turns them. */
private class Petals {
    class Shape(val path: Path, val fill: Brush, val edge: Color, val angle: Float, val lean: Float, val length: Float)
    private var key: List<Any> = emptyList()
    var shapes: List<Shape> = emptyList(); private set

    fun update(r: Float, open: Float, phase: Phase, tint: Color) {
        val now = listOf(r, (open * 400).roundToInt(), phase, tint)
        if (now == key) return
        key = now
        // Green muddies the petals, so it gets a lighter touch.
        val tintAmount = if (phase == Phase.Follicular) .12f else .30f
        shapes = layers.flatMap { layer ->
            val mid = (layer.count - 1) / 2f
            val spread = layer.closed + (layer.spread - layer.closed) * open
            val base = lerp(Color(0xFF6B3FA0), Color(0xFFB05AA8), layer.tone)
            val tip = lerp(lerp(Color(0xFFD878A8), Color(0xFFF9BCC9), layer.tone), tint, tintAmount)
            val edge = lerp(Color(0xFF4A2078), tip, .45f).copy(alpha = .55f)
            // Outer petals first, so the middle one sits in front.
            (0 until layer.count).sortedByDescending { abs(it - mid) }.map { i ->
                val t = (i - mid) / mid
                val length = r * layer.length * (1 - .16f * abs(t) * open) * (.86f + .14f * open)
                val width = r * .40f * (.62f + .38f * open)
                val path = Path().apply {
                    moveTo(0f, 0f)
                    cubicTo(width * .75f, -length * .18f, width * .95f, -length * .62f, 0f, -length)
                    cubicTo(-width * .95f, -length * .62f, -width * .75f, -length * .18f, 0f, 0f)
                    close()
                }
                Shape(path, Brush.linearGradient(listOf(base, tip), Offset.Zero, Offset(0f, -length)), edge, t * spread, 1 + abs(t), length)
            }
        }
    }
}

private fun DrawScope.flower(petals: Petals, c: Offset, r: Float, open: Float, phase: Phase, tint: Color, sway: Float, alpha: Float) {
    petals.update(r, open, phase, tint)
    for (p in petals.shapes) withTransform({
        translate(c.x, c.y)
        rotate(p.angle + sway * p.lean, Offset.Zero)
    }) {
        drawPath(p.path, p.fill, alpha)
        drawPath(p.path, p.edge, alpha, Stroke(p.length * .006f))
        drawLine(Color.White.copy(alpha = .13f), Offset(0f, -p.length * .12f), Offset(0f, -p.length * .82f), p.length * .005f, alpha = alpha)
    }
}
