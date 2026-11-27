package pt.personal.youtubeparado.domain.model

/**
 * Item reproduzível. Apesar do nome histórico, pode ser YouTube, Twitch, stream direto ou ficheiro local.
 *
 * - [videoId]: chave única. Para YouTube é o ID do vídeo; para as outras fontes é gerada a partir do URL.
 * - [mediaUrl]: para Twitch é `channel:<nome>` ou `video:<id>`; para STREAM o URL http(s); para LOCAL o `content://`.
 */
data class VideoItem(
    val videoId: String,
    val title: String,
    val channelTitle: String = "",
    val thumbnailUrl: String = "",
    val durationSec: Int? = null,
    val source: MediaSource = MediaSource.YOUTUBE,
    val mediaUrl: String = "",
) {
    /** Imagem a mostrar: a miniatura guardada ou, para YouTube, a miniatura pública do vídeo. */
    val artworkUrl: String
        get() =
            when {
                thumbnailUrl.isNotBlank() -> thumbnailUrl
                source == MediaSource.YOUTUBE -> "https://img.youtube.com/vi/$videoId/mqdefault.jpg"
                else -> ""
            }

    /** Linha secundária: canal/autor e fonte, ex. "Canal X · YouTube". */
    val subtitle: String
        get() = listOf(channelTitle, source.label).filter { it.isNotBlank() }.distinct().joinToString(" · ")
}
