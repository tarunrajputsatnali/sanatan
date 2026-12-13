package org.sanatan.app.data.backup

import android.accounts.Account
import android.app.Activity
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.sanatan.app.BuildConfig
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Everything that leaves the phone, so tests can stand in a pretend account and Drive. */
interface BackupCloud {
    /** False until a Google OAuth client ID is built into the app. */
    val configured: Boolean
    /** Shows Google's sign-in and permission screens; returns the account's email. */
    suspend fun signIn(activity: Activity): String
    suspend fun signOut()
    /** [activity] is null in the background: then nothing is shown, and a needed screen becomes SIGN_IN_AGAIN. */
    suspend fun find(email: String, activity: Activity?): RemoteFile?
    suspend fun download(email: String, activity: Activity?, id: String): String
    suspend fun upload(email: String, activity: Activity?, id: String?, content: String): RemoteFile
    suspend fun deleteAll(email: String, activity: Activity?)
}

/**
 * Sign-in with Android's Credential Manager, then permission for the app's hidden Drive folder only
 * (drive.appdata) with Google Identity Services.
 */
class GoogleCloud(private val context: Context) : BackupCloud {
    override val configured get() = BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()

    override suspend fun signIn(activity: Activity): String {
        if (!configured) throw BackupError(BackupError.Kind.NOT_CONFIGURED)
        val email = try {
            val option = GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID).build()
            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
            val credential = CredentialManager.create(activity).getCredential(activity, request).credential
            if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                throw BackupError(BackupError.Kind.FAILED)
            }
            GoogleIdTokenCredential.createFrom(credential.data).id
        } catch (e: GetCredentialCancellationException) {
            throw BackupError(BackupError.Kind.CANCELLED, e)
        } catch (e: NoCredentialException) {
            throw BackupError(BackupError.Kind.NO_ACCOUNT, e)
        } catch (e: BackupError) {
            throw e
        } catch (e: Exception) {
            throw BackupError(BackupError.Kind.FAILED, e)
        }
        token(email, activity) // asks for the Drive permission now, while the user is here
        return email
    }

    override suspend fun signOut() {
        runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
    }

    override suspend fun find(email: String, activity: Activity?) = drive(email, activity) { it.find() }
    override suspend fun download(email: String, activity: Activity?, id: String) = drive(email, activity) { it.download(id) }
    override suspend fun upload(email: String, activity: Activity?, id: String?, content: String) =
        drive(email, activity) { it.upload(id, content) }

    override suspend fun deleteAll(email: String, activity: Activity?) = drive(email, activity) { it.deleteAll() }

    private suspend fun <T> drive(email: String, activity: Activity?, call: suspend (DriveClient) -> T): T {
        if (!configured) throw BackupError(BackupError.Kind.NOT_CONFIGURED)
        val first = token(email, activity)
        return try {
            call(DriveClient(first))
        } catch (e: BackupError) {
            if (e.kind != BackupError.Kind.SIGN_IN_AGAIN) throw e
            // An expired token is dropped and fetched once more.
            withContext(Dispatchers.IO) { runCatching { GoogleAuthUtil.clearToken(context, first) } }
            call(DriveClient(token(email, activity)))
        }
    }

    private suspend fun token(email: String, activity: Activity?): String {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(APPDATA)))
            .setAccount(Account(email, "com.google"))
            .build()
        val client = Identity.getAuthorizationClient(activity ?: context)
        var result: AuthorizationResult = try {
            client.authorize(request).await()
        } catch (e: ApiException) {
            throw explain(e)
        }
        if (result.hasResolution()) {
            val pending = result.pendingIntent
            val screen = activity as? ComponentActivity
            if (screen == null || pending == null) throw BackupError(BackupError.Kind.SIGN_IN_AGAIN)
            val data = consent(screen, IntentSenderRequest.Builder(pending.intentSender).build())
            result = try {
                client.getAuthorizationResultFromIntent(data)
            } catch (e: ApiException) {
                throw explain(e)
            }
        }
        return result.accessToken ?: throw BackupError(BackupError.Kind.SIGN_IN_AGAIN)
    }

    private fun explain(e: ApiException) = BackupError(
        when (e.statusCode) {
            CommonStatusCodes.NETWORK_ERROR -> BackupError.Kind.OFFLINE
            CommonStatusCodes.CANCELED -> BackupError.Kind.CANCELLED
            // The OAuth client in Google Cloud does not match this build (package name or signing key).
            CommonStatusCodes.DEVELOPER_ERROR -> BackupError.Kind.NOT_CONFIGURED
            CommonStatusCodes.SIGN_IN_REQUIRED -> BackupError.Kind.SIGN_IN_AGAIN
            else -> BackupError.Kind.FAILED
        }, e,
    )

    private suspend fun consent(activity: ComponentActivity, request: IntentSenderRequest) =
        suspendCancellableCoroutine { cont ->
            var launcher: androidx.activity.result.ActivityResultLauncher<IntentSenderRequest>? = null
            launcher = activity.activityResultRegistry.register(
                "drive-consent-${System.nanoTime()}", ActivityResultContracts.StartIntentSenderForResult(),
            ) { r ->
                launcher?.unregister()
                if (r.resultCode == Activity.RESULT_OK) cont.resume(r.data)
                else cont.resumeWithException(BackupError(BackupError.Kind.CANCELLED))
            }
            cont.invokeOnCancellation { launcher.unregister() }
            launcher.launch(request)
        }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { cont.resume(it) }
        addOnFailureListener { cont.resumeWithException(it) }
        addOnCanceledListener { cont.cancel() }
    }

    private companion object {
        const val APPDATA = "https://www.googleapis.com/auth/drive.appdata"
    }
}
