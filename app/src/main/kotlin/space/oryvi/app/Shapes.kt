package space.oryvi.app

import space.oryvi.core.Phase
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Shapes and colours that the app and its widgets share. Widgets can't use Compose, so nothing here does. */

internal const val TURN = (2 * PI).toFloat()
/** How flat a pad lies on the water. */
internal const val TILT = .60f

/** One ring of petals: how many, how long, how far they spread when open and closed, and how light they are. */
internal class PetalRing(val count: Int, val length: Float, val spread: Float, val closed: Float, val tone: Float)
internal val PETALS = listOf(PetalRing(7, 1f, 78f, 9f, 0f), PetalRing(6, .90f, 62f, 7f, .35f), PetalRing(5, .74f, 50f, 5f, .7f))

internal val Phase.ink: Int get() = when (this) {
    Phase.Menstrual -> 0xFFE56B93; Phase.Follicular -> 0xFF3FB98A; Phase.Ovulation -> 0xFFF0B43C; Phase.EarlyLuteal -> 0xFFA78BFA
    Phase.LateLuteal -> 0xFF7F8BF2; Phase.Late -> 0xFFC58BB4; Phase.Between -> 0xFF8FA3C8
}.toInt()

internal enum class Eyes { Dot, Shut, Wide, Half }
/** [mouth] runs from -1 (down) to 1 (a full smile). [brows] above 0 look worried, below 0 cross. */
internal class Face(val mouth: Float, val eyes: Eyes = Eyes.Dot, val brows: Float = 0f, val open: Boolean = false)
internal val FACES = mapOf(
    "Happy" to Face(.9f), "Calm" to Face(.5f, Eyes.Shut), "Energetic" to Face(1f, Eyes.Wide, open = true), "Neutral" to Face(0f),
    "Tired" to Face(-.15f, Eyes.Half), "Sad" to Face(-.7f, brows = .8f), "Anxious" to Face(-.35f, Eyes.Wide, .7f), "Irritable" to Face(-.4f, brows = -.5f),
)
/** The moods offered in one tap, on the home screen and in the widget. */
internal val QUICK_MOODS = listOf("Happy", "Calm", "Tired", "Sad")

/** The edge of a lily pad with radius [r] around 0,0. Its notch points towards [turn]. The first point is inside the notch. */
internal inline fun leafEdge(turn: Float, seed: Float, r: Float, point: (Boolean, Float, Float) -> Unit) {
    // Starts away from the middle, so whatever lies on the pad always has leaf under it.
    point(true, cos(turn) * r * .40f, sin(turn) * r * .40f)
    val gap = .17f
    for (i in 0..72) {
        val at = turn + gap + (TURN - 2 * gap) * i / 72
        val soft = min(1f, min(i, 72 - i) / 5f)
        val reach = r * (1 + .02f * sin(3 * at + seed) + .012f * sin(5 * at + 2 * seed)) * (.93f + .07f * sqrt(soft))
        point(false, cos(at) * reach, sin(at) * reach)
    }
}
