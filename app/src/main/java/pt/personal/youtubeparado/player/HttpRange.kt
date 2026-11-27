package pt.personal.youtubeparado.player

/** Cabeçalho HTTP `Range` (para avançar/recuar em vídeos do telemóvel servidos à WebView). */
object HttpRange {
    /** `bytes=start-end` / `bytes=start-` / `bytes=-suffix` → (start, end) inclusivo, ou null. */
    fun parse(header: String?, size: Long): Pair<Long, Long>? {
        if (header.isNullOrBlank() || size <= 0) return null
        val spec = header.trim().removePrefix("bytes=").substringBefore(',').trim()
        val startText = spec.substringBefore('-').trim()
        val endText = spec.substringAfter('-', "").trim()
        val (start, end) =
            if (startText.isEmpty()) {
                val suffix = endText.toLongOrNull() ?: return null
                (size - suffix).coerceAtLeast(0) to size - 1
            } else {
                val s = startText.toLongOrNull() ?: return null
                val e = endText.toLongOrNull()?.coerceAtMost(size - 1) ?: (size - 1)
                s to e
            }
        if (start < 0 || start > end || start >= size) return null
        return start to end
    }
}
