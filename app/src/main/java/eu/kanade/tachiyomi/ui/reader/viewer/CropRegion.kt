package eu.kanade.tachiyomi.ui.reader.viewer

import android.graphics.Rect
import ca.mpreg.imagedecoder.ImageDecoder
import com.davemorrissey.labs.subscaleview.CropBorders
import okio.BufferedSource
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.sqrt

// Border detection runs on a copy shrunk to about this many pixels, like the image view's own cropping.
private const val BORDER_PIXELS = 4_000_000.0

/**
 * The part of [image] to show when cropping its borders but keeping [keep], from 0 to 1, of each one, or null when
 * there's nothing to crop. Borders are found as the image view finds them for its own cropping, which keeps none.
 */
fun findCropRegion(image: BufferedSource, keep: Float): Rect? {
    return ImageDecoder.open(image.peek().inputStream()).use { decoder ->
        // Border detection reads 8-bit RGBA
        if (decoder.isHdr) return@use null
        val width = decoder.width
        val height = decoder.height
        val sample = ceil(sqrt(width.toDouble() * height / BORDER_PIXELS)).toInt().coerceAtLeast(1)
        val (borders, sampledWidth, sampledHeight) = decoder.decode(null, sample).use { frame ->
            val pixels = ByteArray(frame.image.capacity())
            frame.image.duplicate().apply { rewind() }.get(pixels)
            Triple(CropBorders.findCropBorders(pixels, frame.width, frame.height), frame.width, frame.height)
        }
        if (borders.size < 4) return@use null
        val (left, top, contentWidth, contentHeight) = borders
        val isInside = contentWidth > 0 && contentHeight > 0 && left >= 0 && top >= 0 &&
            left + contentWidth <= sampledWidth && top + contentHeight <= sampledHeight
        if (!isInside) return@use null

        // A sampled pixel wider each way, so gaps between samples never cut content.
        val slack = if (sample > 1) 1 else 0
        val contentLeft = ((left - slack).coerceAtLeast(0) * sample).coerceAtMost(width)
        val contentTop = ((top - slack).coerceAtLeast(0) * sample).coerceAtMost(height)
        val contentRight = ((left + contentWidth + slack) * sample).coerceAtMost(width)
        val contentBottom = ((top + contentHeight + slack) * sample).coerceAtMost(height)

        val region = Rect(
            (contentLeft * (1 - keep)).roundToInt(),
            (contentTop * (1 - keep)).roundToInt(),
            (contentRight + (width - contentRight) * keep).roundToInt(),
            (contentBottom + (height - contentBottom) * keep).roundToInt(),
        )
        region.takeIf { !it.isEmpty && it != Rect(0, 0, width, height) }
    }
}
