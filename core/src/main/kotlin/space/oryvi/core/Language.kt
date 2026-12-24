package space.oryvi.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Languages Oryvi speaks. English is written in the code; each other one is a file, `resources/lang/<code>.json`,
 * with the English sentence on the left and its translation on the right. To add one, add the file and a line here.
 */
enum class Language(val code: String, val own: String, val region: String = "") {
    English("en", "English"), Hindi("hi", "हिन्दी", "IN"), Bengali("bn", "বাংলা", "IN"), Marathi("mr", "मराठी", "IN"), Spanish("es", "Español"), Portuguese("pt", "Português", "BR"), French("fr", "Français", "FR"), German("de", "Deutsch", "DE");

    /** Empty for English. Read once, the first time it's needed. */
    val words: Map<String, String> by lazy {
        if (this == English) emptyMap() else Language::class.java.getResourceAsStream("/lang/$code.json")!!.bufferedReader(Charsets.UTF_8).use { it.readText() }
            .let { Json.parseToJsonElement(it).jsonObject.mapValues { (_, v) -> v.jsonPrimitive.content } }
    }

    companion object {
        fun of(code: String?): Language? = entries.firstOrNull { it.code == code }
    }
}
