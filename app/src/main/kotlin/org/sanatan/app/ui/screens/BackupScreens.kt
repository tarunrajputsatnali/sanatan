package org.sanatan.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material3.AlertDialog
import org.sanatan.app.ui.go
import org.sanatan.app.ui.Routes
import kotlinx.coroutines.delay
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.sanatan.app.data.backup.BackupError
import org.sanatan.app.data.backup.BackupState
import org.sanatan.app.ui.LocalFormat
import org.sanatan.app.ui.LocalSettings
import org.sanatan.app.ui.app
import org.sanatan.app.ui.back
import org.sanatan.app.ui.components.IconBadge
import org.sanatan.app.ui.components.Page
import org.sanatan.app.ui.components.PrimaryButton
import org.sanatan.app.ui.components.SCard
import org.sanatan.app.ui.components.SoftButton
import org.sanatan.app.ui.components.TopBar
import org.sanatan.app.ui.theme.Sanatan
import org.sanatan.app.ui.theme.softTopEdge
import org.sanatan.core.i18n.Lang
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val MIN_PASSWORD = 6

private sealed interface Ask {
    data object Replace : Ask
    data object Delete : Ask
    data object NewPassword : Ask
    data class Restore(val hasCycle: Boolean) : Ask
}

private tailrec fun Context.activity(): Activity? = this as? Activity ?: (this as? ContextWrapper)?.baseContext?.activity()

/** Settings > Backup: the optional Google sign-in, and backup to the user's own Drive. */
@Composable
fun BackupScreen(nav: NavController) {
    val a = app()
    val ctx = LocalContext.current
    val f = LocalFormat.current
    val s = LocalSettings.current
    val str = f.str
    val scope = rememberCoroutineScope()
    val state by a.backup.state.collectAsState(BackupState())
    // The cycle choice is offered only to someone who uses cycle tracking.
    val cycle by a.cycle.settings.collectAsState(null)
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var ask by remember { mutableStateOf<Ask?>(null) }

    // One action at a time; each ends in a line saying what happened.
    fun run(action: suspend (Activity) -> String?) {
        val activity = ctx.activity() ?: return
        if (busy) return
        busy = true
        message = null
        scope.launch {
            try {
                message = action(activity)?.let { it to false }
            } catch (e: CancellationException) {
                throw e
            } catch (e: BackupError) {
                android.util.Log.w("SanatanBackup", e.kind.name, e.cause)
                message = str.backupError(e.kind) to true
            } catch (e: Exception) {
                android.util.Log.w("SanatanBackup", "backup", e)
                message = str.backupError(BackupError.Kind.FAILED) to true
            } finally {
                busy = false
            }
        }
    }
    val signIn = { run { a.backup.signIn(it); null } }
    val backUp = { run { if (a.backup.backUpNow(it)) str.backedUp else null } }
    val askRestore = { run { ask = Ask.Restore(a.backup.remoteHasCycle(it)); null } }

    Page(Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize()) {
            TopBar(str.backup, onBack = { nav.back() })
            Column(Modifier.softTopEdge().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 14.dp).padding(bottom = 24.dp + org.sanatan.app.ui.LocalBarSpace.current)) {
                SCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.CloudUpload)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(str.backupTitle, style = MaterialTheme.typography.titleSmall)
                            state.email?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted) }
                        }
                        if (busy) CircularProgressIndicator(color = Sanatan.Blue600, strokeWidth = 3.dp, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    if (state.email == null) {
                        Text(str.backupIntro, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(str.backupOptional, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(12.dp))
                        PrimaryButton(str.signInGoogle, onClick = signIn, modifier = Modifier.fillMaxWidth(), enabled = !busy)
                    } else {
                        val last = if (state.lastBackup == 0L) str.noBackupYet else str.lastBackup(
                            f.digits(SimpleDateFormat(if (s.use24h) "d MMM yyyy, HH:mm" else "d MMM yyyy, h:mm a",
                                if (f.lang == Lang.HI) Locale.forLanguageTag("hi-IN") else Locale.ENGLISH).format(Date(state.lastBackup))))
                        Text(last, style = MaterialTheme.typography.bodyMedium)
                        if (state.needsSignIn) {
                            Spacer(Modifier.height(8.dp))
                            Text(str.signInNeeded, style = MaterialTheme.typography.bodyMedium, color = Sanatan.Sunday)
                            Spacer(Modifier.height(8.dp))
                            SoftButton(str.signInAgain, signIn, Modifier.fillMaxWidth(), enabled = !busy)
                        }
                        if (state.choose) {
                            Spacer(Modifier.height(8.dp))
                            Text(str.backupFound, style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(Modifier.height(12.dp))
                        if (state.choose) {
                            PrimaryButton(str.restore, onClick = askRestore, modifier = Modifier.fillMaxWidth(), enabled = !busy)
                            Spacer(Modifier.height(8.dp))
                            SoftButton(str.backupReplace, { ask = Ask.Replace }, Modifier.fillMaxWidth(), enabled = !busy)
                        } else {
                            PrimaryButton(str.backupNow, onClick = backUp, modifier = Modifier.fillMaxWidth(), enabled = !busy)
                            Spacer(Modifier.height(8.dp))
                            SoftButton(str.restore, askRestore, Modifier.fillMaxWidth(), enabled = !busy && state.lastBackup != 0L)
                        }
                        if (state.auto) {
                            Spacer(Modifier.height(8.dp))
                            Text(str.backupAuto, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
                        }
                    }
                    message?.let { (text, bad) ->
                        Spacer(Modifier.height(10.dp))
                        Text(text, style = MaterialTheme.typography.titleSmall, color = if (bad) Sanatan.Sunday else Sanatan.Blue700)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(str.backupPrivacy, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
                }
                if (state.email != null) {
                    if (state.includeCycle || cycle?.lastStart != null) {
                        Spacer(Modifier.height(12.dp))
                        SCard {
                            fun toggle(on: Boolean) {
                                if (on) ask = Ask.NewPassword else run { a.backup.excludeCycle(it); null }
                            }
                            Row(
                                Modifier.fillMaxWidth().toggleable(state.includeCycle, enabled = !busy && !state.choose, role = Role.Checkbox, onValueChange = ::toggle),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(state.includeCycle, onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = Sanatan.Blue600))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(str.backupCycle, style = MaterialTheme.typography.titleSmall)
                                    Text(str.backupCycleNote, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SoftButton(str.deleteBackup, { ask = Ask.Delete }, Modifier.weight(1f), tint = Sanatan.Sunday, enabled = !busy)
                        SoftButton(str.signOut, { run { a.backup.signOut(); null } }, Modifier.weight(1f), enabled = !busy)
                    }
                }
            }
        }
    }

    val close = { ask = null }
    when (val q = ask) {
        null -> {}
        Ask.Replace -> Confirm(str.backupReplaceTitle, str.backupReplaceNote, str.backupReplace, close) { close(); backUp() }
        Ask.Delete -> Confirm(str.deleteBackupTitle, str.deleteBackupNote, str.deleteBackup, close) {
            close(); run { a.backup.deleteBackup(it); str.backupDeleted }
        }
        Ask.NewPassword -> {
            var one by remember { mutableStateOf("") }
            var two by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = close,
                title = { Text(str.backupPasswordTitle) },
                text = {
                    Column {
                        Text(str.backupPasswordNote)
                        Spacer(Modifier.height(10.dp))
                        PasswordBox(str.password, one) { one = it }
                        PasswordBox(str.passwordAgain, two) { two = it }
                        if (two.length >= one.length && two.isNotEmpty() && one != two) Text(str.passwordMismatch, color = Sanatan.Sunday)
                    }
                },
                confirmButton = {
                    TextButton(enabled = one.length >= MIN_PASSWORD && one == two, onClick = {
                        close(); run { a.backup.includeCycle(it, one); null }
                    }) { Text(str.save) }
                },
                dismissButton = { TextButton(onClick = close) { Text(str.cancel) } },
                containerColor = Sanatan.Card,
            )
        }
        is Ask.Restore -> {
            var password by remember { mutableStateOf("") }
            fun restore(pw: String?) { close(); run { a.backup.restore(it, pw); str.restored } }
            AlertDialog(
                onDismissRequest = close,
                title = { Text(str.restoreTitle) },
                text = {
                    Column {
                        Text(str.restoreNote)
                        if (q.hasCycle) {
                            Spacer(Modifier.height(10.dp))
                            Text(str.restoreCycleNote)
                            PasswordBox(str.password, password) { password = it }
                            TextButton(onClick = { restore(null) }) { Text(str.restoreSkipCycle) }
                        }
                    }
                },
                confirmButton = {
                    TextButton(enabled = !q.hasCycle || password.isNotEmpty(), onClick = { restore(password.takeIf { q.hasCycle }) }) { Text(str.restore) }
                },
                dismissButton = { TextButton(onClick = close) { Text(str.cancel) } },
                containerColor = Sanatan.Card,
            )
        }
    }
}

@Composable
private fun Confirm(title: String, note: String, yes: String, onClose: () -> Unit, onYes: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = { Text(note) },
        confirmButton = { TextButton(onClick = onYes) { Text(yes, color = Sanatan.Sunday) } },
        dismissButton = { TextButton(onClick = onClose) { Text(LocalFormat.current.str.cancel) } },
        containerColor = Sanatan.Card,
    )
}

@Composable
private fun PasswordBox(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value, onChange, label = { Text(label) }, singleLine = true, visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
    )
}

/**
 * A gentle suggestion to sign in, at most once in seven days and never blocking: it can be swiped away,
 * put off, or turned off for good. See [org.sanatan.app.data.backup.BackupManager.takeSignInReminder].
 */
@Composable
fun SignInReminder(nav: NavController) {
    val a = app()
    val ctx = LocalContext.current
    val str = LocalFormat.current.str
    val scope = rememberCoroutineScope()
    var show by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val resumed = org.sanatan.app.ui.rememberResumeTick()
    LaunchedEffect(resumed) {
        delay(1500) // let the screen settle first
        if (a.backup.takeSignInReminder()) show = true
    }
    if (!show) return
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    fun close(then: () -> Unit = {}) { scope.launch { sheet.hide() }.invokeOnCompletion { show = false; then() } }
    ModalBottomSheet(onDismissRequest = { show = false }, sheetState = sheet, containerColor = Sanatan.GlassSheet) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IconBadge(Icons.Rounded.CloudUpload, size = 72.dp)
            Spacer(Modifier.height(14.dp))
            Text(str.remindTitle, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(str.remindBody, style = MaterialTheme.typography.bodyLarge, color = Sanatan.Muted, textAlign = TextAlign.Center)
            Spacer(Modifier.height(18.dp))
            error?.let {
                Text(it, style = MaterialTheme.typography.titleSmall, color = Sanatan.Sunday, textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
            }
            PrimaryButton(str.signInGoogle, modifier = Modifier.fillMaxWidth(), enabled = !busy, onClick = {
                val activity = ctx.activity() ?: return@PrimaryButton
                busy = true
                error = null
                scope.launch {
                    try {
                        a.backup.signIn(activity)
                        close { nav.go(Routes.BACKUP) } // shows the backup, or asks what to do with an existing one
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: BackupError) {
                        error = str.backupError(e.kind)
                    } catch (e: Exception) {
                        android.util.Log.w("SanatanBackup", "sign in", e)
                        error = str.backupError(BackupError.Kind.FAILED)
                    } finally {
                        busy = false
                    }
                }
            })
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = { close() }) { Text(str.notNow, style = MaterialTheme.typography.labelLarge) }
            Text(str.remindNote, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted, textAlign = TextAlign.Center)
            TextButton(onClick = { scope.launch { a.backup.neverRemindSignIn() }; close() }) {
                Text(str.dontAskAgain, style = MaterialTheme.typography.bodySmall, color = Sanatan.Muted)
            }
        }
    }
}
