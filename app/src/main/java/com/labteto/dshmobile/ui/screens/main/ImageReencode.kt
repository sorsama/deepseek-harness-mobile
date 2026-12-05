package com.labteto.dshmobile.ui.screens.main

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import com.labteto.dshmobile.core.wire.dto.ImageLimitsView
import java.io.ByteArrayOutputStream

/** A picture the host will take, written again from one it would not. */
internal data class ReencodedImage(val bytes: ByteArray, val mediaType: String)

/**
 * Write a picture the host refuses as it is into a type the host takes.
 *
 * A phone's own screenshots arrive as HEIC or AVIF on some devices, and a picture copied off a
 * desktop can be BMP or ICO; the host names none of those, so the choice is to refuse a picture the
 * phone can plainly show or to write it again. PNG comes first because it keeps a screenshot's text
 * as sharp as it was, and it is what a lossless re-encode of flat colour is small in. A photograph
 * re-encoded losslessly is many times its original, so a PNG past the host's byte cap is written
 * again as JPEG, which is what the host would have taken for that picture anyway.
 *
 * Decoding is bounded by the host's own pixel and dimension caps: a picture too large to keep is
 * sampled down here rather than exhausting the heap first and failing with nothing to show for it.
 *
 * @param bytes the picked picture, in whatever type the phone saved it as.
 * @param limits the host's published bounds, which also decide how far the re-encode may go.
 * @returns the bytes and their type, or null when the picture cannot be read at all.
 */
internal fun reencodeForHost(bytes: ByteArray, limits: ImageLimitsView): ReencodedImage? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds) }
    val width = bounds.outWidth
    val height = bounds.outHeight
    if (width <= 0 || height <= 0) return null
    val options = BitmapFactory.Options().apply {
        inSampleSize = sampleSizeWithin(width, height, limits.maxImagePixels)
    }
    val decoded = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) }.getOrNull()
        ?: return null
    val fitted = fitWithin(decoded, limits.maxImageDimension)
    val upright = makeUpright(fitted, bytes)
    val png = encode(upright, Bitmap.CompressFormat.PNG, 100)
    if (png != null && png.size <= limits.maxImageBytes) return ReencodedImage(png, "image/png")
    val jpeg = encode(upright, Bitmap.CompressFormat.JPEG, 85)
    if (jpeg != null && jpeg.size <= limits.maxImageBytes) return ReencodedImage(jpeg, "image/jpeg")
    return null
}

/**
 * The power-of-two sample that keeps the decoded bitmap inside the host's pixel cap.
 *
 * Android only honours powers of two here, and a picture already under the cap is decoded whole.
 */
private fun sampleSizeWithin(width: Int, height: Int, maxPixels: Long): Int {
    var sample = 1
    while (sample < 32) {
        val sampled = (width / sample).toLong() * (height / sample).toLong()
        if (sampled <= maxPixels) return sample
        sample *= 2
    }
    return sample
}

/** Keep a side inside the host's dimension cap; a picture already inside it is left untouched. */
private fun fitWithin(bitmap: Bitmap, maxDimension: Int): Bitmap {
    val longest = maxOf(bitmap.width, bitmap.height)
    if (longest <= maxDimension || longest == 0) return bitmap
    val scale = maxDimension.toFloat() / longest
    val scaled = runCatching {
        Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true,
        )
    }.getOrDefault(bitmap)
    return scaled
}

/**
 * Turn the picture the way the camera meant it, since re-encoding drops the EXIF tag that said so.
 *
 * Reading orientation is attempted, never required: a screenshot carries none, and a phone too old
 * for HEIF metadata throws rather than answering.
 */
private fun makeUpright(bitmap: Bitmap, source: ByteArray): Bitmap {
    val orientation = runCatching {
        ExifInterface(source.inputStream()).getAttributeInt(
            ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL,
        )
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    val degrees = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> return bitmap
    }
    val matrix = Matrix().apply { postRotate(degrees) }
    return runCatching {
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }.getOrDefault(bitmap)
}

/** The encoded picture, or null when the format refuses it. */
private fun encode(bitmap: Bitmap, format: Bitmap.CompressFormat, quality: Int): ByteArray? {
    val output = ByteArrayOutputStream()
    return if (runCatching { bitmap.compress(format, quality, output) }.getOrDefault(false)) {
        output.toByteArray()
    } else {
        null
    }
}
