package space.oryvi.core

import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** Catches missing or broken translations, in every language. It can't judge whether they read well: a person has to. */
class LanguageTest {
    private val slot = Regex("\\{\\d\\}")
    private val others = Language.entries - Language.English
    private fun missing(texts: Collection<String>) = others.flatMap { l -> texts.filter { it !in l.words }.map { "${l.code}: $it" } }
    private fun code(module: String) = listOf("../$module/src/main/kotlin", "$module/src/main/kotlin").map(::File).firstOrNull { it.isDirectory }

    @Test fun everyBlankIsFilled() {
        for (l in others) for ((en, text) in l.words) { assertTrue("${l.code}: $en", text.isNotBlank()); assertEquals("${l.code}: $en", slot.findAll(en).map { it.value }.toSet(), slot.findAll(text).map { it.value }.toSet()) }
    }
    /** A file with extra or missing lines usually means someone edited one language and forgot the rest. */
    @Test fun everyLanguageHasTheSameTexts() { val all = others.map { it.words.keys }; for (k in all) assertEquals(all.first(), k) }
    @Test fun everyLabelIsTranslated() {
        val labels = Flow.entries.map { it.label } + Regularity.entries.map { it.label } + Situation.entries.map { it.label } + Condition.entries.map { it.label } +
            AgeBand.entries.map { it.label } + Goal.entries.map { it.label } + Phase.entries.map { it.label } + Measure.entries.map { it.label } + Discharge.entries.map { it.label } +
            Sex.entries.map { it.label } + Drive.entries.map { it.label } + Method.entries.map { it.label } + Step.entries.map { it.label } + Summary.Part.entries.map { it.label } + SYMPTOMS + MOODS + KIT_ITEMS + Usual.HEAVY
        assertEquals(emptyList<String>(), missing(labels))
    }
    private val pages = Learn.articles.flatMap { a -> listOf(a.title, a.line) + listOfNotNull(a.urgent) + a.doctor + a.sections.flatMap { listOf(it.title, it.text) + it.points } }.filter { it.isNotEmpty() }
    @Test fun everyHealthPageIsTranslated() = assertEquals(emptyList<String>(), missing(pages))
    /** Backup problems are written in core and shown by the app. */
    @Test fun backupMessagesAreTranslated() {
        val said = Regex("""Exception\("([^"]+)"\)|BadBackup\("([^"]+)"\)""").findAll((code("core") ?: return).resolve("space/oryvi/core/Backup.kt").readText()).map { it.groupValues[1] + it.groupValues[2] }.filter { it[0].isUpperCase() }.toSet() // the rest never reach the screen
        assertTrue(said.size >= 4); assertEquals(emptyList<String>(), missing(said))
    }
    /** Doses, hours, days and ages must be the same in every language, on every screen. */
    @Test fun numbersMatchTheEnglish() {
        val number = Regex("\\d{1,3}(?: \\d{3})+(?!\\d)|\\d[\\d,.]*\\d|\\d")
        // 19,000 is 19.000 in German and 19 000 in French, and 2.5 is 2,5 in both. A mark before exactly three digits groups thousands.
        fun plain(n: String) = n.replace(Regex("[ .,](?=\\d{3}(?!\\d))"), "").replace(',', '.')
        fun numbers(t: String) = number.findAll(slot.replace(t, "")).map { plain(it.value) }.sorted().toList()
        for (l in others) for ((en, text) in l.words) assertEquals("${l.code}: $en", numbers(en), numbers(text))
    }
    @Test fun theNumberCheckWorks() {
        val number = "19,000 2.5 165,000".split(" "); assertEquals(listOf("19000", "2.5", "165000"), number.map { it.replace(Regex("[ .,](?=\\d{3}(?!\\d))"), "").replace(',', '.') })
        assertTrue("2,5" in Language.German.words.getValue("Passing clots bigger than about 2.5 cm"))
    }
    @Test fun everythingTheAppSaysIsTranslated() {
        val call = Regex("""\btr\("((?:[^"\\]|\\.)*)"""")
        val said = (code("app") ?: return).walkTopDown().filter { it.extension == "kt" }.flatMap { f -> call.findAll(f.readText()).map { it.groupValues[1].replace("\\\"", "\"") } }.toSet()
        assertTrue(said.size > 300); assertEquals(emptyList<String>(), missing(said))
    }
    /** Every page needs somewhere to check it, and a way to get help. */
    @Test fun everyHealthPageHasSourcesAndADoctor() {
        assertEquals(Learn.articles.size, Learn.articles.map { it.id }.toSet().size)
        for (a in Learn.articles) { assertTrue(a.id, a.sources.isNotEmpty() && a.sources.all { it.url.startsWith("https://") }); assertTrue(a.id, a.doctor.isNotEmpty()) }
    }
}
