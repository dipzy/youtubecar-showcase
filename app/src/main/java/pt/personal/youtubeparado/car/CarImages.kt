package pt.personal.youtubeparado.car

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Scale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pt.personal.youtubeparado.domain.model.MediaSource
import pt.personal.youtubeparado.domain.model.VideoItem

/**
 * Miniaturas para os templates do Android Auto. As imagens passam por IPC para o carro,
 * por isso são pequenas (128×72, RGB_565) e ficam em cache para não rebentar o limite do Binder.
 */
internal object CarImages {
    private const val WIDTH = 128
    private const val HEIGHT = 72
    const val MAX_PER_LIST = 12

    private val cache = LruCache<String, Bitmap>(64)

    fun cached(video: VideoItem): Bitmap? = cache.get(video.videoId)

    /** Carrega (em paralelo com o resto) as miniaturas em falta e chama [onLoaded] quando houver novas. */
    suspend fun preload(
        context: Context,
        videos: List<VideoItem>,
        onLoaded: () -> Unit,
    ) {
        var changed = false
        videos.take(MAX_PER_LIST).forEach { video ->
            if (cache.get(video.videoId) != null) return@forEach
            val bmp = load(context, video) ?: return@forEach
            cache.put(video.videoId, bmp)
            changed = true
        }
        if (changed) onLoaded()
    }

    suspend fun load(
        context: Context,
        video: VideoItem,
    ): Bitmap? {
        cache.get(video.videoId)?.let { return it }
        val bmp =
            when {
                video.source == MediaSource.LOCAL && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                    withContext(Dispatchers.IO) {
                        runCatching {
                            context.contentResolver.loadThumbnail(Uri.parse(video.mediaUrl), Size(WIDTH, HEIGHT), null)
                        }.getOrNull()
                    }
                video.artworkUrl.isNotBlank() -> fromUrl(context, video.artworkUrl)
                else -> null
            }?.let(::fit)
        if (bmp != null) cache.put(video.videoId, bmp)
        return bmp
    }

    private suspend fun fromUrl(
        context: Context,
        url: String,
    ): Bitmap? {
        val request =
            ImageRequest
                .Builder(context)
                .data(url)
                .size(WIDTH, HEIGHT)
                .scale(Scale.FILL)
                .allowHardware(false)
                .build()
        val result = context.imageLoader.execute(request) as? SuccessResult ?: return null
        return (result.drawable as? BitmapDrawable)?.bitmap
    }

    /** Recorta ao centro para 16:9 e reduz para [WIDTH]x[HEIGHT]. */
    private fun fit(src: Bitmap): Bitmap {
        if (src.width == WIDTH && src.height == HEIGHT) return src.copy(Bitmap.Config.RGB_565, false)
        val targetRatio = WIDTH.toFloat() / HEIGHT
        val srcRatio = src.width.toFloat() / src.height
        val (cw, ch) =
            if (srcRatio > targetRatio) {
                (src.height * targetRatio).toInt() to src.height
            } else {
                src.width to (src.width / targetRatio).toInt()
            }
        val x = ((src.width - cw) / 2).coerceAtLeast(0)
        val y = ((src.height - ch) / 2).coerceAtLeast(0)
        val cropped = Bitmap.createBitmap(src, x, y, cw.coerceAtLeast(1), ch.coerceAtLeast(1))
        // RGB_565: metade dos bytes — a imagem atravessa o IPC até ao carro.
        return Bitmap.createScaledBitmap(cropped, WIDTH, HEIGHT, true).copy(Bitmap.Config.RGB_565, false)
    }
}
