package space.oryvi.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import space.oryvi.core.Language
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The language Oryvi speaks. Screens that show words update by themselves when it changes. */
object Words {
    /** The phone's own language if Oryvi knows it, until the person picks one. */
    private val phone: Language get() = Language.of(Locale.getDefault().language) ?: Language.English
    var language by mutableStateOf(phone)
        private set
    fun use(p: Prefs) { language = p.language ?: phone }
    /** Keeps the phone's own country, and so its date order, when the language is the same. */
    val locale: Locale get() = if (language == Language.English || Locale.getDefault().language == language.code) Locale.getDefault() else Locale(language.code, language.region)
    private val comma get() = language == Language.German || language == Language.French || language == Language.Spanish || language == Language.Portuguese
    /** "0.5", or "0,5" where that's how it's written. Digits stay the same in every language. */
    fun decimal(x: Double, digits: Int, sign: Boolean = false): String = String.format(Locale.ROOT, if (sign) "%+.${digits}f" else "%.${digits}f", x).let { if (comma) it.replace('.', ',') else it }
    fun whole(n: Int): String = String.format(Locale.ROOT, "%,d", n).let { if (language == Language.German || language == Language.Portuguese) it.replace(',', '.') else if (comma) it.replace(',', '\u00A0') else it }

    /** Day and month the way each language writes them: "6. Jan" in German, "6 de enero" in Spanish, "6 de janeiro" in Portuguese. */
    fun dates(pattern: String): DateTimeFormatter = DateTimeFormatter.ofPattern(
        when (language) {
            Language.German -> pattern.replace(Regex("\\bd (?=M)"), "d. ").replace("EEEE d", "EEEE, d")
            Language.Spanish, Language.Portuguese -> pattern.replace("d MMMM", "d 'de' MMMM").replace("MMMM yyyy", "MMMM 'de' yyyy")
            else -> pattern
        }, locale,
    )
}

/**
 * English text in, the chosen language out. {0}, {1} are replaced by [a].
 * Anything without a translation, such as a symptom someone named themselves, comes back unchanged.
 */
fun tr(en: String, vararg a: Any?): String {
    val s = Words.language.words[en] ?: en
    if (a.isEmpty()) return s
    // One pass, so a value that happens to contain {1} is left alone.
    return SLOT.replace(s) { a[it.groupValues[1].toInt()].toString() }
}
private val SLOT = Regex("\\{(\\d)\\}")
