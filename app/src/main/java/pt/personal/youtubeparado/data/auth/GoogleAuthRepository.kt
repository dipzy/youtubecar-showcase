package pt.personal.youtubeparado.data.auth

import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import pt.personal.youtubeparado.BuildConfig
import pt.personal.youtubeparado.data.prefs.PlaybackPrefs

@Singleton
class GoogleAuthRepository
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val prefs: PlaybackPrefs,
) {
    private val youtubeScope = Scope("https://www.googleapis.com/auth/youtube.readonly")
    private val scopeString = "oauth2:https://www.googleapis.com/auth/youtube.readonly"

    fun isOAuthConfigured(): Boolean = BuildConfig.GOOGLE_OAUTH_CLIENT_ID.isNotBlank()

    fun signInIntent(): Intent? {
        val clientId = BuildConfig.GOOGLE_OAUTH_CLIENT_ID
        if (clientId.isBlank()) return null
        val options =
            GoogleSignInOptions
                .Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .requestScopes(youtubeScope)
                .requestIdToken(clientId)
                .build()
        return GoogleSignIn.getClient(context, options).signInIntent
    }

    suspend fun signOut() {
        val client = GoogleSignIn.getLastSignedInAccount(context)
        if (client != null) {
            GoogleSignIn.getClient(context, googleOptions()).signOut().await()
        }
        prefs.setOAuthToken(null)
    }

    suspend fun handleSignInResult(data: Intent?): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val account = GoogleSignIn.getSignedInAccountFromIntent(data).await()
                val androidAccount = account.account ?: error("Conta Google inválida")
                val token = GoogleAuthUtil.getToken(context, androidAccount, scopeString)
                prefs.setOAuthToken(token)
                token
            }
        }

    fun observeSignedIn(): Flow<String?> = prefs.oauthAccessToken

    private fun googleOptions(): GoogleSignInOptions {
        val clientId = BuildConfig.GOOGLE_OAUTH_CLIENT_ID
        return GoogleSignInOptions
            .Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(clientId.ifBlank { "x" })
            .build()
    }
}