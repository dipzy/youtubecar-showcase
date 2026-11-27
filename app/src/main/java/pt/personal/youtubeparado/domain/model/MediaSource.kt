package pt.personal.youtubeparado.domain.model

/** De onde vem o conteúdo. O nome do enum é guardado na base de dados — não renomear. */
enum class MediaSource(
    val label: String,
    /** Cor de destaque (ARGB) usada em chips, ícones e no cartão "A tocar". */
    val accent: Long,
) {
    YOUTUBE("YouTube", 0xFFFF2D55),
    TWITCH("Twitch", 0xFF9146FF),
    STREAM("Stream", 0xFF2EC4B6),
    LOCAL("No telemóvel", 0xFFFFB020),
    ;

    companion object {
        fun fromKey(key: String?): MediaSource = entries.firstOrNull { it.name == key } ?: YOUTUBE
    }
}
