package space.oryvi.core

import kotlinx.serialization.json.*
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypted backup file.
 *
 *   ORYVI1 \n  header JSON \n  12-byte nonce + AES-256-GCM ciphertext
 *
 * A random data key encrypts the record. The header holds that key twice: once locked with the
 * passphrase and once with the recovery key. Passphrases can be guessed, so that one is slowed down on
 * purpose. The recovery key is 160 random bits and needs no slowing. The header is authenticated along with the record.
 */
class BackupKeys(val header: String, val dataKey: ByteArray)

class NewBackup(val keys: BackupKeys, val recoveryKey: String)

class WrongSecret : Exception("That passphrase or recovery key doesn't open this backup")
class BadBackup(message: String) : Exception(message)

object Backup {
    private const val MAGIC = "ORYVI1"
    const val ITERATIONS = 600_000
    private const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ" // no I, L, O or U
    private val random = SecureRandom()

    fun create(passphrase: String, iterations: Int = ITERATIONS): NewBackup {
        val dataKey = bytes(32)
        val recovery = recoveryKey()
        val header = buildJsonObject {
            put("kdf", "PBKDF2-HMAC-SHA256")
            put("iterations", iterations)
            put("passphrase", slot(passphrase.normalised(), dataKey, iterations))
            put("recovery", slot(recovery.filter { it != '-' }, dataKey, 1))
        }.toString()
        return NewBackup(BackupKeys(header, dataKey), recovery)
    }

    fun seal(data: OryviData, keys: BackupKeys): ByteArray {
        val head = "$MAGIC\n${keys.header}\n".toByteArray()
        return head + encrypt(keys.dataKey, Codec.encode(data).toString().toByteArray(), head)
    }

    /** [secret] may be the passphrase or the recovery key. */
    fun open(file: ByteArray, secret: String): OryviData {
        val nl = '\n'.code.toByte()
        val first = file.indexOf(nl)
        if (first != MAGIC.length || String(file, 0, first) != MAGIC) throw BadBackup("This isn't an Oryvi backup file")
        val second = (first + 1 until file.size).firstOrNull { file[it] == nl } ?: throw BadBackup("This backup file is incomplete")
        val header = try {
            Json.parseToJsonElement(String(file, first + 1, second - first - 1)).jsonObject
        } catch (e: Exception) { throw BadBackup("This backup file is damaged") }

        val dataKey = try {
            val iterations = header.getValue("iterations").jsonPrimitive.int
            // The file is untrusted: refuse settings that would hang the phone.
            if (iterations !in 1..5_000_000) throw BadBackup("This backup file is damaged")
            // The recovery key is quick to check, so try it first.
            unlock(header.getValue("recovery").jsonObject, secret.asRecovery(), iterations)
                ?: unlock(header.getValue("passphrase").jsonObject, secret.normalised(), iterations)
        } catch (e: BadBackup) { throw e } catch (e: Exception) { throw BadBackup("This backup file is damaged") }
            ?: throw WrongSecret()

        val head = file.copyOfRange(0, second + 1)
        val body = file.copyOfRange(second + 1, file.size)
        return try {
            Codec.decode(Json.parseToJsonElement(String(decrypt(dataKey, body, head))).jsonObject)
        } catch (e: Exception) { throw BadBackup("This backup file is damaged or was changed") }
    }

    private fun recoveryKey(): String =
        (1..32).map { ALPHABET[random.nextInt(32)] }.chunked(4).joinToString("-") { it.joinToString("") }

    private fun String.normalised() = java.text.Normalizer.normalize(this, java.text.Normalizer.Form.NFKC)

    /** Forgives lower case, spaces, and the letters people misread. */
    private fun String.asRecovery() = uppercase().filter { it.isLetterOrDigit() }
        .replace('O', '0').replace('I', '1').replace('L', '1')

    private fun slot(secret: String, dataKey: ByteArray, iterations: Int): JsonObject {
        val salt = bytes(16)
        return buildJsonObject {
            put("salt", b64(salt))
            put("iterations", iterations)
            put("key", b64(encrypt(derive(secret, salt, iterations), dataKey, salt)))
        }
    }

    private fun unlock(slot: JsonObject, secret: String, standard: Int): ByteArray? {
        if (secret.isEmpty()) return null
        val iterations = slot["iterations"]?.jsonPrimitive?.int ?: standard
        if (iterations !in 1..5_000_000) throw BadBackup("This backup file is damaged")
        val salt = Base64.getDecoder().decode(slot.getValue("salt").jsonPrimitive.content)
        val locked = Base64.getDecoder().decode(slot.getValue("key").jsonPrimitive.content)
        return try { decrypt(derive(secret, salt, iterations), locked, salt) } catch (e: GeneralSecurityException) { null }
    }

    private fun derive(secret: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(secret.toCharArray(), salt, iterations, 256)
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded } finally { spec.clearPassword() }
    }

    private fun encrypt(key: ByteArray, plain: ByteArray, aad: ByteArray): ByteArray {
        val nonce = bytes(12)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
        c.updateAAD(aad)
        return nonce + c.doFinal(plain)
    }

    private fun decrypt(key: ByteArray, sealed: ByteArray, aad: ByteArray): ByteArray {
        if (sealed.size < 28) throw GeneralSecurityException("too short")
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, sealed, 0, 12))
        c.updateAAD(aad)
        return c.doFinal(sealed, 12, sealed.size - 12)
    }

    private fun bytes(n: Int) = ByteArray(n).also(random::nextBytes)
    private fun b64(b: ByteArray) = Base64.getEncoder().encodeToString(b)
}
