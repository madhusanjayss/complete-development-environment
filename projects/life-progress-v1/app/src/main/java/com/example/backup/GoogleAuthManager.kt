package com.example.backup

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.BuildConfig
import com.example.data.SettingsDataStore
import com.example.model.DriveStorageLocation
import com.example.model.GoogleAccountInfo
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed interface GoogleAuthOutcome {
    data class Authorized(
        val accessToken: String,
        val account: GoogleAccountInfo
    ) : GoogleAuthOutcome

    data class ResolutionRequired(
        val pendingIntent: PendingIntent
    ) : GoogleAuthOutcome

    data class Error(
        val message: String,
        val isCancelled: Boolean = false,
        val isConfigurationMissing: Boolean = false,
        val isOffline: Boolean = false
    ) : GoogleAuthOutcome
}

/**
 * Production Google Identity & OAuth2 authorization manager for Android.
 *
 * Security & privacy guarantees:
 * - Uses Jetpack Credential Manager (`GetSignInWithGoogleOption` with `BuildConfig.GOOGLE_WEB_CLIENT_ID`
 *   when configured via AI Studio Secrets) for native Google account selection, followed by
 *   Google Play Services `Identity.getAuthorizationClient` with least-privilege Drive scopes:
 *   `drive.appdata` (private hidden app folder) by default, plus `drive.file` only if the user selects
 *   the visible `Life Progress Backups` folder.
 * - NEVER embeds or uses an OAuth `client_secret` (Android apps are public OAuth clients verified by
 *   package name + signing SHA-1 certificate fingerprint).
 * - NEVER stores access tokens or refresh tokens on disk. Short-lived access tokens are requested
 *   on-demand in memory when performing a Google Drive operation.
 * - Disconnect revokes the token best-effort, clears CredentialManager state, and clears account metadata
 *   while leaving all local Room data completely untouched.
 */
class GoogleAuthManager(
    private val context: Context,
    private val settingsDataStore: SettingsDataStore,
    private val httpClient: OkHttpClient = defaultAuthHttpClient()
) {
    private val authorizationClient = Identity.getAuthorizationClient(context)

    fun requiredScopes(location: DriveStorageLocation): List<Scope> {
        val scopes = mutableListOf(
            Scope(SCOPE_OPENID),
            Scope(SCOPE_EMAIL),
            Scope(SCOPE_PROFILE),
            Scope(SCOPE_DRIVE_APPDATA)
        )
        if (location == DriveStorageLocation.VISIBLE_BACKUP_FOLDER) {
            scopes += Scope(SCOPE_DRIVE_FILE)
        }
        return scopes
    }

    private fun configuredWebClientId(): String? {
        val raw = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        return if (raw.isNotEmpty() && raw != "YOUR_GOOGLE_WEB_CLIENT_ID" && raw.endsWith(".apps.googleusercontent.com")) {
            raw
        } else {
            null
        }
    }

    /**
     * Initiates interactive Google Sign-In & Drive authorization.
     * - If `forceAccountSelection` is true, clears CredentialManager state first so Google prompts the account picker.
     * - If `GOOGLE_WEB_CLIENT_ID` is configured in AI Studio Secrets and an Activity context is supplied,
     *   runs Credential Manager Sign-In with Google first to select the active account.
     * - Then invokes `Identity.getAuthorizationClient` to authorize Google Drive scopes.
     */
    suspend fun authorizeInteractive(
        storageLocation: DriveStorageLocation,
        activityContext: Context? = null,
        forceAccountSelection: Boolean = false
    ): GoogleAuthOutcome = withContext(Dispatchers.IO) {
        val playAvailability = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
        if (playAvailability != ConnectionResult.SUCCESS) {
            return@withContext GoogleAuthOutcome.Error(
                message = "Google Play Services is required to connect Google Drive on this device.",
                isConfigurationMissing = true
            )
        }

        val uiContext = activityContext ?: context
        if (forceAccountSelection) {
            runCatching {
                CredentialManager.create(uiContext).clearCredentialState(ClearCredentialStateRequest())
            }
        }

        // Optional Step 1: Native Google Account Picker via Jetpack Credential Manager (when Web Client ID is set in Secrets)
        val webClientId = configuredWebClientId()
        var pickedEmail: String? = null
        var pickedName: String? = null
        if (webClientId != null && activityContext != null) {
            val googleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val credRequest = GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build()
            try {
                val credResp = withContext(Dispatchers.Main) {
                    CredentialManager.create(activityContext).getCredential(activityContext, credRequest)
                }
                val cred = credResp.credential
                if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleId = GoogleIdTokenCredential.createFrom(cred.data)
                    pickedEmail = googleId.id.takeIf { it.isNotBlank() }
                    pickedName = googleId.displayName?.takeIf { it.isNotBlank() }
                }
            } catch (_: GetCredentialCancellationException) {
                return@withContext GoogleAuthOutcome.Error(
                    message = "Google sign-in was cancelled.",
                    isCancelled = true
                )
            } catch (_: GetCredentialException) {
                // Fall back seamlessly to AuthorizationClient which shows its own account/consent UI
            }
        }

        // Step 2: Request least-privilege Google Drive scopes via Play Services AuthorizationClient
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(requiredScopes(storageLocation))
            .build()

        return@withContext try {
            val result = authorizationClient.authorize(request).awaitResult()
            processAuthorizationResult(
                result = result,
                storageLocation = storageLocation,
                fallbackEmail = pickedEmail,
                fallbackDisplayName = pickedName
            )
        } catch (e: ApiException) {
            mapApiException(e)
        } catch (e: IOException) {
            GoogleAuthOutcome.Error(
                message = "Network unavailable. Check your internet connection and try again.",
                isOffline = true
            )
        } catch (e: Exception) {
            GoogleAuthOutcome.Error(
                message = e.message ?: "Unable to connect to Google Drive."
            )
        }
    }

    /**
     * Completes interactive Google Drive authorization after the Activity receives the consent result.
     */
    suspend fun handleAuthorizationIntentResult(
        resultData: Intent?,
        storageLocation: DriveStorageLocation
    ): GoogleAuthOutcome = withContext(Dispatchers.IO) {
        if (resultData == null) {
            return@withContext GoogleAuthOutcome.Error(
                message = "Google sign-in was cancelled.",
                isCancelled = true
            )
        }
        return@withContext try {
            val result = authorizationClient.getAuthorizationResultFromIntent(resultData)
            processAuthorizationResult(result, storageLocation)
        } catch (e: ApiException) {
            mapApiException(e)
        } catch (e: IOException) {
            GoogleAuthOutcome.Error(
                message = "Network unavailable while verifying your Google account.",
                isOffline = true
            )
        } catch (e: Exception) {
            GoogleAuthOutcome.Error(
                message = e.message ?: "Google Drive authorization could not be completed."
            )
        }
    }

    /**
     * Acquires a fresh short-lived OAuth2 access token in memory without UI prompts.
     * Used by manual sync, automatic background WorkManager backups, and Drive history queries.
     * Returns null if consent/re-authentication is required.
     */
    suspend fun acquireAccessTokenSilently(
        storageLocation: DriveStorageLocation
    ): Result<String> = withContext(Dispatchers.IO) {
        val playAvailability = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
        if (playAvailability != ConnectionResult.SUCCESS) {
            return@withContext Result.failure(
                IllegalStateException("Google Play Services is not available on this device.")
            )
        }
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(requiredScopes(storageLocation))
            .build()

        return@withContext try {
            val result = authorizationClient.authorize(request).awaitResult()
            if (result.hasResolution()) {
                settingsDataStore.setGoogleNeedsReauth(true)
                Result.failure(ReauthRequiredException("Google Drive authorization expired. Please reconnect your account."))
            } else {
                val token = result.accessToken
                if (token.isNullOrBlank()) {
                    settingsDataStore.setGoogleNeedsReauth(true)
                    Result.failure(ReauthRequiredException("Unable to obtain a Google Drive access token. Please reconnect."))
                } else {
                    settingsDataStore.setGoogleNeedsReauth(false)
                    Result.success(token)
                }
            }
        } catch (e: ApiException) {
            val mapped = mapApiException(e)
            if (!mapped.isOffline && !mapped.isConfigurationMissing) {
                settingsDataStore.setGoogleNeedsReauth(true)
            }
            Result.failure(IllegalStateException(mapped.message))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Disconnects the linked Google account without touching local Room data.
     * Revokes the short-lived access token best-effort and clears Jetpack CredentialManager state.
     */
    suspend fun disconnect() = withContext(Dispatchers.IO) {
        val currentAccount = settingsDataStore.googleAccountFlow.first()
        runCatching {
            val token = acquireAccessTokenSilently(currentAccount.storageLocation).getOrNull()
            if (!token.isNullOrBlank()) {
                val formBody = FormBody.Builder()
                    .add("token", token)
                    .build()
                val req = Request.Builder()
                    .url(GOOGLE_REVOKE_URL)
                    .post(formBody)
                    .build()
                httpClient.newCall(req).execute().close()
            }
        }
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
        settingsDataStore.clearGoogleAccount()
    }

    private suspend fun processAuthorizationResult(
        result: AuthorizationResult,
        storageLocation: DriveStorageLocation,
        fallbackEmail: String? = null,
        fallbackDisplayName: String? = null
    ): GoogleAuthOutcome {
        if (result.hasResolution()) {
            val pendingIntent = result.pendingIntent
            return if (pendingIntent != null) {
                GoogleAuthOutcome.ResolutionRequired(pendingIntent)
            } else {
                GoogleAuthOutcome.Error("Google authorization requires consent, but no consent prompt was returned.")
            }
        }

        val token = result.accessToken
        if (token.isNullOrBlank()) {
            return GoogleAuthOutcome.Error(
                "Google Drive access token was not granted. Please try connecting again."
            )
        }

        val existing = settingsDataStore.googleAccountFlow.first()
        val profile = fetchUserInfo(token)
        val resolvedEmail = profile?.email ?: fallbackEmail ?: existing.email ?: "Connected Google Account"
        val account = GoogleAccountInfo(
            isConnected = true,
            email = resolvedEmail,
            displayName = profile?.displayName ?: fallbackDisplayName ?: existing.displayName,
            subjectId = profile?.subjectId ?: existing.subjectId,
            connectedAtMillis = existing.connectedAtMillis ?: System.currentTimeMillis(),
            storageLocation = storageLocation,
            visibleFolderId = if (resolvedEmail == existing.email) existing.visibleFolderId else null,
            needsReauth = false
        )
        settingsDataStore.saveGoogleAccount(account)
        return GoogleAuthOutcome.Authorized(accessToken = token, account = account)
    }

    private data class GoogleProfileSnippet(
        val email: String?,
        val displayName: String?,
        val subjectId: String?
    )

    private fun fetchUserInfo(accessToken: String): GoogleProfileSnippet? {
        return runCatching {
            val request = Request.Builder()
                .url(GOOGLE_USERINFO_URL)
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val body = response.body?.string().orEmpty()
                val json = JSONObject(body)
                GoogleProfileSnippet(
                    email = json.optString("email").takeIf { it.isNotBlank() },
                    displayName = json.optString("name").takeIf { it.isNotBlank() },
                    subjectId = json.optString("sub").takeIf { it.isNotBlank() }
                )
            }
        }.getOrNull()
    }

    private fun mapApiException(e: ApiException): GoogleAuthOutcome.Error {
        return when (e.statusCode) {
            16, 12501 -> GoogleAuthOutcome.Error(
                message = "Google Drive sign-in was cancelled.",
                isCancelled = true
            )
            7 -> GoogleAuthOutcome.Error(
                message = "No internet connection. Please connect to the internet and try again.",
                isOffline = true
            )
            10 -> GoogleAuthOutcome.Error(
                message = "Google Drive OAuth client is not yet configured for this app's package name and signing SHA-1 in Google Cloud Console. See GOOGLE_DRIVE_SETUP.md to finish setup.",
                isConfigurationMissing = true
            )
            else -> GoogleAuthOutcome.Error(
                message = "Google authorization failed (code ${e.statusCode}). Verify your Google account and Google Cloud OAuth configuration."
            )
        }
    }

    companion object {
        const val SCOPE_OPENID = "openid"
        const val SCOPE_EMAIL = "email"
        const val SCOPE_PROFILE = "profile"
        const val SCOPE_DRIVE_APPDATA = "https://www.googleapis.com/auth/drive.appdata"
        const val SCOPE_DRIVE_FILE = "https://www.googleapis.com/auth/drive.file"

        private const val GOOGLE_USERINFO_URL = "https://www.googleapis.com/oauth2/v3/userinfo"
        private const val GOOGLE_REVOKE_URL = "https://oauth2.googleapis.com/revoke"

        fun defaultAuthHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }
}

class ReauthRequiredException(message: String) : Exception(message)

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { exc ->
        if (cont.isActive) cont.resumeWithException(exc)
    }
    addOnCanceledListener {
        if (cont.isActive) cont.cancel()
    }
}
