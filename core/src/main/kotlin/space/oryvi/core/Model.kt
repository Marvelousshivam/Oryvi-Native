package space.oryvi.core

import java.time.LocalDate

enum class Flow(val label: String) {
    Spotting("Spotting"), Light("Light"), Medium("Medium"), Heavy("Heavy");

    /** Spotting alone never starts or extends a period. */
    val isPeriod: Boolean get() = this != Spotting
}

enum class Discharge(val label: String) { Dry("Dry"), Sticky("Sticky or creamy"), Stretchy("Clear and stretchy"), Unusual("Unusual for me") }
enum class Sex(val label: String) { Protected("Protected"), Unprotected("Unprotected") }
enum class Drive(val label: String) { Low("Low"), Medium("Medium"), High("High") }

data class DayLog(
    val flow: Flow? = null,
    val symptoms: Set<String> = emptySet(),
    val mood: String? = null,
    val note: String = "",
    /** 0 to 10, or null when it wasn't asked for. */
    val pain: Int? = null,
    /** Names of the medicines taken that day. */
    val taken: Set<String> = emptySet(),
    /** Waking temperature in °C, taken before getting up. */
    val temperature: Double? = null,
    /** Result of a home ovulation test, or null when none was done. */
    val ovulationTest: Boolean? = null,
    val discharge: Discharge? = null,
    val sex: Sex? = null,
    val drive: Drive? = null,
) {
    val isEmpty: Boolean get() = flow == null && symptoms.isEmpty() && mood == null && note.isBlank() && pain == null && taken.isEmpty() && temperature == null && ovulationTest == null &&
        discharge == null && sex == null && drive == null
}

/** One day from a watch or phone, read through Health Connect. Kept apart from what the person logs. */
data class Body(val steps: Int? = null, /** Minutes. */ val sleep: Int? = null, /** Resting beats a minute. */ val heart: Int? = null, /** Difference from the usual, in °C. */ val skin: Double? = null)

enum class Regularity(val label: String) { Regular("Pretty regular"), Some("Varies a bit"), Varies("Varies a lot") }

enum class Situation(val label: String) {
    None("None of these"),
    HormonalContraception("Hormonal birth control"),
    Pregnant("Pregnant"),
    Postpartum("Recently gave birth, or breastfeeding"),
    Perimenopause("Perimenopause");

    val pausesPredictions: Boolean get() = this == Pregnant || this == Postpartum
    /** Hormonal methods usually stop ovulation, so phases and fertile days don't apply. */
    val hasPhases: Boolean get() = this != HormonalContraception
}

/** Diagnoses the person already has. Oryvi never guesses one. */
enum class Condition(val label: String) {
    Pmos("PMOS (also called PCOS)"), Endometriosis("Endometriosis"), Fibroids("Fibroids"), Thyroid("Thyroid condition"), Pmdd("PMDD"),
}

data class Medicine(val name: String, /** Minutes after midnight. */ val at: Int)

/** Things to have at home before a period. [ready] counts only for the cycle that began on [readyFor]. */
data class Kit(val items: Set<String> = emptySet(), val ready: Set<String> = emptySet(), val readyFor: LocalDate? = null) {
    fun missing(cycle: LocalDate): Set<String> = if (cycle == readyFor) items - ready else items
    fun toggle(item: String, cycle: LocalDate): Kit {
        val now = if (cycle == readyFor) ready else emptySet()
        return copy(ready = if (item in now) now - item else now + item, readyFor = cycle)
    }
}

val KIT_ITEMS = listOf("Pads", "Tampons", "Panty liners", "Menstrual cup", "Period underwear", "Pain relief", "Heat pack")

/** Birth control that needs something done on certain days. A daily pill is a medicine instead. */
enum class Method(val label: String) {
    Patch("Patch"), Ring("Ring"), Injection("Injection"), Implant("Implant"), Coil("Coil (IUD)");

    /** Four weeks at a time, counted from the day it was first put on or in. */
    val repeats: Boolean get() = this == Patch || this == Ring
}
enum class Step(val label: String) { NewPatch("New patch"), PatchOff("Take the patch off"), NewRing("New ring"), RingOut("Take the ring out"), Visit("Due for renewal"), Book("Time to book a renewal") }

/** [date] is the day the current patch or ring pack began or, for the others, when the next one is due. */
data class BirthControl(val method: Method, val date: LocalDate) {
    /** The first thing to do on or after [from], or null once a due date has passed. */
    fun next(from: LocalDate): Pair<LocalDate, Step>? {
        if (!method.repeats) return listOf(date.minusDays(BOOK) to Step.Book, date to Step.Visit).firstOrNull { !it.first.isBefore(from) }
        val steps = if (method == Method.Patch) listOf(0 to Step.NewPatch, 7 to Step.NewPatch, 14 to Step.NewPatch, 21 to Step.PatchOff) else listOf(0 to Step.NewRing, 21 to Step.RingOut)
        val pack = Math.floorDiv(from.toEpochDay() - date.toEpochDay(), 28L).coerceAtLeast(0)
        return (pack..pack + 1).flatMap { p -> steps.map { (d, s) -> date.plusDays(p * 28 + d) to s } }.first { !it.first.isBefore(from) }
    }
    private companion object { const val BOOK = 14L }
}

enum class AgeBand(val label: String) { Under18("Under 18"), From18("18 to 24"), From25("25 to 34"), From35("35 to 44"), From45("45 or over") }

enum class Goal(val label: String) {
    Timing("Know when my period is coming"), Patterns("Understand my patterns"),
    Conceive("Get pregnant"), Avoid("Avoid pregnancy"),
}

/** Setup answers. Null always means "not told", never a guess. */
data class CycleSettings(
    val typicalCycle: Int? = null,
    val typicalPeriod: Int? = null,
    /** Start dates given during setup. Each one gives way to a real log for that day. */
    val knownStarts: Set<LocalDate> = emptySet(),
    val regularity: Regularity? = null,
    val situation: Situation = Situation.None,
    val age: AgeBand? = null,
    val goal: Goal? = null,
    /** Symptoms to show first when logging. */
    val tracked: Set<String> = emptySet(),
    val customSymptoms: Set<String> = emptySet(),
    /** Starts of cycles the person said not to count, for example after illness. */
    val excluded: Set<LocalDate> = emptySet(),
    val conditions: Set<Condition> = emptySet(),
    val medicines: List<Medicine> = emptyList(),
    val kit: Kit = Kit(),
    /** Show temperature and ovulation tests when logging. */
    val signs: Boolean = false,
    /** Off until asked for, so nobody meets these questions by surprise. */
    val logDischarge: Boolean = false,
    val logSex: Boolean = false,
    val birthControl: BirthControl? = null,
) {
    val hasPmos: Boolean get() = Condition.Pmos in conditions
    /** Changing cycles are normal for this person, so nothing should call them late. See plan.md, "People whose cycles vary". */
    val varies: Boolean get() = hasPmos || regularity == Regularity.Varies || age == AgeBand.Under18 || situation == Situation.Perimenopause
    val allSymptoms: List<String> get() = SYMPTOMS + (customSymptoms - SYMPTOMS.toSet()).sorted()
    val showsFertileDays: Boolean
        get() = situation.hasPhases && !situation.pausesPredictions && age != AgeBand.Under18 && goal != Goal.Avoid
}

data class OryviData(
    val logs: Map<LocalDate, DayLog> = emptyMap(),
    val settings: CycleSettings = CycleSettings(),
    val body: Map<LocalDate, Body> = emptyMap(),
) {
    /** Saving a day makes its log the truth, so it also replaces a start date given during setup. */
    fun withLog(date: LocalDate, log: DayLog): OryviData = copy(
        logs = if (log.isEmpty) logs - date else logs + (date to log),
        settings = settings.copy(knownStarts = settings.knownStarts - date),
    )

    /** What the log sheet should open with. */
    fun draft(date: LocalDate): DayLog =
        logs[date] ?: if (date in settings.knownStarts) DayLog(Flow.Medium) else DayLog()
}

val SYMPTOMS = listOf(
    "Cramps", "Headache", "Bloating", "Fatigue", "Acne", "Breast tenderness", "Back pain",
    "Nausea", "Cravings", "Insomnia", "Brain fog", "Anxiety", "Irritability", "Mood swings",
)

val MOODS = listOf("Happy", "Calm", "Energetic", "Neutral", "Tired", "Sad", "Anxious", "Irritable")
