package pt.personal.youtubeparado.media

import java.security.MessageDigest
import pt.personal.youtubeparado.domain.model.MediaSource
import pt.personal.youtubeparado.domain.model.VideoItem
import pt.personal.youtubeparado.youtube.YouTubeIdExtractor

/** Converte ligações coladas/partilhadas em [VideoItem] de qualquer fonte suportada. */
object MediaLinks {
    private val urlRegex = Regex("""https?://[^\s"'<>]+""", RegexOption.IGNORE_CASE)
    private val twitchVideo = Regex("""twitch\.tv/videos/(\d+)""", RegexOption.IGNORE_CASE)
    private val twitchChannel = Regex("""twitch\.tv/([A-Za-z0-9_]{3,25})(?:[/?#]|$)""", RegexOption.IGNORE_CASE)
    private val twitchReserved = setOf("videos", "directory", "settings", "p", "downloads", "jobs", "turbo", "search")
    private val streamExtensions = listOf(".m3u8", ".mp4", ".webm", ".mkv", ".mov", ".mpd", ".ts", ".m4v")

    /** Devolve o item para a ligação, ou null se não for reconhecida. [title] opcional sobrepõe o título. */
    fun parse(raw: String, title: String? = null): VideoItem? {
        val text = raw.trim()
        if (text.isEmpty()) return null

        YouTubeIdExtractor.extract(text)?.let { id ->
            return VideoItem(videoId = id, title = title?.takeIf { it.isNotBlank() } ?: id)
        }

        val url = urlRegex.find(text)?.value?.trimEnd('.', ',', ')') ?: return null

        twitchVideo.find(url)?.let { m ->
            val id = m.groupValues[1]
            return item(MediaSource.TWITCH, "video:$id", title ?: "Twitch · vídeo $id", "Twitch")
        }
        twitchChannel.find(url)?.let { m ->
            val channel = m.groupValues[1].lowercase()
            if (channel !in twitchReserved) {
                return item(MediaSource.TWITCH, "channel:$channel", title ?: channel, channel)
            }
        }

        // Qualquer outro http(s): tratar como stream direto (HLS, MP4, …).
        return item(MediaSource.STREAM, url, title ?: titleFromUrl(url), hostOf(url))
    }

    /**
     * Como [parse], mas só aceita links "genéricos" se parecerem um ficheiro de vídeo/stream
     * (para partilhas de outras apps não transformarem uma página web num "stream").
     */
    fun parseStrict(raw: String, title: String? = null): VideoItem? =
        parse(raw, title)?.takeIf { it.source != MediaSource.STREAM || isLikelyStream(it.mediaUrl) }

    fun isLikelyStream(url: String): Boolean {
        val path = url.substringBefore('?').lowercase()
        return streamExtensions.any { path.endsWith(it) }
    }

    fun twitch(channel: String): VideoItem {
        val c = channel.trim().removePrefix("@").lowercase()
        return item(MediaSource.TWITCH, "channel:$c", c, "Twitch")
    }

    fun stream(url: String, title: String, subtitle: String = hostOf(url), logo: String = ""): VideoItem =
        item(MediaSource.STREAM, url, title.ifBlank { titleFromUrl(url) }, subtitle, logo)

    fun local(uri: String, title: String): VideoItem = item(MediaSource.LOCAL, uri, title, "")

    /** Chave estável e curta para fontes que não têm ID próprio. */
    fun keyFor(source: MediaSource, mediaUrl: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(mediaUrl.toByteArray())
        val hex = digest.joinToString("") { "%02x".format(it) }.take(16)
        return "${source.name.lowercase()}:$hex"
    }

    private fun item(
        source: MediaSource,
        mediaUrl: String,
        title: String,
        subtitle: String,
        thumbnail: String = "",
    ) = VideoItem(
        videoId = keyFor(source, mediaUrl),
        title = title,
        channelTitle = subtitle,
        thumbnailUrl = thumbnail,
        source = source,
        mediaUrl = mediaUrl,
    )

    internal fun hostOf(url: String): String =
        url.substringAfter("://").substringBefore('/').substringBefore(':').removePrefix("www.")

    internal fun titleFromUrl(url: String): String {
        val last =
            url
                .substringBefore('?')
                .trimEnd('/')
                .substringAfterLast('/')
                .substringBeforeLast('.')
        return last.ifBlank { hostOf(url) }.replace('_', ' ').replace('-', ' ')
    }
}
