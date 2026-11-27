package pt.personal.youtubeparado.media

import pt.personal.youtubeparado.domain.model.VideoItem

/** Parser simples de listas M3U/M3U8 "estendidas" (IPTV): `#EXTINF:-1 tvg-logo="…" group-title="…",Nome`. */
object M3uParser {
    private val attr = Regex("""([A-Za-z0-9-]+)="([^"]*)"""")

    fun parse(content: String, limit: Int = 300): List<VideoItem> {
        val out = mutableListOf<VideoItem>()
        var pendingTitle: String? = null
        var pendingLogo = ""
        var pendingGroup = ""
        content.lineSequence().forEach { rawLine ->
            if (out.size >= limit) return out
            val line = rawLine.trim()
            when {
                line.isEmpty() -> Unit
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    val header = line.substringBefore(',', "")
                    val attrs = attr.findAll(header).associate { it.groupValues[1].lowercase() to it.groupValues[2] }
                    pendingTitle = line.substringAfter(',', "").trim().ifBlank { attrs["tvg-name"] }
                    pendingLogo = attrs["tvg-logo"].orEmpty()
                    pendingGroup = attrs["group-title"].orEmpty()
                }
                line.startsWith("#") -> Unit
                line.startsWith("http://", true) || line.startsWith("https://", true) -> {
                    val title = pendingTitle ?: MediaLinks.titleFromUrl(line)
                    val subtitle = pendingGroup.ifBlank { MediaLinks.hostOf(line) }
                    out += MediaLinks.stream(line, title, subtitle, pendingLogo)
                    pendingTitle = null
                    pendingLogo = ""
                    pendingGroup = ""
                }
                else -> Unit
            }
        }
        return out
    }

    fun looksLikeM3u(content: String): Boolean = content.trimStart().startsWith("#EXTM3U", ignoreCase = true)
}
