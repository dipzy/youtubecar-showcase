package pt.personal.youtubeparado.data.repository

import pt.personal.youtubeparado.BuildConfig
import pt.personal.youtubeparado.data.prefs.PlaybackPrefs
import pt.personal.youtubeparado.data.remote.PlaylistItem
import pt.personal.youtubeparado.data.remote.YouTubeApi
import pt.personal.youtubeparado.domain.model.SubscriptionChannel
import pt.personal.youtubeparado.domain.model.VideoItem
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

@Singleton
class YouTubeRepository
@Inject
constructor(
    private val api: YouTubeApi,
    private val prefs: PlaybackPrefs,
) {
    private val apiKey: String
        get() = BuildConfig.YOUTUBE_API_KEY

    fun hasApiKey(): Boolean = apiKey.isNotBlank()

    suspend fun search(query: String): Result<List<VideoItem>> {
        if (!hasApiKey()) {
            return Result.failure(IllegalStateException("YOUTUBE_API_KEY em falta em local.properties"))
        }
        return runCatching {
            api
                .search(query = query, apiKey = apiKey)
                .items
                .mapNotNull { item ->
                    val id = item.id.videoId ?: return@mapNotNull null
                    VideoItem(
                        videoId = id,
                        title = item.snippet.title,
                        channelTitle = item.snippet.channelTitle,
                        thumbnailUrl =
                            item.snippet.thumbnails.high?.url
                                ?: item.snippet.thumbnails.medium?.url.orEmpty(),
                    )
                }
        }
    }

    suspend fun myPlaylists(): Result<List<PlaylistItem>> {
        val token = prefs.oauthAccessToken.first() ?: return Result.failure(needLogin())
        if (!hasApiKey()) return Result.failure(IllegalStateException("YOUTUBE_API_KEY em falta"))
        return runCatching {
            api.myPlaylists(auth = bearer(token), apiKey = apiKey).items
        }
    }

    suspend fun playlistVideos(playlistId: String): Result<List<VideoItem>> {
        val token = prefs.oauthAccessToken.first()
        if (!hasApiKey()) return Result.failure(IllegalStateException("YOUTUBE_API_KEY em falta"))
        return runCatching {
            api
                .playlistItems(
                    playlistId = playlistId,
                    auth = token?.let(::bearer),
                    apiKey = apiKey,
                )
                .items
                .mapNotNull { row ->
                    val id = row.snippet.resourceId.videoId ?: return@mapNotNull null
                    VideoItem(
                        videoId = id,
                        title = row.snippet.title,
                        channelTitle = row.snippet.channelTitle,
                        thumbnailUrl =
                            row.snippet.thumbnails.high?.url
                                ?: row.snippet.thumbnails.medium?.url.orEmpty(),
                    )
                }
        }
    }

    suspend fun watchLaterVideos(): Result<List<VideoItem>> {
        val token = prefs.oauthAccessToken.first() ?: return Result.failure(needLogin())
        if (!hasApiKey()) return Result.failure(IllegalStateException("YOUTUBE_API_KEY em falta"))
        return runCatching {
            val playlistId =
                api
                    .myChannel(auth = bearer(token), apiKey = apiKey)
                    .items
                    .firstOrNull()
                    ?.contentDetails
                    ?.relatedPlaylists
                    ?.watchLater
                    ?: error("Playlist \"Ver mais tarde\" não encontrada")
            playlistVideos(playlistId).getOrThrow()
        }
    }

    suspend fun mySubscriptions(): Result<List<SubscriptionChannel>> {
        val token = prefs.oauthAccessToken.first() ?: return Result.failure(needLogin())
        if (!hasApiKey()) return Result.failure(IllegalStateException("YOUTUBE_API_KEY em falta"))
        return runCatching {
            api
                .mySubscriptions(auth = bearer(token), apiKey = apiKey)
                .items
                .mapNotNull { sub ->
                    val channelId = sub.snippet.resourceId?.channelId ?: return@mapNotNull null
                    SubscriptionChannel(
                        channelId = channelId,
                        title = sub.snippet.title,
                        thumbnailUrl =
                            sub.snippet.thumbnails.high?.url
                                ?: sub.snippet.thumbnails.medium?.url.orEmpty(),
                    )
                }
        }
    }

    suspend fun subscriptionFeed(): Result<List<VideoItem>> {
        val token = prefs.oauthAccessToken.first() ?: return Result.failure(needLogin())
        if (!hasApiKey()) return Result.failure(IllegalStateException("YOUTUBE_API_KEY em falta"))
        return runCatching {
            api
                .subscriptionFeed(auth = bearer(token), apiKey = apiKey)
                .items
                .mapNotNull { activity ->
                    val id = activity.contentDetails.upload?.videoId ?: return@mapNotNull null
                    VideoItem(
                        videoId = id,
                        title = activity.snippet.title,
                        channelTitle = activity.snippet.channelTitle,
                        thumbnailUrl =
                            activity.snippet.thumbnails.high?.url
                                ?: activity.snippet.thumbnails.medium?.url.orEmpty(),
                    )
                }
        }
    }

    suspend fun latestFromChannel(channelId: String): Result<List<VideoItem>> {
        if (!hasApiKey()) return Result.failure(IllegalStateException("YOUTUBE_API_KEY em falta"))
        val token = prefs.oauthAccessToken.first()
        return runCatching {
            api
                .channelVideos(
                    channelId = channelId,
                    auth = token?.let(::bearer),
                    apiKey = apiKey,
                )
                .items
                .mapNotNull { item ->
                    val id = item.id.videoId ?: return@mapNotNull null
                    VideoItem(
                        videoId = id,
                        title = item.snippet.title,
                        channelTitle = item.snippet.channelTitle,
                        thumbnailUrl =
                            item.snippet.thumbnails.high?.url
                                ?: item.snippet.thumbnails.medium?.url.orEmpty(),
                    )
                }
        }
    }

    private fun bearer(token: String) = "Bearer $token"

    private fun needLogin() = IllegalStateException("Inicie sessão Google para aceder a playlists e subscrições")
}