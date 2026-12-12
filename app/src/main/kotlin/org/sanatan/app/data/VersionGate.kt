package org.sanatan.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.sanatan.app.APP_DOWNLOAD_URL
import org.sanatan.app.VERSION_CONFIG_URL
import java.net.HttpURLConnection
import java.net.URL

/** The remote file. Unknown keys are ignored, so it can grow later. */
@Serializable
data class RemoteConfig(
    /** Installed versionCode below this must update before using the app. */
    val minSupportedVersionCode: Int = 0,
    /** Newest versionCode (reserved for a gentle "update available" prompt later). */
    val latestVersionCode: Int = 0,
    val updateUrl: String = "",
    val message: String = "",
    val messageHi: String = "",
)

data class UpdateState(val required: Boolean = false, val url: String = APP_DOWNLOAD_URL, val message: String = "", val messageHi: String = "")

/**
 * Minimum-supported-version gate. Offline first and fail open: with no network, a bad response or no
 * cached value, the app works. Only a value that was fetched and parsed successfully can block, and
 * the last good value is cached, so it keeps applying offline.
 */
object VersionGate {
    private const val PREFS = "version_gate"
    private const val KEY_CONFIG = "config"
    private const val KEY_CHECKED = "checked_at"
    private const val MIN_INTERVAL_MS = 15 * 60 * 1000L
    private val json = Json { ignoreUnknownKeys = true }

    private var installed = Int.MAX_VALUE // unknown until init: never blocks
    private val _state = MutableStateFlow(UpdateState())
    val state: StateFlow<UpdateState> = _state

    /** Applies the cached config, so a known-too-old install is blocked even before the network answers. */
    fun init(context: Context) {
        installed = runCatching {
            androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(context.packageManager.getPackageInfo(context.packageName, 0)).toInt()
        }.getOrDefault(Int.MAX_VALUE)
        val cached = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_CONFIG, null) ?: return
        parse(cached)?.let { apply(it) }
    }

    /** Checks the remote file at most every 15 minutes (always while blocked). Never throws. */
    suspend fun refresh(context: Context, force: Boolean = false) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (!force && !_state.value.required && now - prefs.getLong(KEY_CHECKED, 0L) < MIN_INTERVAL_MS) return
        val body = withContext(Dispatchers.IO) { fetch() } ?: return
        val cfg = parse(body) ?: return
        prefs.edit().putString(KEY_CONFIG, body).putLong(KEY_CHECKED, now).apply()
        apply(cfg)
    }

    internal fun parse(text: String): RemoteConfig? {
        val cfg = runCatching { json.decodeFromString(RemoteConfig.serializer(), text) }.getOrNull() ?: return null
        if (cfg.minSupportedVersionCode !in 0..10_000_000) return null
        return cfg
    }

    private fun apply(cfg: RemoteConfig) {
        _state.value = UpdateState(
            required = installed < cfg.minSupportedVersionCode,
            url = cfg.updateUrl.takeIf { it.startsWith("https://") } ?: APP_DOWNLOAD_URL,
            message = cfg.message.take(300),
            messageHi = cfg.messageHi.take(300),
        )
    }

    private fun fetch(): String? = runCatching {
        val c = URL(VERSION_CONFIG_URL).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 5000
            c.readTimeout = 5000
            c.requestMethod = "GET"
            if (c.responseCode != 200) return@runCatching null
            c.inputStream.bufferedReader().use { it.readText() }.take(16 * 1024)
        } finally {
            c.disconnect()
        }
    }.getOrNull()
}
