package org.sanatan.app.data.backup

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Why a backup action did not work; each has its own friendly message on screen. */
class BackupError(val kind: Kind, cause: Throwable? = null) : Exception(kind.name, cause) {
    enum class Kind { NOT_CONFIGURED, CANCELLED, NO_ACCOUNT, OFFLINE, SIGN_IN_AGAIN, NO_BACKUP, BAD_FILE, NEWER_APP, WRONG_PASSWORD, FAILED }
}

/** One saved preference with its type, so it comes back exactly as it was. */
@Serializable
data class Saved(val t: String, val v: String = "", val set: List<String>? = null)

/** The cycle data, locked with the user's backup password (AES-256-GCM, key from PBKDF2). */
@Serializable
data class Locked(val salt: String, val iv: String, val data: String, val iterations: Int)

@Serializable
data class BackupFile(
    val version: Int,
    val createdAt: Long,
    /** Store name ("events", "settings" ...) to its preferences. Never holds cycle data. */
    val stores: Map<String, Map<String, Saved>>,
    /** Present only when the user chose to include cycle data. */
    val cycle: Locked? = null,
)

/** A key made from the backup password. Kept on the phone so automatic backup does not ask every time. */
class CycleKey(val salt: ByteArray, val key: ByteArray, val iterations: Int)

object BackupFormat {
    const val VERSION = 1
    const val ITERATIONS = 210_000
    private val json = Json { ignoreUnknownKeys = true }

    fun values(p: Preferences): Map<String, Saved> = p.asMap().entries.mapNotNull { (k, v) ->
        val saved = when (v) {
            is String -> Saved("s", v)
            is Boolean -> Saved("b", v.toString())
            is Int -> Saved("i", v.toString())
            is Long -> Saved("l", v.toString())
            is Float -> Saved("f", v.toString())
            is Double -> Saved("d", v.toString())
            is Set<*> -> Saved("set", set = v.map { it.toString() })
            else -> null
        }
        saved?.let { k.name to it }
    }.sortedBy { it.first }.toMap()

    /** Replaces everything in [into] with [values]. */
    fun put(into: MutablePreferences, values: Map<String, Saved>) {
        into.clear()
        for ((name, s) in values) when (s.t) {
            "s" -> into[stringPreferencesKey(name)] = s.v
            "b" -> into[booleanPreferencesKey(name)] = s.v.toBoolean()
            "i" -> s.v.toIntOrNull()?.let { into[intPreferencesKey(name)] = it }
            "l" -> s.v.toLongOrNull()?.let { into[longPreferencesKey(name)] = it }
            "f" -> s.v.toFloatOrNull()?.let { into[floatPreferencesKey(name)] = it }
            "d" -> s.v.toDoubleOrNull()?.let { into[doublePreferencesKey(name)] = it }
            "set" -> into[stringSetPreferencesKey(name)] = s.set.orEmpty().toSet()
        }
    }

    fun encode(file: BackupFile): String = json.encodeToString(file)

    fun decode(text: String): BackupFile {
        val file = runCatching { json.decodeFromString<BackupFile>(text) }.getOrElse { throw BackupError(BackupError.Kind.BAD_FILE, it) }
        if (file.version > VERSION) throw BackupError(BackupError.Kind.NEWER_APP)
        return file
    }

    fun newKey(password: String, iterations: Int = ITERATIONS): CycleKey {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return CycleKey(salt, derive(password, salt, iterations), iterations)
    }

    private fun derive(password: String, salt: ByteArray, iterations: Int): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(password.toCharArray(), salt, iterations, 256)).encoded

    fun lock(values: Map<String, Saved>, key: CycleKey): Locked {
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key.key, "AES"), GCMParameterSpec(128, iv))
        val data = cipher.doFinal(json.encodeToString(values).toByteArray())
        return Locked(b64(key.salt), b64(iv), b64(data), key.iterations)
    }

    /** The cycle data and the key that opened it (kept for later backups). */
    fun unlock(locked: Locked, password: String): Pair<Map<String, Saved>, CycleKey> {
        try {
            // An unreasonable count in a damaged file would freeze the phone.
            require(locked.iterations in 1..2_000_000)
            val salt = bytes(locked.salt)
            val key = derive(password, salt, locked.iterations)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, bytes(locked.iv)))
            val values = json.decodeFromString<Map<String, Saved>>(String(cipher.doFinal(bytes(locked.data))))
            return values to CycleKey(salt, key, locked.iterations)
        } catch (e: AEADBadTagException) {
            throw BackupError(BackupError.Kind.WRONG_PASSWORD, e)
        } catch (e: Exception) {
            throw BackupError(BackupError.Kind.BAD_FILE, e)
        }
    }

    fun b64(b: ByteArray): String = Base64.getEncoder().encodeToString(b)
    fun bytes(s: String): ByteArray = Base64.getDecoder().decode(s)
}
