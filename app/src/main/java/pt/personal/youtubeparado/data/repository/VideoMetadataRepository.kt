package pt.personal.youtubeparado.data.repository

import com.squareup.moshi.Moshi
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import pt.personal.youtubeparado.data.remote.OEmbedDto
import pt.personal.youtubeparado.domain.model.MediaSource
import pt.personal.youtubeparado.domain.model.VideoItem
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

@Singleton
class VideoMetadataRepository
@Inject
constructor(
    private val client: OkHttpClient,
    private val moshi: Moshi,
) {
    private val adapter = moshi.adapter(OEmbedDto::class.java)
    private val cache = ConcurrentHashMap<String, VideoItem>()

    suspend fun enrich(item: VideoItem): Result<VideoItem> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (item.source != MediaSource.YOUTUBE) return@runCatching item
                cache[item.videoId]?.let { return@runCatching it }
                if (item.title.isNotBlank() && item.title != item.videoId && item.channelTitle.isNotBlank()) {
                    cache[item.videoId] = item
                    return@runCatching item
                }
                val watchUrl = "https://www.youtube.com/watch?v=${item.videoId}"
                val encoded = URLEncoder.encode(watchUrl, Charsets.UTF_8.name())
                val request =
                    Request
                        .Builder()
                        .url("https://www.youtube.com/oembed?url=$encoded&format=json")
                        .get()
                        .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@runCatching item
                    val body = response.body?.string() ?: return@runCatching item
                    val dto = adapter.fromJson(body) ?: return@runCatching item
                    item
                        .copy(
                            title = dto.title,
                            channelTitle = dto.authorName.orEmpty(),
                            thumbnailUrl = dto.thumbnailUrl.orEmpty(),
                        )
                        .also { cache[item.videoId] = it }
                }
            }
        }
}