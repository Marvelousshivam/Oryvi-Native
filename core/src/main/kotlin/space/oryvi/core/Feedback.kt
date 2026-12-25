package space.oryvi.core

/** What someone sends when something is wrong or missing. Oryvi can't send anything itself: the person sees all of it, then sends it from their own email app. */
object Feedback {
    /** Shivam's inbox for Oryvi. */
    const val MAIL = "support@update.oryvi.space"
    const val HOME = "https://github.com/Marvelousshivam/Oryvi-Native"
    const val VERSIONS = "$HOME/releases"

    /** The version always goes along. [phone] only if the person adds it. Always in English, for whoever reads it. */
    fun facts(version: String, phone: String? = null) = "Oryvi $version" + if (phone == null) "" else ", $phone"

    /** About the phone only, never about the person. */
    fun phone(maker: String, model: String, android: String, language: Language, textPercent: Int): String {
        val name = if (model.startsWith(maker, ignoreCase = true)) model else "$maker $model"
        return "${name.trim().replaceFirstChar { it.uppercase() }}, Android $android, ${language.name}, text size $textPercent%"
    }

    fun message(words: String, facts: String) = "${words.trim()}\n\n$facts"

    /** An email link with the whole message inside it. Gmail opens an empty mail when the text is handed over separately. */
    fun link(message: String): String {
        fun safe(t: String) = java.net.URLEncoder.encode(t.replace("\r\n", "\n").replace("\n", "\r\n"), "UTF-8").replace("+", "%20")
        return "mailto:$MAIL?subject=${safe("Oryvi feedback")}&body=${safe(message)}"
    }
}
