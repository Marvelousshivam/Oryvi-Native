package space.oryvi.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import kotlinx.serialization.json.*
import space.oryvi.core.Codec
import space.oryvi.core.HeadsUp
import space.oryvi.core.Language
import space.oryvi.core.OryviData
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Settings that belong to this phone. They are never written to a backup. */
data class Prefs(
    val onboarded: Boolean = false,
    val lock: Boolean = false,
    val periodReminder: Boolean = false,
    val dailyReminder: Boolean = false,
    val kitReminder: Boolean = false,
    /** A few days before a symptom that keeps coming back. */
    val usualReminder: Boolean = false,
    /** The kit card has been answered, so it isn't offered again. */
    val kitAsked: Boolean = false,
    /** "How regular are you?" has been waved away on the home screen. */
    val regularAsked: Boolean = false,
    /** When to remind about changing a pad or tampon, or 0. */
    val changeAt: Long = 0,
    val reminderHour: Int = 20,
    val reduceMotion: Boolean = false,
    val plainHome: Boolean = false,
    /** Whether the home screen widget may show more than a number. */
    val widgetWords: Boolean = false,
    /** Null until chosen, and then Oryvi follows the phone. */
    val language: Language? = null,
    /** Read from Health Connect when the app opens. */
    val health: Boolean = false,
    /** What to call the person. Empty when they'd rather not say. */
    val name: String = "",
    /** Reminders say what they're for. Off, a lock screen gives nothing away. */
    val openWords: Boolean = false,
    val backupHeader: String? = null,
    val backupKey: String? = null,
    val backupUri: String? = null,
    val lastBackup: Long = 0,
    val backupPending: Boolean = false,
    /** The chance for each day is open on the home screen. */
    val dayChances: Boolean = false,
    /** How many days before the range the period reminder comes. */
    val periodAhead: Int = 1,
)

data class Saved(val data: OryviData = OryviData(), val prefs: Prefs = Prefs())

/**
 * The whole record is one small file, encrypted with a key that never leaves Android Keystore.
 * Writes are atomic, so a crash can't leave half a file behind.
 */
class Store(context: Context) {
    private val file = AtomicFile(File(context.noBackupFilesDir, "oryvi.bin"))

    /** Throws if a record exists but can't be read. Callers must not save over it. */
    @Synchronized fun load(): Saved {
        if (!file.baseFile.exists()) return Saved()
        val bytes = file.readFully()
        val key = keystore().getKey(ALIAS, null) as? SecretKey ?: error("Encryption key is missing")
        val c = Cipher.getInstance(MODE)
        c.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, bytes, 0, NONCE))
        val o = Json.parseToJsonElement(String(c.doFinal(bytes, NONCE, bytes.size - NONCE))).jsonObject
        return Saved(Codec.decode(o.getValue("data").jsonObject), prefs(o.getValue("prefs").jsonObject))
    }

    @Synchronized fun save(s: Saved) {
        val c = Cipher.getInstance(MODE)
        c.init(Cipher.ENCRYPT_MODE, key())
        val json = buildJsonObject { put("data", Codec.encode(s.data)); put("prefs", encode(s.prefs)) }
        val bytes = c.iv + c.doFinal(json.toString().toByteArray())
        val out = file.startWrite()
        try { out.write(bytes); file.finishWrite(out) } catch (e: Exception) { file.failWrite(out); throw e }
    }

    @Synchronized fun wipe() {
        file.delete()
        keystore().deleteEntry(ALIAS)
    }

    private fun keystore() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    private fun key(): SecretKey = keystore().getKey(ALIAS, null) as? SecretKey
        ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(
                KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
            )
            generateKey()
        }

    private fun encode(p: Prefs) = buildJsonObject {
        put("onboarded", p.onboarded); put("lock", p.lock)
        put("periodReminder", p.periodReminder); put("dailyReminder", p.dailyReminder); put("kitReminder", p.kitReminder); put("usualReminder", p.usualReminder); put("kitAsked", p.kitAsked); put("regularAsked", p.regularAsked); put("changeAt", p.changeAt)
        put("reminderHour", p.reminderHour)
        put("reduceMotion", p.reduceMotion); put("plainHome", p.plainHome); put("widgetWords", p.widgetWords); put("language", p.language?.code); put("health", p.health)
        put("name", p.name); put("openWords", p.openWords)
        put("backupHeader", p.backupHeader); put("backupKey", p.backupKey); put("backupUri", p.backupUri)
        put("lastBackup", p.lastBackup); put("backupPending", p.backupPending); put("dayChances", p.dayChances); put("periodAhead", p.periodAhead)
    }

    private fun prefs(o: JsonObject): Prefs {
        fun flag(k: String) = o[k]?.jsonPrimitive?.booleanOrNull ?: false
        fun text(k: String) = o[k]?.jsonPrimitive?.contentOrNull
        return Prefs(
            flag("onboarded"), flag("lock"), flag("periodReminder"), flag("dailyReminder"),
            flag("kitReminder"), flag("usualReminder"), flag("kitAsked"), flag("regularAsked"), o["changeAt"]?.jsonPrimitive?.longOrNull ?: 0,
            o["reminderHour"]?.jsonPrimitive?.intOrNull ?: 20, flag("reduceMotion"), flag("plainHome"), flag("widgetWords"), Language.of(text("language")) ?: Language.Hindi.takeIf { flag("hindi") }, flag("health"),
            text("name").orEmpty(), flag("openWords"),
            text("backupHeader"), text("backupKey"), text("backupUri"),
            o["lastBackup"]?.jsonPrimitive?.longOrNull ?: 0, flag("backupPending"), flag("dayChances"),
            (o["periodAhead"]?.jsonPrimitive?.intOrNull ?: 1).coerceIn(HeadsUp.CHOICES),
        )
    }

    private companion object {
        const val ALIAS = "oryvi-record"
        const val MODE = "AES/GCM/NoPadding"
        const val NONCE = 12
    }
}
