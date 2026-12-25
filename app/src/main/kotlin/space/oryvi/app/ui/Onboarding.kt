package space.oryvi.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import space.oryvi.app.OryviModel
import space.oryvi.app.Saved
import space.oryvi.core.AgeBand
import space.oryvi.core.Condition
import space.oryvi.core.CycleEngine
import space.oryvi.core.CycleSettings
import space.oryvi.core.Goal
import space.oryvi.core.Language
import space.oryvi.core.OryviData
import space.oryvi.core.Phase
import space.oryvi.core.Regularity
import space.oryvi.core.Situation
import java.time.LocalDate
import space.oryvi.app.tr
import space.oryvi.app.Words

/** docs/plan.md, section 5. Each question says why it's asked, and every one can be skipped. */
private enum class Step { Welcome, Dates, Usual, Situation, Age, Conditions, Goal, Track, Private, Ready }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Onboarding(model: OryviModel, saved: Saved, today: LocalDate, still: Boolean, unlock: (() -> Unit) -> Unit, canLock: () -> Boolean) {
    var step by remember { mutableStateOf(Step.Welcome) }
    var s by remember { mutableStateOf(CycleSettings()) }
    val go = { by: Int -> step = Step.entries[(step.ordinal + by).coerceIn(0, Step.entries.lastIndex)] }
    val share = step.ordinal / Step.entries.lastIndex.toFloat()
    val open by animateFloatAsState(.08f + .92f * share, tween(if (still) 0 else 900), label = "open")
    val type = MaterialTheme.typography
    BackHandler(step != Step.Welcome) { go(-1) }

    var name by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        if (step != Step.Welcome) LinearProgressIndicator({ share }, Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 10.dp), drawStopIndicator = {})
        AnimatedContent(step, Modifier.weight(1f), transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) }, label = "step") { at ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 12.dp), Arrangement.spacedBy(14.dp)) {
                LotusMark(open, still, Modifier.fillMaxWidth().height(if (at == Step.Welcome) 340.dp else if (at == Step.Ready) 280.dp else 120.dp))
                when (at) {
                    Step.Welcome -> {
                        Text(tr("Your cycle, kept on this phone"), style = type.headlineMedium)
                        Text(tr("There's no account, and Oryvi has no internet access. What you log is encrypted here and goes nowhere unless you save a backup yourself."), style = type.bodyLarge)
                    }
                    Step.Dates -> Question(tr("When did your last period start?"), tr("This starts the count. If you remember earlier ones, tap those first days too. Even one more makes predictions better.")) {
                        MonthGrid(today, null, chosen = s.knownStarts, latest = today, onSelect = { d -> s = s.copy(knownStarts = s.knownStarts.toggle(d)) },
                            draw = { d -> if (d in s.knownStarts || saved.data.logs[d]?.flow?.isPeriod == true) drawCircle(Phase.Menstrual.color.copy(alpha = .62f), size.minDimension * .42f) })
                        BringHistory(model)
                        if (s.knownStarts.isNotEmpty()) Text(tr("Chosen: {0}", s.knownStarts.sorted().joinToString { it.short() }), style = type.bodyMedium)
                    }
                    Step.Usual -> Question(tr("What's usual for you?"), tr("Oryvi starts here, then learns from what you log.")) {
                        Panel { CycleControls(s) { s = it } }
                    }
                    Step.Situation -> Question(tr("Does any of this apply right now?"), tr("Each of these changes what a prediction can honestly say.")) { SituationQuestion(s) { s = it } }
                    Step.Age -> Question(tr("How old are you?"), tr("Typical cycles change with age, so this sets a better starting point.")) { AgeQuestion(s) { s = it } }
                    Step.Conditions -> Question(tr(CONDITIONS_TITLE), tr("PMOS changes cycles enough that Oryvi starts from different numbers. The others decide which health pages you see first. Skip this if none apply.")) { ConditionsQuestion(s) { s = it } }
                    Step.Goal -> Question(tr("What would help most?"), tr("This decides what you see first.")) { GoalQuestion(s) { s = it } }
                    Step.Track -> Question(tr("What do you want to keep track of?"), tr("These come first when you log a day. You can always log the others.")) { TrackedQuestion(s) { s = it } }
                    Step.Private -> Question(tr("Keep it private"), tr("All of these are optional, and you can change them in Settings.")) { PrivacyControls(model, saved.prefs, unlock, canLock) }
                    Step.Ready -> { Ready(saved.data.copy(settings = s), today); NameField(name) { name = it } }
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            when (step) {
                Step.Welcome -> { BigButton(tr("Get started")) { go(1) }; RestoreButton(model, tr("I have a backup"))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally)) { Language.entries.filter { it != Words.language }.forEach { l -> Link(l.own) { model.prefs { it.copy(language = l) } } } } }
                Step.Ready -> BigButton(tr("Open Oryvi")) { model.finishSetup(s, name) }
                else -> {
                    BigButton(tr("Next")) { go(1) }
                    if (!s.answers(step) && !(step == Step.Dates && saved.data.logs.isNotEmpty())) TextButton({ go(1) }) { Text(tr("Skip")) } else TextButton({ go(-1) }) { Text(tr("Back")) }
                }
            }
        }
    }
}

private fun CycleSettings.answers(step: Step) = when (step) {
    Step.Dates -> knownStarts.isNotEmpty()
    Step.Usual -> typicalCycle != null || typicalPeriod != null || regularity != null
    Step.Age -> age != null
    Step.Conditions -> conditions.isNotEmpty()
    Step.Goal -> goal != null
    Step.Track -> tracked.isNotEmpty()
    else -> true
}

private fun <T> Set<T>.toggle(x: T) = if (x in this) this - x else this + x

@Composable
private fun Question(title: String, why: String, content: @Composable ColumnScope.() -> Unit) {
    Text(title, style = MaterialTheme.typography.headlineMedium)
    Text(why, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), content = content)
}

@Composable
fun NameField(name: String, change: (String) -> Unit) = OutlinedTextField(
    name, { change(it.filter { c -> c != '\n' }.take(24)) }, Modifier.fillMaxWidth(), label = { Text(tr("What should Oryvi call you?")) }, singleLine = true,
    supportingText = { Text(tr("Optional. It stays on this phone and isn't in your backups.")) }, keyboardOptions = KeyboardOptions(KeyboardCapitalization.Words),
)

@Composable
private fun Ready(data: OryviData, today: LocalDate) {
    val s = data.settings
    val state = remember(data) { CycleEngine.state(data, today) }
    val type = MaterialTheme.typography
    when {
        s.situation.pausesPredictions -> {
            Text(tr("Predictions are paused for now"), style = type.headlineMedium)
            Text(tr("You can still log how each day goes. When your periods come back, turn predictions on again from the home screen."), style = type.bodyLarge)
        }
        state == null -> {
            Text(tr("Ready when you are"), style = type.headlineMedium)
            Text(tr("Log the first day of your next period and Oryvi starts counting from there."), style = type.bodyLarge)
        }
        else -> {
            Text(tr("Here's what we know so far"), style = type.headlineMedium)
            Panel {
                Column(Modifier.padding(18.dp), Arrangement.spacedBy(6.dp)) {
                    Text(nextLine(state, s), style = type.titleMedium)
                    Text(whyLine(state, null), style = type.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun CycleControls(s: CycleSettings, change: (CycleSettings) -> Unit) = Column(Modifier.padding(vertical = 8.dp)) {
    MonthRing(s.typicalCycle, s.typicalPeriod)
    LengthRow(tr("Cycle length"), s.typicalCycle, 28, 15..90) { change(s.copy(typicalCycle = it)) }
    LengthRow(tr("Period length"), s.typicalPeriod, 5, 2..10) { change(s.copy(typicalPeriod = it)) }
    Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp), Arrangement.spacedBy(8.dp)) {
        Text(tr("How regular are you?"), style = MaterialTheme.typography.titleMedium)
        Choices(Regularity.entries, s.regularity, { it.label }) { change(s.copy(regularity = it)) }
    }
}

@Composable
fun SituationQuestion(s: CycleSettings, change: (CycleSettings) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Choices(Situation.entries, s.situation, { it.label }, clearable = false) { change(s.copy(situation = it ?: Situation.None)) }
    when (s.situation) {
        Situation.HormonalContraception -> Hint(tr("Bleeding on birth control comes from the change in hormones, not a cycle. Oryvi will predict bleeds and leave out phases and fertile days."))
        Situation.Pregnant, Situation.Postpartum -> Hint(tr("Predictions pause until you turn them back on. Logging still works."))
        Situation.Perimenopause -> Hint(tr("Cycles often change a lot now, so your ranges will be wider."))
        Situation.None -> Unit
    }
}

@Composable
fun AgeQuestion(s: CycleSettings, change: (CycleSettings) -> Unit) = Choices(AgeBand.entries, s.age, { it.label }) {
    // Fertility goals aren't offered to under-18s, so an earlier choice is cleared.
    change(s.copy(age = it, goal = s.goal.takeUnless { g -> it == AgeBand.Under18 && (g == Goal.Conceive || g == Goal.Avoid) }))
}

const val CONDITIONS_TITLE = "Has a doctor told you that you have any of these?"

@Composable
fun ConditionsQuestion(s: CycleSettings, change: (CycleSettings) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Condition.entries.forEach { c -> Chip(c.label, c in s.conditions) { change(s.copy(conditions = s.conditions.toggle(c))) } }
    if (s.hasPmos) Hint(tr("Oryvi will start from longer cycles, show wider ranges, and never call you late."))
}

@Composable
fun GoalQuestion(s: CycleSettings, change: (CycleSettings) -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    val options = if (s.age == AgeBand.Under18) listOf(Goal.Timing, Goal.Patterns) else Goal.entries
    Choices(options, s.goal, { it.label }) { change(s.copy(goal = it)) }
    when (s.goal) {
        Goal.Avoid -> Hint(tr("Please don't use Oryvi as birth control. Counting days can't tell when you're fertile, so Oryvi won't show fertile days. A pharmacist or doctor can go through methods that work."))
        Goal.Conceive -> Hint(tr("Oryvi shows a wide range of possible fertile days, because counting days alone can't narrow it down. Ovulation tests can."))
        else -> Unit
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrackedQuestion(s: CycleSettings, change: (CycleSettings) -> Unit) {
    var naming by remember { mutableStateOf(false) }
    Column {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            s.allSymptoms.forEach { x -> Chip(x, x in s.tracked) { change(s.copy(tracked = s.tracked.toggle(x))) } }
        }
        Link(tr("Add your own")) { naming = true }
        s.customSymptoms.sorted().forEach { x ->
            Link(tr("Remove {0} from the list", x)) { change(s.copy(customSymptoms = s.customSymptoms - x, tracked = s.tracked - x)) }
        }
    }
    if (naming) NameDialog(s.allSymptoms, { naming = false }) { change(s.copy(customSymptoms = s.customSymptoms + it, tracked = s.tracked + it)); naming = false }
}

@Composable
private fun Hint(text: String) = Panel { Text(text, Modifier.padding(18.dp), style = MaterialTheme.typography.bodyMedium) }
