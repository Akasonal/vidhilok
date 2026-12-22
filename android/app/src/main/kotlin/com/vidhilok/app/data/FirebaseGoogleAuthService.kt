package com.vidhilok.app.data

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.vidhilok.feature.onboarding.AuthService
import com.vidhilok.feature.onboarding.SignInResult
import kotlinx.coroutines.tasks.await
import java.io.IOException

/**
 * "Continue with Google":
 *  1. Android's Credential Manager shows the Google account picker and returns a Google ID token.
 *  2. Firebase Auth exchanges it for a Firebase session (kept signed in on this phone).
 *  3. Our server receives the Firebase ID token on each request and verifies it.
 */
class FirebaseGoogleAuthService(private val appContext: Context) : AuthService {

    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()
    private val credentialManager by lazy { CredentialManager.create(appContext) }

    override val isSignedIn: Boolean get() = auth.currentUser != null
    override val displayName: String? get() = auth.currentUser?.displayName
    override val email: String? get() = auth.currentUser?.email

    override suspend fun signInWithGoogle(activityContext: Context): SignInResult {
        val webClientId = webClientId() ?: return SignInResult.NotConfigured
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(webClientId).build())
            .build()
        return try {
            val credential = credentialManager.getCredential(activityContext, request).credential
            if (credential !is CustomCredential ||
                credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                return SignInResult.Failed("unexpected credential type")
            }
            val google = GoogleIdTokenCredential.createFrom(credential.data)
            auth.signInWithCredential(GoogleAuthProvider.getCredential(google.idToken, null)).await()
            SignInResult.Success
        } catch (e: GetCredentialCancellationException) {
            SignInResult.Cancelled
        } catch (e: NoCredentialException) {
            SignInResult.NoGoogleAccount
        } catch (e: GetCredentialException) {
            Log.w(TAG, "credential error: ${e.type}")
            SignInResult.Failed(e.type)
        } catch (e: FirebaseNetworkException) {
            SignInResult.NoNetwork
        } catch (e: IOException) {
            SignInResult.NoNetwork
        } catch (e: Exception) {
            Log.w(TAG, "sign-in failed", e)
            SignInResult.Failed(e.javaClass.simpleName)
        }
    }

    override suspend fun idToken(forceRefresh: Boolean): String? =
        auth.currentUser?.getIdToken(forceRefresh)?.await()?.token

    override suspend fun signOut() {
        auth.signOut()
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.w(TAG, "could not clear credential state", e)
        }
    }

    /**
     * The OAuth "web client id" is generated from google-services.json by the Google Services plugin.
     * Looked up by name so the app still builds before Google sign-in is configured in Firebase.
     */
    @SuppressLint("DiscouragedApi")
    private fun webClientId(): String? {
        val id = appContext.resources.getIdentifier("default_web_client_id", "string", appContext.packageName)
        return if (id == 0) null else appContext.getString(id).takeIf { it.isNotBlank() }
    }

    private companion object {
        const val TAG = "VidhilokAuth"
    }
}
