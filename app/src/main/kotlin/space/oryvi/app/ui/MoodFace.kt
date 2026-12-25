package space.oryvi.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import space.oryvi.app.Eyes
import space.oryvi.app.FACES
import space.oryvi.app.Face
import space.oryvi.app.tr

/** Faces side by side, four to a row. Tapping the chosen one again clears it. */
@Composable
fun MoodRow(moods: List<String>, chosen: String?, pick: (String?) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    // Two to a row when text is very large, so no name is cut off.
    val wide = if (bigText()) 2 else 4
    moods.chunked(wide).forEach { row ->
        Row(Modifier.fillMaxWidth()) {
            row.forEach { m -> MoodFace(m, m == chosen, Modifier.weight(1f)) { pick(if (m == chosen) null else m) } }
            repeat(wide - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun MoodFace(mood: String, on: Boolean, modifier: Modifier, tap: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val c = MaterialTheme.colorScheme
    // The chosen face leans in a little and its expression grows, like someone nodding back.
    val lift by animateFloatAsState(if (on) 1f else 0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow), label = "lift")
    val fill by animateColorAsState(if (on) c.primary else c.surfaceVariant, label = "fill")
    val ink by animateColorAsState(if (on) c.onPrimary else c.onSurface, label = "ink")
    Column(
        modifier.clip(RoundedCornerShape(22.dp)).toggleable(on, role = Role.Checkbox) { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); tap() }.padding(vertical = 6.dp),
        Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.size(54.dp)) { face(FACES[mood] ?: Face(0f), fill, ink, lift) }
        Text(tr(mood), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, color = if (on) c.primary else c.onSurface)
    }
}

private fun DrawScope.face(f: Face, fill: Color, ink: Color, lift: Float) {
    val r = size.minDimension / 2 * (.9f + .1f * lift)
    val line = Stroke(r * .085f, cap = StrokeCap.Round)
    drawCircle(fill, r)
    for (side in listOf(-1f, 1f)) {
        val x = center.x + side * r * .33f; val y = center.y - r * .14f
        when (f.eyes) {
            Eyes.Dot -> drawCircle(ink, r * .085f, Offset(x, y))
            Eyes.Wide -> drawCircle(ink, r * .125f, Offset(x, y))
            Eyes.Shut -> drawArc(ink, 20f, 140f, false, Offset(x - r * .14f, y - r * .19f), Size(r * .28f, r * .28f), style = line)
            Eyes.Half -> {
                drawLine(ink, Offset(x - r * .16f, y), Offset(x + r * .16f, y), line.width, StrokeCap.Round)
                drawArc(ink, 0f, 180f, true, Offset(x - r * .09f, y - r * .07f), Size(r * .18f, r * .18f))
            }
        }
        if (f.brows != 0f) drawLine(ink, Offset(x - side * r * .15f, y - r * (.27f + .1f * f.brows)), Offset(x + side * r * .15f, y - r * (.27f - .1f * f.brows)), line.width, StrokeCap.Round)
    }
    val smile = f.mouth * (.85f + .3f * lift); val middle = center.y + r * .34f; val wide = r * .34f
    val mouth = Path().apply {
        moveTo(center.x - wide, middle - smile * r * .1f); quadraticTo(center.x, middle + smile * r * .36f, center.x + wide, middle - smile * r * .1f)
        if (f.open) close()
    }
    if (f.open) drawPath(mouth, ink)
    drawPath(mouth, ink, style = line)
}

/** A mood without a button: the one that came up most, large, with the next one beside it. */
@Composable
fun MoodPair(first: String, second: String?, tint: Color, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme; val dark = isSystemInDarkTheme()
    Canvas(modifier.size(84.dp, 66.dp)) {
        val big = 28.dp.toPx(); val small = 15.dp.toPx(); val left = if (second == null) center.x else center.x - 5.dp.toPx()
        fun put(mood: String, x: Float, y: Float, r: Float, fill: Color, ink: Color) = inset(x - r, y - r, size.width - x - r, size.height - y - r) { face(FACES[mood] ?: Face(0f), fill, ink, 1f) }
        put(first, left, big + 2.dp.toPx(), big, lerp(tint, if (dark) Color(0xFF241A3C) else Color.White, if (dark) .35f else .5f), if (dark) Color.White else Color(0xFF2A1636))
        if (second != null) put(second, left + big + 4.dp.toPx(), size.height - small, small, c.surfaceVariant, c.onSurface)
    }
}
