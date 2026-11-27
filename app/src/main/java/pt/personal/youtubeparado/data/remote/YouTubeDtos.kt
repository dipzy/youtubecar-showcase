package pt.personal.youtubeparado.data.remote

import com.squareup.moshi.Json

data class YouTubeSearchResponse(
    val items: List<SearchItem> = emptyList(),
)

data class SearchItem(
    val id: ResourceId,
    val snippet: Snippet,
)

data class ResourceId(
    @Json(name = "videoId") val videoId: String?,
    @Json(name = "playlistId") val playlistId: String?,
)

data class Snippet(
    val title: String = "",
    @Json(name = "channelTitle") val channelTitle: String = "",
    val thumbnails: Thumbnails = Thumbnails(),
)

data class Thumbnails(
    val medium: Thumbnail? = null,
    val high: Thumbnail? = null,
)

data class Thumbnail(
    val url: String = "",
)

data class PlaylistListResponse(
    val items: List<PlaylistItem> = emptyList(),
)

data class PlaylistItem(
    val id: String = "",
    val snippet: Snippet = Snippet(),
)

data class PlaylistItemsResponse(
    val items: List<PlaylistVideoItem> = emptyList(),
)

data class PlaylistVideoItem(
    val snippet: PlaylistVideoSnippet,
)

data class PlaylistVideoSnippet(
    val title: String,
    @Json(name = "channelTitle") val channelTitle: String = "",
    @Json(name = "resourceId") val resourceId: ResourceId,
    val thumbnails: Thumbnails = Thumbnails(),
)

data class ChannelListResponse(
    val items: List<ChannelItem> = emptyList(),
)

data class ChannelItem(
    val id: String = "",
    val contentDetails: ChannelContentDetails? = null,
)

data class ChannelContentDetails(
    val relatedPlaylists: RelatedPlaylists? = null,
)

data class RelatedPlaylists(
    @Json(name = "watchLater") val watchLater: String? = null,
)

data class SubscriptionListResponse(
    val items: List<SubscriptionItem> = emptyList(),
)

data class SubscriptionItem(
    val snippet: SubscriptionSnippet = SubscriptionSnippet(),
)

data class SubscriptionSnippet(
    val title: String = "",
    val thumbnails: Thumbnails = Thumbnails(),
    @Json(name = "resourceId") val resourceId: SubscriptionResourceId? = null,
)

data class SubscriptionResourceId(
    @Json(name = "channelId") val channelId: String? = null,
)

data class ActivitiesResponse(
    val items: List<ActivityItem> = emptyList(),
)

data class ActivityItem(
    val snippet: ActivitySnippet = ActivitySnippet(),
    val contentDetails: ActivityContentDetails = ActivityContentDetails(),
)

data class ActivitySnippet(
    val title: String = "",
    @Json(name = "channelTitle") val channelTitle: String = "",
    val thumbnails: Thumbnails = Thumbnails(),
)

data class ActivityContentDetails(
    val upload: ActivityUpload? = null,
)

data class ActivityUpload(
    @Json(name = "videoId") val videoId: String? = null,
)