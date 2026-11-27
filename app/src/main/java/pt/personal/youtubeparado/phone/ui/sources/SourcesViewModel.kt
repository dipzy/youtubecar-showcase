package pt.personal.youtubeparado.phone.ui.sources

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pt.personal.youtubeparado.data.repository.SavedMediaRepository
import pt.personal.youtubeparado.data.repository.VideoMetadataRepository
import pt.personal.youtubeparado.domain.model.MediaSource
import pt.personal.youtubeparado.domain.model.VideoItem
import pt.personal.youtubeparado.domain.playback.PlaybackCoordinator
import pt.personal.youtubeparado.media.MediaLinks

@HiltViewModel
class SourcesViewModel
@Inject
constructor(
    @ApplicationContext private val appContext: Context,
    private val repository: SavedMediaRepository,
    private val coordinator: PlaybackCoordinator,
    private val metadata: VideoMetadataRepository,
) : ViewModel() {
    val saved: StateFlow<List<VideoItem>> =
        repository.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    fun clearMessage() {
        _message.value = null
    }

    /**
     * Ligação colada: YouTube vai direto para a fila; Twitch e streams ficam guardados em "Canais e streams"
     * (e vão para a fila se [sendToCar]). Devolve true se a ligação foi aceite.
     */
    fun addLink(
        raw: String,
        title: String,
        sendToCar: Boolean,
    ): Boolean {
        val parsed = MediaLinks.parse(raw, title.trim().ifBlank { null })
        if (parsed == null) {
            _message.value = "Ligação não reconhecida. Usa um link http(s), Twitch ou YouTube."
            return false
        }
        viewModelScope.launch {
            if (parsed.source == MediaSource.YOUTUBE) {
                val item = metadata.enrich(parsed).getOrElse { parsed }
                coordinator.addToCarQueue(item)
                _message.value = "«${item.title.take(40)}» na fila do carro."
                return@launch
            }
            repository.save(listOf(parsed))
            if (sendToCar) {
                coordinator.playNow(parsed)
                _message.value = "«${parsed.title.take(40)}» guardado e a tocar."
            } else {
                _message.value = "«${parsed.title.take(40)}» guardado em ${parsed.source.label}."
            }
        }
        return true
    }

    fun addTwitchChannel(channel: String) {
        val name = channel.trim().removePrefix("@")
        if (!Regex("^[A-Za-z0-9_]{3,25}$").matches(name)) {
            _message.value = "Nome de canal Twitch inválido."
            return
        }
        viewModelScope.launch {
            val item = MediaLinks.twitch(name)
            repository.save(listOf(item))
            _message.value = "Canal ${item.title} guardado."
        }
    }

    fun importM3u(url: String) {
        if (!url.trim().startsWith("http", ignoreCase = true)) {
            _message.value = "Cola o URL da lista (http…/lista.m3u)."
            return
        }
        viewModelScope.launch {
            _busy.value = true
            repository
                .importM3u(url)
                .onSuccess { _message.value = "$it canais importados para «Canais e streams»." }
                .onFailure { _message.value = it.message ?: "Não foi possível importar a lista." }
            _busy.value = false
        }
    }

    /** Vídeos escolhidos no seletor do sistema: guarda a permissão de leitura para o carro os poder abrir mais tarde. */
    fun addLocalVideos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val items =
                withContext(Dispatchers.IO) {
                    uris.mapNotNull { uri ->
                        runCatching {
                            appContext.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        val name = displayName(uri) ?: return@mapNotNull null
                        MediaLinks.local(uri.toString(), name.substringBeforeLast('.'))
                    }
                }
            repository.save(items)
            _message.value = "${items.size} vídeo(s) do telemóvel guardados."
        }
    }

    fun play(item: VideoItem) {
        viewModelScope.launch {
            coordinator.playNow(item)
            _message.value = "«${item.title.take(40)}» a tocar — abre o Parado no carro."
        }
    }

    fun queue(item: VideoItem) {
        viewModelScope.launch {
            coordinator.addToCarQueue(item)
            _message.value = "«${item.title.take(40)}» na fila."
        }
    }

    fun delete(item: VideoItem) {
        viewModelScope.launch {
            repository.delete(item.videoId)
            if (item.source == MediaSource.LOCAL) {
                runCatching {
                    appContext.contentResolver.releasePersistableUriPermission(
                        Uri.parse(item.mediaUrl),
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
            }
        }
    }

    private fun displayName(uri: Uri): String? =
        runCatching {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment
}
