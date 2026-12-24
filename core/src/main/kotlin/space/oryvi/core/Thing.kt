package space.oryvi.core

/** One thing to follow across the calendar, such as a symptom or a medicine. */
data class Thing(val kind: Kind, val name: String) {
    enum class Kind { Symptom, Mood, Medicine, Pain, Test, Sex }

    fun on(l: DayLog?): Boolean = l != null && when (kind) {
        Kind.Symptom -> name in l.symptoms
        Kind.Mood -> l.mood == name
        Kind.Medicine -> name in l.taken
        Kind.Pain -> (l.pain ?: 0) > 0
        Kind.Test -> l.ovulationTest == true
        Kind.Sex -> l.sex != null
    }

    companion object {
        /** Everything this person has logged on at least two days, most often first. Sex only while they log it, so it never turns up unasked. */
        fun logged(data: OryviData): List<Thing> {
            val count = HashMap<Thing, Int>()
            fun add(k: Kind, name: String) { count.merge(Thing(k, name), 1, Int::plus) }
            for (l in data.logs.values) {
                l.symptoms.forEach { add(Kind.Symptom, it) }; l.mood?.let { add(Kind.Mood, it) }; l.taken.forEach { add(Kind.Medicine, it) }
                if ((l.pain ?: 0) > 0) add(Kind.Pain, "Pain")
                if (l.ovulationTest == true) add(Kind.Test, "Positive ovulation test")
                if (l.sex != null && data.settings.logSex) add(Kind.Sex, "Sex")
            }
            return count.entries.filter { it.value >= 2 }.sortedWith(compareByDescending<Map.Entry<Thing, Int>> { it.value }.thenBy { it.key.name }).map { it.key }
        }
    }
}
