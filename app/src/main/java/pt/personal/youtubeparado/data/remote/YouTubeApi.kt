package pt.personal.youtubeparado.data.remote

import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface YouTubeApi {
    @GET("youtube/v3/search")
    suspend fun search(
        @Query("part") part: String = "snippet",
        @Query("type") type: String = "video",
        @Query("maxResults") maxResults: Int = 20,
        @Query("q") query: String,
        @Query("key") apiKey: String,
    ): YouTubeSearchResponse

    @GET("youtube/v3/playlists")
    suspend fun myPlaylists(
        @Header("Authorization") auth: String,
        @Query("part") part: String = "snippet",
        @Query("mine") mine: Boolean = true,
        @Query("maxResults") maxResults: Int = 25,
        @Query("key") apiKey: String,
    ): PlaylistListResponse

    @GET("youtube/v3/playlistItems")
    suspend fun playlistItems(
        @Header("Authorization") auth: String? = null,
        @Query("part") part: String = "snippet",
        @Query("playlistId") playlistId: String,
        @Query("maxResults") maxResults: Int = 25,
        @Query("key") apiKey: String,
    ): PlaylistItemsResponse

    @GET("youtube/v3/channels")
    suspend fun myChannel(
        @Header("Authorization") auth: String,
        @Query("part") part: String = "contentDetails",
        @Query("mine") mine: Boolean = true,
        @Query("key") apiKey: String,
    ): ChannelListResponse

    @GET("youtube/v3/subscriptions")
    suspend fun mySubscriptions(
        @Header("Authorization") auth: String,
        @Query("part") part: String = "snippet",
        @Query("mine") mine: Boolean = true,
        @Query("maxResults") maxResults: Int = 25,
        @Query("key") apiKey: String,
    ): SubscriptionListResponse

    @GET("youtube/v3/search")
    suspend fun channelVideos(
        @Header("Authorization") auth: String? = null,
        @Query("part") part: String = "snippet",
        @Query("channelId") channelId: String,
        @Query("type") type: String = "video",
        @Query("order") order: String = "date",
        @Query("maxResults") maxResults: Int = 15,
        @Query("key") apiKey: String,
    ): YouTubeSearchResponse

    @GET("youtube/v3/activities")
    suspend fun subscriptionFeed(
        @Header("Authorization") auth: String,
        @Query("part") part: String = "snippet,contentDetails",
        @Query("home") home: Boolean = true,
        @Query("maxResults") maxResults: Int = 20,
        @Query("key") apiKey: String,
    ): ActivitiesResponse
}