package pt.personal.youtubeparado.data.repository

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import pt.personal.youtubeparado.data.local.dao.SavedMediaDao
import pt.personal.youtubeparado.data.local.entity.toSavedEntity
import pt.personal.youtubeparado.domain.model.MediaSource
import pt.personal.youtubeparado.domain.model.VideoItem
import pt.personal.youtubeparado.media.M3uParser

/** Biblioteca de fontes guardadas: canais Twitch, streams/IPTV e vídeos do telemóvel. */
@Singleton
class SavedMediaRepository
@Inject
constructor(
    private val dao: SavedMediaDao,
    private val client: OkHttpClient,
) {
    fun observeAll(): Flow<List<VideoItem>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun bySources(vararg sources: MediaSource): List<VideoItem> =
        dao.bySources(sources.map { it.name }).map { it.toDomain() }

    suspend fun save(items: List<VideoItem>) {
        if (items.isNotEmpty()) dao.upsertAll(items.map { it.toSavedEntity() })
    }

    suspend fun delete(id: String) = dao.delete(id)

    /** Descarrega uma lista M3U (IPTV) e guarda os canais. Devolve quantos foram importados. */
    suspend fun importM3u(url: String): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val request = Request.Builder().url(url.trim()).get().build()
                val body =
                    client.newCall(request).execute().use { response ->
                        check(response.isSuccessful) { "Erro ${response.code} ao descarregar a lista" }
                        response.body?.string().orEmpty()
                    }
                check(M3uParser.looksLikeM3u(body)) { "O ficheiro não parece uma lista M3U" }
                val items = M3uParser.parse(body)
                check(items.isNotEmpty()) { "A lista não tem canais" }
                save(items)
                items.size
            }
        }
}
