package space.oryvi.app.ui

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.State
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import space.oryvi.app.Words
import space.oryvi.app.tr
import space.oryvi.core.CycleSettings
import space.oryvi.core.CycleState
import space.oryvi.core.DayOdds
import space.oryvi.core.Phase
import space.oryvi.core.Timing
import space.oryvi.core.TrackRecord
import space.oryvi.core.Usual
import java.time.LocalDate
import java.time.temporal.ChronoUnit.DAYS
import kotlin.math.roundToInt

/** The answer most people open the app for: how many days, which dates, and how likely each one is. */
@Composable
fun NextPeriodCard(s: CycleState, settings: CycleSettings, record: TrackRecord?, today: LocalDate, still: Boolean, open: Boolean, toggle: () -> Unit) = Panel {
    val type = MaterialTheme.typography
    Column(Modifier.padding(18.dp), Arrangement.spacedBy(6.dp)) {
        countdown(s, today)?.let { Text(it, style = type.headlineMedium) }
        Text(nextLine(s, settings), style = type.titleMedium)
        Text(whyLine(s, record, settings.varies), style = type.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        // The answer first. The day-by-day chances wait behind one tap, and stay open for anyone who likes them.
        if (s.odds.size > 1) {
            TextButton(toggle, contentPadding = PaddingValues(0.dp)) { Text(if (open) tr("Hide the chance for each day") else tr("See the chance for each day")) }
            AnimatedVisibility(open, enter = if (still) EnterTransition.None else expandVertically() + fadeIn(), exit = if (still) ExitTransition.None else shrinkVertically() + fadeOut()) { Odds(s, still) }
        }
    }
}

/** "In 12 to 16 days". Always a range, like the dates. */
private fun countdown(s: CycleState, today: LocalDate): String? {
    if (s.timing !is Timing.Expected) return null
    val from = DAYS.between(today, s.nextPeriodRange.start); val to = DAYS.between(today, s.nextPeriodRange.end)
    return if (from <= 0) tr("Within {0}", days(to.toInt())) else if (from == to) tr("In {0}", days(from.toInt())) else tr("In {0} to {1} days", from, to)
}

/** One bar a day, as tall as its chance. Tap or slide to read any of them. */
@Composable
private fun Odds(s: CycleState, still: Boolean) {
    val odds = s.odds; val best = odds.maxBy { it.chance }
    var picked by remember(odds) { mutableStateOf(best) }
    val grow = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
    val haptics = LocalHapticFeedback.current; val c = MaterialTheme.colorScheme; val type = MaterialTheme.typography; val pink = Phase.Menstrual.color
    val choose by rememberUpdatedState { x: Float, w: Int -> val d = odds[(x / w * odds.size).toInt().coerceIn(0, odds.lastIndex)]; if (d != picked) { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); picked = d } }
    val words = tr("{0}: a {1} in 100 chance", picked.date.title(), chance(picked))
    Column(Modifier.padding(top = 8.dp, bottom = 4.dp), Arrangement.spacedBy(6.dp)) {
        Text(words, style = type.bodyMedium)
        Canvas(
            Modifier.fillMaxWidth().height(64.dp).semantics { contentDescription = tr("Chance for each day. Most likely {0}.", best.date.long()) }
                .pointerInput(odds) { detectTapGestures { choose(it.x, size.width) } }
                .pointerInput(odds) { detectHorizontalDragGestures { p, _ -> p.consume(); choose(p.position.x, size.width) } },
        ) {
            val step = size.width / odds.size; val gap = (step * .22f).coerceAtMost(4.dp.toPx()); val w = (step - gap).coerceAtMost(26.dp.toPx())
            odds.forEachIndexed { i, d ->
                val h = maxOf(3.dp.toPx(), size.height * (d.chance / best.chance).toFloat() * grow.value)
                drawRoundRect(
                    if (d == picked) c.primary else if (d.date in s.nextPeriodRange) pink.copy(alpha = .62f) else pink.copy(alpha = .22f),
                    Offset(step * i + (step - w) / 2, size.height - h), Size(w, h), CornerRadius(minOf(w / 2, 5.dp.toPx())),
                )
            }
        }
        Row { Text(odds.first().date.short(), Modifier.weight(1f), style = type.labelMedium, color = c.onSurfaceVariant); Text(odds.last().date.short(), style = type.labelMedium, color = c.onSurfaceVariant) }
    }
}
private fun chance(d: DayOdds) = (d.chance * 100).roundToInt().let { if (it < 1) tr("less than 1") else it.toString() }

/** What this person's own past cycles say about today and the next few days. */
@Composable
fun UsualCard(o: Usual.Companion.Outlook) = Panel {
    val type = MaterialTheme.typography
    Column(Modifier.padding(18.dp), Arrangement.spacedBy(12.dp)) {
        if (o.now.isNotEmpty()) { Text(tr("Around now, for you"), style = type.titleMedium); o.now.forEach { UsualRow(it) } }
        if (o.soon.isNotEmpty()) { Text(tr("In about 3 days"), style = type.titleMedium); o.soon.forEach { UsualRow(it) } }
        Text(tr("From your own past cycles, where you logged something at this time."), style = type.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun UsualRow(u: Usual) = Row(
    Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = tr("{0}, in {1} of {2} cycles", tr(u.name), u.cycles, u.outOf) }, Arrangement.spacedBy(5.dp), Alignment.CenterVertically,
) {
    Text(tr(u.name), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
    repeat(u.outOf) { i -> Surface(Modifier.size(9.dp), CircleShape, if (i < u.cycles) Phase.Menstrual.color else MaterialTheme.colorScheme.surfaceVariant) {} }
    Text(tr("{0} of {1}", u.cycles, u.outOf), Modifier.padding(start = 6.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Past predictions with the day the period really came. Shown even when they were wrong. */
@Composable
fun GuessPanel(r: TrackRecord, word: String, still: Boolean) = Panel {
    val type = MaterialTheme.typography; val c = MaterialTheme.colorScheme; val big = bigText()
    val grow = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
    val reach = r.guesses.maxOf { g -> maxOf(-DAYS.between(g.middle, g.from), DAYS.between(g.middle, g.to), kotlin.math.abs(g.off).toLong()) } + 1f
    Column(Modifier.padding(18.dp), Arrangement.spacedBy(10.dp)) {
        Text(tr("How Oryvi has done"), style = type.titleLarge)
        Text(tr("{0} of your last {1} {2}s came inside the range. The middle of the range was off by {3} days on average.", r.insideRange, r.predictions, word, Words.decimal(r.averageMiss, 1)), style = type.bodyMedium)
        r.guesses.reversed().forEach { g ->
            val off = when { g.off == 0 -> tr("spot on"); g.off > 0 -> tr("{0} later", days(g.off)); else -> tr("{0} earlier", days(-g.off)) }
            if (big) Text("${g.actual.short()}, $off", style = type.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!big) Text(g.actual.short(), Modifier.weight(.21f), style = type.bodyMedium)
                Canvas(Modifier.weight(.39f).height(18.dp)) {
                    fun x(d: LocalDate) = size.width * (.5f + DAYS.between(g.middle, d) / reach / 2)
                    val half = size.width / reach / 4; val days = DAYS.between(g.from, g.to).toInt()
// One bead for each day it could have been. A very wide range has no room for beads and becomes a band.
                    if (half * 2 > 2.4.dp.toPx()) for (d in 0..days) drawCircle(c.secondaryContainer, minOf(half * .8f, 4.5.dp.toPx()), Offset(x(g.from.plusDays(d.toLong())), size.height / 2))
                    else drawRoundRect(c.secondaryContainer, Offset(x(g.from) - half, 4.dp.toPx()), Size(x(g.to) - x(g.from) + 2 * half, size.height - 8.dp.toPx()), CornerRadius(5.dp.toPx()))
                    val at = Offset(size.width / 2 + (x(g.actual) - size.width / 2) * grow.value, size.height / 2)
                    drawCircle(Phase.Menstrual.color, 6.dp.toPx(), at)
                    // An open dot fell outside the range, so a miss is easy to spot.
                    if (!g.inside) drawCircle(c.surfaceContainerLow, 3.2.dp.toPx(), at)
                }
                if (!big) Text(off, Modifier.weight(.40f), style = type.bodyMedium, color = c.onSurfaceVariant)
            }
        }
        Text(tr("The small beads are the days Oryvi said. The pink one is when it came, and it's open if that was outside the range."), style = type.bodyMedium, color = c.onSurfaceVariant)
    }
}

/** Three numbers worth knowing by heart, each on its own pad. */
@Composable
fun NumbersPond(cycle: Int, shortest: Int, longest: Int, bleed: Int, clock: State<Float>) {
    val pads = listOfNotNull(cycle.toString() to tr("days in a usual cycle"), (if (shortest == longest) null else "$shortest–$longest")?.let { it to tr("shortest and longest") }, bleed.toString() to tr("days of bleeding"))
    val spot = @Composable { i: Int, m: Modifier -> PadSpot(listOf(-.6f, 2.2f, .9f)[i], i * 2, listOf(47.dp, 52.dp, 44.dp)[i], clock, m) {
        val n = pads[i].first
        // The pad doesn't grow with the text, so the number stops growing where it would run off the leaf.
        val size = with(LocalDensity.current) { ((if (n.length > 3) 20 else 26) * minOf(fontScale, 1.25f)).dp.toSp() }
        Text(n, style = MaterialTheme.typography.headlineMedium.copy(fontSize = size), maxLines = 1, softWrap = false)
    } }
    // Large text needs the whole width, so the words move beside the pads.
    if (bigText()) Column { pads.forEachIndexed { i, (_, t) -> Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        spot(i, Modifier.size(128.dp, 92.dp)); Text(t, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
    } } }
    else Row(Modifier.fillMaxWidth()) { pads.forEachIndexed { i, (_, t) ->
        // The middle one lies a little lower, the way pads do.
        Column(Modifier.weight(1f).padding(top = if (i == 1) 10.dp else 0.dp).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
            spot(i, Modifier.fillMaxWidth().height(92.dp))
            Text(t, Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    } }
}
