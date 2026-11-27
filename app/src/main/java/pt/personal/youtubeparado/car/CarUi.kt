package pt.personal.youtubeparado.car

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.car.app.CarContext
import androidx.car.app.model.Action
import androidx.car.app.model.CarIcon
import androidx.car.app.model.OnClickListener
import androidx.car.app.model.Row
import androidx.core.graphics.drawable.IconCompat
import pt.personal.youtubeparado.R
import pt.personal.youtubeparado.domain.model.MediaSource
import pt.personal.youtubeparado.domain.model.VideoItem

/** Peças visuais partilhadas pelos ecrãs do Android Auto. */
internal object CarUi {
    fun icon(
        context: CarContext,
        @DrawableRes res: Int,
    ): CarIcon = CarIcon.Builder(IconCompat.createWithResource(context, res)).build()

    fun bitmapIcon(bitmap: Bitmap): CarIcon = CarIcon.Builder(IconCompat.createWithBitmap(bitmap)).build()

    /** Botão só com ícone (os templates do AA limitam quantos botões podem ter texto). */
    fun iconAction(
        context: CarContext,
        @DrawableRes res: Int,
        onClick: OnClickListener,
    ): Action =
        Action
            .Builder()
            .setIcon(icon(context, res))
            .setOnClickListener(onClick)
            .build()

    @DrawableRes
    fun sourceTile(source: MediaSource): Int =
        when (source) {
            MediaSource.YOUTUBE -> R.drawable.ic_tile_continue
            MediaSource.TWITCH, MediaSource.STREAM -> R.drawable.ic_tile_live
            MediaSource.LOCAL -> R.drawable.ic_tile_phone
        }

    /** Linha de vídeo: miniatura (se já carregada) ou ícone da fonte, título e "canal · fonte". */
    fun videoRow(
        context: CarContext,
        video: VideoItem,
        thumbnail: Bitmap?,
        current: Boolean = false,
        onClick: (() -> Unit)? = null,
    ): Row {
        val builder = Row.Builder().setTitle(if (current) "▶ ${video.title}" else video.title)
        if (video.subtitle.isNotBlank()) builder.addText(video.subtitle)
        val image = thumbnail?.let(::bitmapIcon) ?: icon(context, sourceTile(video.source))
        builder.setImage(image, Row.IMAGE_TYPE_LARGE)
        if (onClick != null) builder.setOnClickListener { onClick() }
        return builder.build()
    }

    fun messageRow(text: String): Row = Row.Builder().setTitle(text).build()
}
