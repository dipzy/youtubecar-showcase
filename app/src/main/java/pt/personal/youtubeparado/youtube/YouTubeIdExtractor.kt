package pt.personal.youtubeparado.youtube

object YouTubeIdExtractor {
    private val patterns = listOf(
        Regex("""(?:youtube\.com/watch\?.*v=|youtu\.be/|youtube\.com/embed/|youtube\.com/shorts/|youtube\.com/live/)([A-Za-z0-9_-]{11})"""),
        Regex("""^[A-Za-z0-9_-]{11}$"""),
    )

    fun extract(input: String?): String? {
        val trimmed = input?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        for (pattern in patterns) {
            val match = pattern.find(trimmed)
            val id = match?.groupValues?.getOrNull(1) ?: match?.value
            if (!id.isNullOrEmpty()) return id
        }
        return null
    }
}