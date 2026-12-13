package org.sanatan.app.data.backup

import android.app.Activity
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.sanatan.app.SanatanApp
import org.sanatan.app.notify.AlarmRearm
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/** What the Backup page shows. */
data class BackupState(
    /** Null when signed out. */
    val email: String? = null,
    /** When this phone last saved a backup, or 0. */
    val lastBackup: Long = 0,
    /** A backup in Drive that this phone did not write: the user picks restore or replace before anything is saved. */
    val choose: Boolean = false,
    /** Automatic backup runs. Off until the first backup or restore, and after deleting the backup. */
    val auto: Boolean = false,
    val includeCycle: Boolean = false,
    /** The background backup needs the user to sign in again. */
    val needsSignIn: Boolean = false,
)

private val Context.backupStore by preferencesDataStore(name = "backup")

/** The weekly "sign in" suggestion. Kept apart from [backupStore], which signing out empties. */
private val Context.reminderPrefs by preferencesDataStore(name = "signin_reminder")

/**
 * Optional backup of the user's own data to their Google Drive. Nothing is sent until the user signs in,
 * and nothing is overwritten in Drive that this phone has not either written or been told to replace.
 */
class BackupManager(private val context: Context, var cloud: BackupCloud = GoogleCloud(context)) {
    private object K {
        val email = stringPreferencesKey("email")
        val lastBackup = longPreferencesKey("last_backup")
        /** Drive's modified time of the backup as this phone last saw it. */
        val remoteTime = stringPreferencesKey("remote_time")
        val choose = booleanPreferencesKey("choose")
        val auto = booleanPreferencesKey("auto")
        val includeCycle = booleanPreferencesKey("include_cycle")
        val salt = stringPreferencesKey("cycle_salt")
        val key = stringPreferencesKey("cycle_key")
        val iterations = longPreferencesKey("cycle_iterations")
        val needsSignIn = booleanPreferencesKey("needs_sign_in")
        /** Fingerprint of what was last saved, so an unchanged phone does not upload again. */
        val saved = stringPreferencesKey("saved_hash")
    }

    private val app get() = context.applicationContext as SanatanApp
    private val lock = Mutex()

    /** The stores in every backup. Cycle data is separate: only with consent, and locked. */
    private val stores: Map<String, DataStore<Preferences>>
        get() = mapOf("settings" to app.settings.raw, "events" to app.events.raw, "reminders" to app.reminders.raw, "alerts" to app.alerts.raw)

    val state: Flow<BackupState> = context.backupStore.data.map { p ->
        BackupState(
            email = p[K.email], lastBackup = p[K.lastBackup] ?: 0, choose = p[K.choose] ?: false, auto = p[K.auto] ?: false,
            includeCycle = p[K.includeCycle] ?: false, needsSignIn = p[K.needsSignIn] ?: false,
        )
    }

    suspend fun current() = state.first()

    private val lastAskedKey = longPreferencesKey("last_asked")
    private val neverKey = booleanPreferencesKey("never")

    /**
     * True when it is time to suggest signing in: signed out, sign-in set up in this build, and seven days
     * since the app was first seen or since it last asked. Saying true counts as having asked.
     */
    suspend fun takeSignInReminder(now: Long = System.currentTimeMillis()): Boolean {
        if (!cloud.configured || current().email != null) return false
        var due = false
        context.reminderPrefs.edit { p ->
            if (p[neverKey] == true) return@edit
            val last = p[lastAskedKey]
            // The first time (and after the clock was set back) only the seven days start.
            due = last != null && last <= now && now - last >= REMIND_EVERY
            if (due || last == null || last > now) p[lastAskedKey] = now
        }
        return due
    }

    suspend fun neverRemindSignIn() { context.reminderPrefs.edit { it[neverKey] = true } }

    /** For tests: as if the app had never asked. */
    suspend fun forgetSignInReminder() { context.reminderPrefs.edit { it.clear() } }

    /** Emits whenever anything that goes into a backup changes. */
    fun changes(): Flow<Unit> = combine((stores.values + app.cycle.raw).map { it.data }) { }

    suspend fun signIn(activity: Activity) = lock.withLock {
        val email = cloud.signIn(activity)
        val old = context.backupStore.data.first()
        if (old[K.email] != email) context.backupStore.edit { it.clear() }
        context.backupStore.edit { it[K.email] = email; it[K.needsSignIn] = false }
        val remote = cloud.find(email, activity)
        if (remote != null && remote.modifiedTime != old[K.remoteTime]) {
            context.backupStore.edit { it[K.choose] = true; it[K.auto] = false }
        } else {
            write(email, activity, remote)
        }
    }

    suspend fun signOut() = lock.withLock {
        WorkManager.getInstance(context).cancelUniqueWork(SOON)
        WorkManager.getInstance(context).cancelUniqueWork(DAILY)
        cloud.signOut()
        context.backupStore.edit { it.clear() }
    }

    /**
     * "Back up now", and "Replace it with this phone" when there was a choice to make. False when Drive
     * turned out to hold a backup this phone does not know: nothing is written and the choice is offered.
     */
    suspend fun backUpNow(activity: Activity?): Boolean = lock.withLock {
        val email = current().email ?: throw BackupError(BackupError.Kind.SIGN_IN_AGAIN)
        val remote = cloud.find(email, activity)
        val p = context.backupStore.data.first()
        if (p[K.choose] != true && remote != null && remote.modifiedTime != p[K.remoteTime]) {
            context.backupStore.edit { it[K.choose] = true; it[K.auto] = false }
            return@withLock false
        }
        write(email, activity, remote)
        true
    }

    /** Runs from WorkManager. Never shows anything, never replaces a backup this phone does not know. */
    suspend fun autoBackup() = lock.withLock {
        val p = context.backupStore.data.first()
        val email = p[K.email] ?: return@withLock
        if (p[K.auto] != true || p[K.choose] == true) return@withLock
        try {
            val remote = cloud.find(email, null)
            if (remote != null && remote.modifiedTime != p[K.remoteTime]) {
                // Another phone saved a newer backup: ask before replacing it.
                context.backupStore.edit { it[K.choose] = true; it[K.auto] = false }
                return@withLock
            }
            if (remote != null && p[K.saved] == fingerprint(snapshot())) return@withLock
            write(email, null, remote)
        } catch (e: BackupError) {
            if (e.kind == BackupError.Kind.SIGN_IN_AGAIN) context.backupStore.edit { it[K.needsSignIn] = true }
            throw e
        }
    }

    /** True when the backup holds cycle data, so restoring can ask for its password. */
    suspend fun remoteHasCycle(activity: Activity): Boolean = lock.withLock { read(activity).second.cycle != null }

    /**
     * Replaces this phone's data with the backup. [cyclePassword] null leaves the phone's cycle data as it is.
     * The whole file is read and checked before anything on the phone changes.
     */
    suspend fun restore(activity: Activity, cyclePassword: String?) = lock.withLock {
        val (remote, file) = read(activity)
        val opened = cyclePassword?.let { pw -> file.cycle?.let { BackupFormat.unlock(it, pw) } }
        for ((name, store) in stores) {
            val values = file.stores[name] ?: continue
            store.edit { BackupFormat.put(it, values) }
        }
        if (opened != null) app.cycle.raw.edit { BackupFormat.put(it, opened.first) }
        context.backupStore.edit { p ->
            if (opened != null) { p[K.includeCycle] = true; keep(p, opened.second) }
            // A locked cycle section this phone cannot open must not be dropped by the next automatic backup.
            val keepsBackup = file.cycle == null || opened != null
            p[K.choose] = !keepsBackup
            p[K.auto] = keepsBackup
            p[K.remoteTime] = remote.modifiedTime
            p[K.needsSignIn] = false
            p.remove(K.saved)
        }
        AlarmRearm.all(context, catchUp = false)
    }

    /** Includes cycle data from now on, locked with [password], and saves a backup at once if backups are running. */
    suspend fun includeCycle(activity: Activity, password: String) {
        val key = BackupFormat.newKey(password)
        context.backupStore.edit { it[K.includeCycle] = true; keep(it, key); it.remove(K.saved) }
        if (current().auto) backUpNow(activity)
    }

    /** Takes cycle data out again, from this phone's next backup, which is saved at once. */
    suspend fun excludeCycle(activity: Activity) {
        context.backupStore.edit { it[K.includeCycle] = false; it.remove(K.salt); it.remove(K.key); it.remove(K.saved) }
        if (current().auto) backUpNow(activity)
    }

    /** Removes the backup from Drive. Automatic backup stays off until "Back up now". */
    suspend fun deleteBackup(activity: Activity) = lock.withLock {
        val email = current().email ?: throw BackupError(BackupError.Kind.SIGN_IN_AGAIN)
        cloud.deleteAll(email, activity)
        context.backupStore.edit {
            it[K.auto] = false; it[K.choose] = false; it.remove(K.lastBackup); it.remove(K.remoteTime); it.remove(K.saved)
        }
    }

    private suspend fun read(activity: Activity): Pair<RemoteFile, BackupFile> {
        val email = current().email ?: throw BackupError(BackupError.Kind.SIGN_IN_AGAIN)
        val remote = cloud.find(email, activity) ?: throw BackupError(BackupError.Kind.NO_BACKUP)
        return remote to BackupFormat.decode(cloud.download(email, activity, remote.id))
    }

    private fun keep(p: androidx.datastore.preferences.core.MutablePreferences, key: CycleKey) {
        p[K.salt] = BackupFormat.b64(key.salt)
        p[K.key] = BackupFormat.b64(key.key)
        p[K.iterations] = key.iterations.toLong()
    }

    /** What would be saved right now, before any locking. */
    private suspend fun snapshot(): Pair<Map<String, Map<String, Saved>>, Map<String, Saved>?> {
        // The times the alarms last rang belong to this phone, and would make every app start look like a change.
        val plain = stores.mapValues { BackupFormat.values(it.value.data.first()) - PHONE_ONLY }
        val cycle = if (current().includeCycle) BackupFormat.values(app.cycle.raw.data.first()) else null
        return plain to cycle
    }

    private fun fingerprint(s: Any): String = BackupFormat.b64(MessageDigest.getInstance("SHA-256").digest(s.toString().toByteArray()))

    private suspend fun write(email: String, activity: Activity?, remote: RemoteFile?) {
        val data = snapshot()
        val p = context.backupStore.data.first()
        val locked = data.second?.let { values ->
            val salt = p[K.salt] ?: return@let null
            val key = p[K.key] ?: return@let null
            BackupFormat.lock(values, CycleKey(BackupFormat.bytes(salt), BackupFormat.bytes(key), (p[K.iterations] ?: 0).toInt()))
        }
        val now = System.currentTimeMillis()
        val text = BackupFormat.encode(BackupFile(BackupFormat.VERSION, now, data.first, locked))
        val written = cloud.upload(email, activity, remote?.id, text)
        context.backupStore.edit {
            it[K.lastBackup] = now; it[K.remoteTime] = written.modifiedTime; it[K.saved] = fingerprint(data)
            it[K.choose] = false; it[K.auto] = true; it[K.needsSignIn] = false
        }
        scheduleDaily()
    }

    private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    /** A backup shortly after a change, once the phone is online. Later changes push it back. */
    fun scheduleSoon() {
        WorkManager.getInstance(context).enqueueUniqueWork(
            SOON, ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<BackupWorker>().setConstraints(online).setInitialDelay(1, TimeUnit.MINUTES).build(),
        )
    }

    private fun scheduleDaily() {
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            DAILY, ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<BackupWorker>(1, TimeUnit.DAYS).setConstraints(online).build(),
        )
    }

    private companion object {
        val PHONE_ONLY = setOf("last_fired", "last_edited", "gender")
        const val SOON = "backup-soon"
        const val REMIND_EVERY = 7L * 24 * 60 * 60 * 1000
        const val DAILY = "backup-daily"
    }
}

class BackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        (applicationContext as SanatanApp).backup.autoBackup()
        Result.success()
    } catch (e: BackupError) {
        if (e.kind == BackupError.Kind.OFFLINE && runAttemptCount < 3) Result.retry() else Result.success()
    } catch (e: Exception) {
        android.util.Log.w("SanatanBackup", "automatic backup", e)
        Result.success()
    }
}
