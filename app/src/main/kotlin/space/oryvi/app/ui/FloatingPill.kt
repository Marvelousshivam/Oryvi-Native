package space.oryvi.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.oryvi.app.R
import space.oryvi.app.tr

class Tab(val label: String, val icon: Int)

val tabs = listOf(
    Tab("Today", R.drawable.ic_today), Tab("Calendar", R.drawable.ic_calendar),
    Tab("Patterns", R.drawable.ic_patterns), Tab("Settings", R.drawable.ic_settings),
)

/** Room each screen leaves at its end so nothing hides behind the pill. */
val PillSpace = 104.dp

/** Floating navigation, with logging one tap away from everywhere. The current tab opens up to show its name. */
@Composable
fun FloatingPill(selected: Int, onSelect: (Int) -> Unit, onLog: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    // At very large text sizes a name would push the pill off the screen, so only icons remain.
    val names = !bigText()
    Row(modifier.padding(horizontal = 8.dp, vertical = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        // The plus always keeps its size. A long name, like German "Einstellungen", gives way instead.
        Surface(Modifier.weight(1f, fill = false), shape = CircleShape, color = c.surfaceContainerHigh, contentColor = c.onSurfaceVariant, shadowElevation = 10.dp, border = BorderStroke(1.dp, c.outlineVariant)) {
            Row(Modifier.padding(5.dp).selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                tabs.forEachIndexed { i, t ->
                    val on = i == selected
                    val fill by animateColorAsState(if (on) c.secondaryContainer else Color.Transparent, label = "tab")
                    Row(
                        Modifier.height(48.dp).widthIn(min = 48.dp).clip(CircleShape).background(fill)
                            .selectable(on, role = Role.Tab) { if (!on) { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); onSelect(i) } }
                            .padding(horizontal = 12.dp),
                        Arrangement.Center, Alignment.CenterVertically,
                    ) {
                        val label = on && names
                        Icon(painterResource(t.icon), if (label) null else tr(t.label), tint = if (on) c.onSecondaryContainer else LocalContentColor.current)
                        AnimatedVisibility(label, enter = expandHorizontally(spring(.7f, Spring.StiffnessMediumLow)) + fadeIn(), exit = shrinkHorizontally() + fadeOut()) {
                            val name = tr(t.label)
                            Text(
                                name, Modifier.padding(start = 8.dp, end = 4.dp), color = c.onSecondaryContainer, maxLines = 1, softWrap = false,
                                style = MaterialTheme.typography.labelLarge.let { if (name.length > 11) it.copy(fontSize = 13.sp) else it },
                            )
                        }
                    }
                }
            }
        }
        val touch = remember { MutableInteractionSource() }
        val pressed by touch.collectIsPressedAsState()
        val scale by animateFloatAsState(if (pressed) .9f else 1f, spring(.5f, Spring.StiffnessMedium), label = "press")
        Surface(Modifier.scale(scale), CircleShape, c.primary, c.onPrimary, shadowElevation = 10.dp) {
            Box(Modifier.size(58.dp).clickable(touch, null, role = Role.Button, onClick = onLog), Alignment.Center) {
                Icon(painterResource(R.drawable.ic_plus), tr("Log a day"))
            }
        }
    }
}
