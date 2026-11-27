package pt.personal.youtubeparado.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.playbackDataStore: DataStore<Preferences> by preferencesDataStore("playback")

@Singleton
class PlaybackPrefs
@Inject
constructor(
    @ApplicationContext context: Context,
) {
    private val store = context.playbackDataStore

    val currentIndex: Flow<Int> =
        store.data.map { it[CURRENT_INDEX] ?: 0 }

    val isPlaying: Flow<Boolean> =
        store.data.map { it[IS_PLAYING] ?: false }

    val volumePercent: Flow<Int> =
        store.data.map { it[VOLUME_PERCENT] ?: DEFAULT_VOLUME }

    val oauthAccessToken: Flow<String?> =
        store.data.map { it[OAUTH_TOKEN] }

    val onboardingComplete: Flow<Boolean> =
        store.data.map { it[ONBOARDING_DONE] ?: false }

    suspend fun setCurrentIndex(index: Int) {
        store.edit { it[CURRENT_INDEX] = index }
    }

    suspend fun setPlaying(playing: Boolean) {
        store.edit { it[IS_PLAYING] = playing }
    }

    suspend fun setOAuthToken(token: String?) {
        store.edit {
            if (token.isNullOrBlank()) it.remove(OAUTH_TOKEN) else it[OAUTH_TOKEN] = token
        }
    }

    suspend fun setOnboardingComplete(complete: Boolean) {
        store.edit { it[ONBOARDING_DONE] = complete }
    }

    suspend fun setVolumePercent(percent: Int) {
        store.edit { it[VOLUME_PERCENT] = percent.coerceIn(0, 100) }
    }

    private companion object {
        const val DEFAULT_VOLUME = 100
        val CURRENT_INDEX = intPreferencesKey("current_index")
        val IS_PLAYING = booleanPreferencesKey("is_playing")
        val OAUTH_TOKEN = stringPreferencesKey("oauth_token")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val VOLUME_PERCENT = intPreferencesKey("volume_percent")
    }
}