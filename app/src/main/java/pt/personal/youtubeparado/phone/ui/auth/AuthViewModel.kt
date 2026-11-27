package pt.personal.youtubeparado.phone.ui.auth

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pt.personal.youtubeparado.data.auth.GoogleAuthRepository

@HiltViewModel
class AuthViewModel
@Inject
constructor(
    private val auth: GoogleAuthRepository,
) : ViewModel() {
    val signedIn: StateFlow<Boolean> =
        auth
            .observeSignedIn()
            .map { !it.isNullOrBlank() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val oauthConfigured: Boolean = auth.isOAuthConfigured()

    private val _signInError = MutableStateFlow<String?>(null)
    val signInError: StateFlow<String?> = _signInError.asStateFlow()

    fun signInIntent(): Intent? {
        if (!oauthConfigured) {
            _signInError.value = "OAuth não configurado neste APK."
            return null
        }
        return auth.signInIntent()
    }

    fun onSignInResult(data: Intent?) {
        viewModelScope.launch {
            auth
                .handleSignInResult(data)
                .onSuccess { _signInError.value = null }
                .onFailure { _signInError.value = it.message ?: "Falha ao iniciar sessão." }
        }
    }

    fun launchSignIn(onIntent: (Intent) -> Unit) {
        val intent = signInIntent()
        if (intent != null) {
            onIntent(intent)
        }
    }

    fun signOut() {
        viewModelScope.launch { auth.signOut() }
    }
}