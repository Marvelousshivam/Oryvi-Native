package space.oryvi.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import space.oryvi.app.OryviModel
import space.oryvi.app.Saved
import space.oryvi.core.AgeBand
import space.oryvi.core.Confidence
import space.oryvi.core.CycleEngine
import space.oryvi.core.CycleState
import space.oryvi.core.CycleSettings
import space.oryvi.core.DateRange
import space.oryvi.core.DayLog
import space.oryvi.core.Flow
import space.oryvi.core.Goal
import space.oryvi.core.Learn
import space.oryvi.core.Note
import space.oryvi.core.Phase
import space.oryvi.core.Regularity
import space.oryvi.core.Sign
import space.oryvi.core.Situation
import space.oryvi.core.Timing
import space.oryvi.core.Usual
import space.oryvi.core.daysPastRange
import space.oryvi.core.TrackRecord
import java.time.LocalDate
import kotlin.math.roundToInt
import space.oryvi.app.tr

private class LogRequest(val date: LocalDate, val start: DayLog)

@Composable
fun HomeScreen(model: OryviModel, saved: Saved, today: LocalDate, still: Boolean, read: (String) -> Unit) {
    val settings = saved.data.settings
    val state = remember(saved.data, today) { CycleEngine.state(saved.data, today) }
    val record = remember(saved.data, today) { CycleEngine.trackRecord(saved.data, today) }
    var logging by remember { mutableStateOf<LogRequest?>(null) }
    val todays = saved.data.draft(today)
    var logged by remember { mutableIntStateOf(0) }
    val log = { l: DayLog -> model.log(today, l); logged++; Unit }
    val edit = { logging = LogRequest(today, todays) }
    val type = MaterialTheme.typography
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant

    BoxWithConstraints(Modifier.fillMaxSize()) {
    val wide = maxWidth > 560.dp && maxWidth > maxHeight
    val tall = maxHeight
    val scroll = rememberScrollState()
    val resting by remember { derivedStateOf { scroll.isScrollInProgress || scroll.value > 1100 } }
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 22.dp, vertical = if (wide) 6.dp else 16.dp)) {
        when {
            settings.situation.pausesPredictions -> {
                if (!saved.prefs.plainHome) LotusMark(.5f, still, Modifier.fillMaxWidth().height(300.dp))
                Centered(tr("Predictions are paused"), type.headlineMedium)
                Spacer(Modifier.height(8.dp))
                Centered(
                    if (settings.situation == Situation.Pregnant) tr("You can still log how each day goes.")
                    else tr("Cycles can take a while to return. You can still log how each day goes."), type.bodyLarge,
                )
                Box(Modifier.fillMaxWidth().padding(top = 8.dp), Alignment.Center) {
                    TextButton({ model.cycle { it.copy(situation = Situation.None) } }) { Text(tr("Turn predictions back on")) }
                }
            }
            state == null -> {
                if (!saved.prefs.plainHome) LotusMark(.06f, still, Modifier.fillMaxWidth().height(300.dp))
                Centered(tr("Ready when you are"), type.headlineMedium)
                Spacer(Modifier.height(8.dp))
                Centered(tr("Log the first day of a period and Oryvi starts counting from there."), type.bodyLarge)
            }
            else -> {
                val position = remember(state.cycleStart, state.day) { Animatable(state.day.toFloat()) }
                val scope = rememberCoroutineScope()
                // Read as a whole day, so turning the pond only redraws the words when the day changes.
                val shown by remember(position) { derivedStateOf { position.value.roundToInt() } }
                val away = shown != state.day
                val phase = phaseName(CycleEngine.phaseOn(state, shown), settings)
                val title = when {
                    // "Day 101" would look like a fault. This is a gap in the record, so say that.
                    !away && state.timing is Timing.NeedsUpdate -> days(state.day - 1)
                    else -> tr("Day {0}", shown)
                }
                // With ranges this wide, naming a phase would be a guess dressed up as a fact.
                val known = !settings.situation.hasPhases || state.confidence != Confidence.Low || CycleEngine.phaseOn(state, shown) == Phase.Menstrual
                val under = when {
                    away && !known -> state.cycleStart.plusDays(shown - 1L).title()
                    away -> "${state.cycleStart.plusDays(shown - 1L).title()}, ${phase.lowercase()}"
                    // Said calmly. A big "10 days late" frightens people, and most of the time nothing is wrong.
                    state.timing is Timing.Late && settings.varies -> tr("a longer cycle this time")
                    state.timing is Timing.Late -> tr("{0} later than usual", days((state.timing as Timing.Late).days))
                    state.timing is Timing.NeedsUpdate -> tr("since your last logged {0}", if (settings.situation.hasPhases) tr("period") else tr("bleed"))
                    !known -> tr("of about {0}", days(state.expectedLength))
                    else -> phase
                }
                val pond: @Composable (Modifier) -> Unit = { m ->
                Column(m) {
                if (!away) Centered(greeting(saved.prefs.name), type.bodyMedium)
                Centered(title, if (wide) type.headlineMedium else type.displayMedium)
                Centered(under, type.bodyLarge)
                LotusPond(
                    state, position, still, !saved.prefs.plainHome, MaterialTheme.colorScheme.onSurface, tr("{0}. {1}. Swipe to look at other days.", title, under),
                    // On its side the phone is short, so the pond takes the height that's left.
                    if (wide) Modifier.fillMaxWidth().height((tall - 160.dp).coerceIn(150.dp, 420.dp))
                    else Modifier.fillMaxWidth().aspectRatio(if (saved.prefs.plainHome) 2.1f else 1.42f),
                    logged, resting,
                )
                // The button is taller than its place, so the cards don't sit far below when it's hidden.
                Box(Modifier.fillMaxWidth().height(26.dp), Alignment.Center) {
                    if (away) TextButton({ scope.launch { position.animateTo(state.day.toFloat()) } }, Modifier.requiredHeight(48.dp)) { Text(tr("Back to today")) }
                }
                }
                }
                val period: @Composable () -> Unit = { NextPeriodCard(state, settings, record, today, still, saved.prefs.dayChances) { model.prefs { it.copy(dayChances = !it.dayChances) } } }
                val fertile: @Composable () -> Unit = {
                    val range = state.usefulFertileDays()
                    if (range == null && state.fertileEstimate != null && settings.goal == Goal.Conceive) Panel {
                        Text(
                            if (state.completedLengths.size < 3) tr("It's too early to estimate your fertile days. Each period you log narrows them down, and ovulation tests can find them sooner.")
                            else tr("Your cycles vary too much for counting days to find your fertile days. Ovulation tests look for the real thing, so they suit you better."), Modifier.padding(18.dp), style = type.bodyMedium)
                    }
                    range?.takeIf { !today.isAfter(it.end) }?.let {
                        Panel {
                            Column(Modifier.padding(18.dp), Arrangement.spacedBy(6.dp)) {
                                Text(tr("Possible fertile days: {0}", it.short()), style = type.titleMedium)
                                Text(tr("Counting days can only give a wide guess. Don't rely on it to avoid pregnancy."), style = type.bodyMedium, color = quiet)
                            }
                        }
                    }
                }
                val cards: @Composable (Modifier) -> Unit = { m -> Column(m, Arrangement.spacedBy(12.dp)) {
                    val note = remember(saved.data, today) { CycleEngine.note(saved.data, state, today) }
                    val advice = advice(state, note, settings)
                    val said: @Composable () -> Unit = { advice?.let { Panel { Text(it, Modifier.padding(18.dp), style = type.bodyMedium) } } }
                    val usual = remember(saved.data, today) { Usual.outlook(saved.data, today) }
                    if (settings.goal == Goal.Conceive && state.usefulFertileDays() != null) fertile()
                    period()
                    if (settings.regularity == null && !settings.varies && settings.situation.hasPhases && state.completedLengths.size < 3 && !saved.prefs.regularAsked) RegularCard(model)
                    // Someone who is late needs this first, not at the bottom.
                    if (state.timing is Timing.Late) said()
                    TodayCard(todays, settings, usual.now, log, edit)
                    if (usual.now.isNotEmpty() || usual.soon.isNotEmpty()) UsualCard(usual)
                    if (settings.goal != Goal.Conceive || state.usefulFertileDays() == null) fertile()
                    settings.birthControl?.let { BirthControlCard(it, today) }
                    if (state.phase == Phase.Menstrual) ChangeCard(model, saved.prefs)
                    if (remember(state, today) { CycleEngine.kitWindow(state, today) } != null) KitCard(model, saved, state, if (settings.situation.hasPhases) tr("period") else tr("bleed"))
                    if (state.timing !is Timing.Late) said()
                    Learn.suggest(settings, state, note)?.let { a ->
                        Panel { Column(Modifier.padding(vertical = 4.dp)) { AboutRow(a.title, a.line) { read(a.id) } } }
                    }
                } }
                if (wide) Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) { pond(Modifier.weight(1f)); cards(Modifier.weight(1f).padding(top = 10.dp)) }
                else { pond(Modifier.fillMaxWidth()); cards(Modifier.fillMaxWidth()) }
            }
        }

        if (state == null || settings.situation.pausesPredictions) { Spacer(Modifier.height(20.dp)); TodayCard(todays, settings, emptyList(), log, edit) }
        AnimatedVisibility(todays.flow?.isPeriod != true && !settings.situation.pausesPredictions && couldStart(state)) {
            OutlinedButton(
                { logging = LogRequest(today, todays.copy(flow = Flow.Medium)) },
                Modifier.fillMaxWidth().padding(top = 10.dp).height(56.dp),
            ) { Text(if (settings.situation.hasPhases) tr("My period started") else tr("My bleed started")) }
        }
        Spacer(Modifier.height(PillSpace - 16.dp))
    }
    }

    logging?.let { r -> LogSheet(r.date, r.start, settings, { logging = null }, { n -> model.cycle { it.copy(customSymptoms = it.customSymptoms + n) } }) { model.log(r.date, it); logged++; logging = null } }
}

/** One-tap logging for the things this person tracks. Each tap saves straight away. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TodayCard(todays: DayLog, settings: CycleSettings, now: List<Usual>, log: (DayLog) -> Unit, edit: () -> Unit) = Panel {
    Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 18.dp), Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("How's today?"), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Link(if (todays.isEmpty) tr("Log today") else tr("Edit"), onClick = edit)
        }
        MoodRow(QUICK_MOODS, todays.mood) { log(todays.copy(mood = it)) }
        val quick = settings.allSymptoms.filter { it in settings.tracked }.take(6)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            quick.forEach { s -> Chip(s, s in todays.symptoms) { log(todays.copy(symptoms = if (s in todays.symptoms) todays.symptoms - s else todays.symptoms + s)) } }
        }
        if (settings.medicines.isNotEmpty()) {
            Text(tr("Medicine taken"), Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                settings.medicines.sortedBy { it.at }.forEach { m -> Chip(m.name, m.name in todays.taken) { log(todays.copy(taken = if (m.name in todays.taken) todays.taken - m.name else todays.taken + m.name)) } }
            }
        }
        val rest = listOfNotNull(
            todays.flow?.let { if (it == Flow.Spotting) tr("Spotting") else tr("{0} flow", tr(it.label)) }, todays.mood?.takeIf { it !in QUICK_MOODS }?.let { tr(it) },
            todays.temperature?.let { tr("Temperature added") }, todays.ovulationTest?.let { if (it) tr("Positive ovulation test") else tr("Negative ovulation test") },
            todays.discharge?.let { tr("Discharge added") }, tr("Sex or drive added").takeIf { todays.sex != null || todays.drive != null },
            todays.pain?.let { tr("Pain {0} out of 10", it) },
            (todays.symptoms - quick.toSet()).sorted().joinToString { tr(it) }.ifEmpty { null }, tr("Note added").takeIf { todays.note.isNotBlank() },
        )
        if (rest.isNotEmpty()) Text(rest.joinToString(", "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val back = reply(todays, now)
        AnimatedVisibility(back != null) { Text(back.orEmpty(), Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium) }
    }
}

/** For people who skipped it in setup. After three cycles Oryvi can see the answer for itself. */
@Composable
private fun RegularCard(model: OryviModel) = Panel {
    Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 8.dp), Arrangement.spacedBy(8.dp)) {
        Text(tr("How regular are you?"), style = MaterialTheme.typography.titleMedium)
        Text(tr("It matters most now, before Oryvi has seen how much your cycles vary."), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Choices(Regularity.entries, null, { it.label }) { r -> model.cycle { it.copy(regularity = r) } }
        Link(tr("Not sure")) { model.prefs { it.copy(regularAsked = true) } }
    }
}

/** Answers what was just logged, so it doesn't feel like filling in a form. Only says what's true for this person. */
private fun reply(l: DayLog, now: List<Usual>): String? {
    val known = now.firstOrNull { it.name in l.symptoms || it.name == l.mood }
    return when {
        (l.pain ?: 0) >= 7 -> tr("That's a lot of pain. Warmth on your belly can ease cramps, and rest is allowed.")
        known != null -> tr("{0} came around this time in {1} of {2} earlier cycles too, so it may be your cycle.", tr(known.name), known.cycles, known.outOf)
        l.mood == "Sad" || l.mood == "Anxious" -> tr("Sorry today is a hard one. If it lasts most of the month, a doctor can help.")
        else -> null
    }
}

private fun greeting(name: String): String {
    val hour = java.time.LocalTime.now().hour
    val hello = if (hour in 4..11) tr("Good morning") else if (hour in 12..16) tr("Good afternoon") else if (hour in 17..22) tr("Good evening") else tr("Hello")
    return if (name.isBlank()) hello else "$hello, $name"
}

private val QUICK_MOODS = listOf("Happy", "Calm", "Tired", "Sad")

private fun couldStart(s: CycleState?): Boolean = when {
    s == null -> true
    s.phase == Phase.Menstrual -> false
    else -> (s.timing as? Timing.Expected)?.let { it.inDays <= 7 } ?: true
}

private fun phaseName(p: Phase, s: CycleSettings) = if (p == Phase.Menstrual && !s.situation.hasPhases) tr("Bleed") else tr(p.label)

fun nextLine(s: CycleState, settings: CycleSettings): String {
    val what = if (settings.situation.hasPhases) tr("period") else tr("bleed")
    return when (s.timing) {
        is Timing.Expected -> tr("Next {0} likely {1}", what, s.nextPeriodRange.short())
        Timing.DueNow -> tr("Your {0} could start any day", what)
        is Timing.Late -> if (settings.varies) tr("Your {0} could start any day", what) else tr("Expected around {0}", s.nextPeriod.short())
        is Timing.NeedsUpdate -> tr("Have you had a {0} since {1}?", what, s.cycleStart.short())
        Timing.Paused -> tr("Predictions are paused")
    }
}

/** Why the range is what it is, in one or two short sentences. */
fun whyLine(s: CycleState, r: TrackRecord?, varies: Boolean = false): String {
    val base = when {
        s.timing is Timing.NeedsUpdate -> return tr("Add it in the calendar and predictions will pick up again.")
        // Someone who is late needs to know what changed, not how steady they used to be.
        // "Usual" only once there are a few cycles to call usual. Never "late": it's information, not an alarm.
        s.timing is Timing.Late && varies && s.completedLengths.size < 3 -> return tr("This is {0} past the range Oryvi expected, which ended on {1}. That can happen when cycles vary, and the count carries on.", days(s.daysPastRange), s.nextPeriodRange.end.short())
        s.timing is Timing.Late && varies -> return tr("This is {0} past your usual range, which ended on {1}. That can happen when cycles vary, and the count carries on.", days(s.daysPastRange), s.nextPeriodRange.end.short())
        s.timing is Timing.Late -> return tr("Your usual range ended on {0}.", s.nextPeriodRange.end.short())
        s.timing == Timing.DueNow -> return tr("Most likely by {0}.", s.nextPeriodRange.end.short())
        s.ovulation != null -> s.ovulation!!.let { o ->
            if (o.sign == Sign.Test) tr("Your ovulation test puts ovulation around {0}. This range counts from there.", o.date.short())
            else tr("Your temperature puts ovulation around {0}. This range counts from there.", o.date.short())
        }
        s.completedLengths.isEmpty() -> tr("This is a first guess, so it's a wide range. It narrows as you log.")
        s.completedLengths.size < 3 -> tr("This is an early guess. It gets better with each period you log.")
        s.confidence == Confidence.High -> tr("Your cycles are steady, about {0}.", days(s.expectedLength))
        s.confidence == Confidence.Medium -> tr("Your cycles average {0}, with some variation.", days(s.expectedLength))
        else -> tr("Your cycles vary quite a bit, so this is a wide range.")
    }
    if (r == null) return base
    return base + if (r.insideRange == r.predictions) tr(" Your last {0} periods came inside the range.", r.predictions) else tr(" {0} of your last {1} periods came inside the range.", r.insideRange, r.predictions)
}

/** A fertile estimate wider than this covers most of the cycle and helps nobody. */
fun CycleState.usefulFertileDays(): DateRange? = fertileEstimate?.takeIf { it.days <= 18 }

private fun advice(s: CycleState, note: Note?, settings: CycleSettings): String? {
    val typical = if (settings.age == AgeBand.Under18) tr("At your age, most cycles run 21 to 45 days.") else tr("Most adult cycles run 24 to 38 days.")
    return when {
        s.timing is Timing.NeedsUpdate ->
            if (!settings.situation.hasPhases) tr("Some methods stop bleeding altogether. If this is new for you, a pharmacist or doctor can say whether it's expected.")
            else tr("If you really haven't had a period in this long and don't know why, it's worth seeing a doctor.")
        s.timing is Timing.Late ->
            if (!settings.situation.hasPhases) tr("Bleeds on birth control can come late or not at all. If you missed any doses and pregnancy is possible, take a test.")
            else tr("Stress, travel, illness and weight changes can all delay a period. If pregnancy is possible, a test can tell you.")
        note is Note.StrongPain -> tr("You scored your pain 7 or more in {0} of your last {1} periods. Pain that strong isn't something you have to put up with. A doctor can help.", note.periods, note.outOf)
        note is Note.FewPeriods && settings.hasPmos -> tr("Periods logged in the last year: {0}. If that's all of them, it's worth seeing a doctor, even when you know you have PMOS.", note.count)
        note is Note.FewPeriods -> tr("Periods logged in the last year: {0}. If that's all of them, it's worth seeing a doctor.", note.count)
        note is Note.LongPeriod -> tr("Your last period lasted {0}. Up to 8 is typical. If that keeps happening, or bleeding is heavy, it's worth mentioning to a doctor.", days(note.days))
        note is Note.LongCycle && settings.hasPmos -> tr("Your last cycle was {0}. Long ones are common with PMOS. Fewer than 4 periods a year is worth telling your doctor about.", days(note.days))
        note is Note.LongCycle -> tr("Your last cycle was {0}. {1} One long cycle is common. If it keeps happening, it's worth mentioning to a doctor.", days(note.days), typical)
        note is Note.ShortCycle -> tr("Your last cycle was {0}. {1} If short ones keep happening, it's worth mentioning to a doctor.", days(note.days), typical)
        note is Note.WideVariation -> tr("Your recent cycles ran from {0} to {1}. Changes of up to about 9 days are typical. It's often nothing, but worth mentioning to a doctor.", note.shortest, days(note.longest))
        else -> null
    }
}
