package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.min

data class SavedEmojiFile(
  val file: File,
  val mimeType: String,
)

object EmojiImageProcessor {
  const val STORAGE_DIR_NAME = "custom_emojis"

  fun storageDir(context: Context): File {
    val dir = File(context.filesDir, STORAGE_DIR_NAME)
    if (!dir.exists()) dir.mkdirs()
    return dir
  }

  fun decodePreviewBitmap(context: Context, uri: Uri, maxDim: Int = 512): Bitmap? {
    return runCatching {
      val raw = decodeBitmap(context, uri, maxDim) ?: return null
      cropCenterSquare(raw, min(raw.width, raw.height).coerceAtMost(maxDim))
    }.getOrNull()
  }

  fun processAndSave(
    context: Context,
    sourceUri: Uri,
    shape: EmojiShape,
    size: EmojiSize,
  ): SavedEmojiFile {
    val decoded = decodeBitmap(context, sourceUri, size.px * 2)
      ?: error("Nie udało się zdekodować obrazu.")
    val square = cropCenterSquare(decoded, size.px)
    val styled = applyShape(square, shape)

    val usePng = shape != EmojiShape.SQUARE
    val extension = if (usePng) "png" else "jpg"
    val mimeType = if (usePng) "image/png" else "image/jpeg"
    val outputFile = File(storageDir(context), "emoji_${UUID.randomUUID()}.$extension")

    FileOutputStream(outputFile).use { out ->
      if (usePng) {
        styled.compress(Bitmap.CompressFormat.PNG, 100, out)
      } else {
        styled.compress(Bitmap.CompressFormat.JPEG, 92, out)
      }
    }

    if (decoded !== square && !decoded.isRecycled) decoded.recycle()
    if (square !== styled && !square.isRecycled) square.recycle()
    if (!styled.isRecycled) styled.recycle()

    return SavedEmojiFile(outputFile, mimeType)
  }

  private fun decodeBitmap(context: Context, uri: Uri, targetMax: Int): Bitmap? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      val source = ImageDecoder.createSource(context.contentResolver, uri)
      return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val maxSide = maxOf(info.size.width, info.size.height)
        if (maxSide > targetMax) {
          val scale = targetMax.toFloat() / maxSide.toFloat()
          decoder.setTargetSize(
            (info.size.width * scale).toInt().coerceAtLeast(1),
            (info.size.height * scale).toInt().coerceAtLeast(1),
          )
        }
      }
    }

    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use {
      BitmapFactory.decodeStream(it, null, boundsOpts)
    }

    var sampleSize = 1
    val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
    while (maxDim / sampleSize > targetMax * 2) {
      sampleSize *= 2
    }

    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val rawBitmap = context.contentResolver.openInputStream(uri)?.use {
      BitmapFactory.decodeStream(it, null, decodeOpts)
    } ?: return null

    val orientation = runCatching {
      context.contentResolver.openInputStream(uri)?.use { stream ->
        ExifInterface(stream).getAttributeInt(
          ExifInterface.TAG_ORIENTATION,
          ExifInterface.ORIENTATION_NORMAL,
        )
      } ?: ExifInterface.ORIENTATION_NORMAL
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    val rotationDegrees = when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> 90f
      ExifInterface.ORIENTATION_ROTATE_180 -> 180f
      ExifInterface.ORIENTATION_ROTATE_270 -> 270f
      else -> 0f
    }

    return if (rotationDegrees != 0f) {
      val matrix = Matrix().apply { postRotate(rotationDegrees) }
      val rotated = Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
      if (rotated !== rawBitmap) rawBitmap.recycle()
      rotated
    } else {
      rawBitmap
    }
  }

  private fun cropCenterSquare(source: Bitmap, targetSize: Int): Bitmap {
    val side = min(source.width, source.height)
    val startX = (source.width - side) / 2
    val startY = (source.height - side) / 2
    val cropped = Bitmap.createBitmap(source, startX, startY, side, side)
    val scaled = Bitmap.createScaledBitmap(cropped, targetSize, targetSize, true)
    if (cropped !== source && cropped !== scaled) cropped.recycle()
    return scaled
  }

  private fun applyShape(square: Bitmap, shape: EmojiShape): Bitmap {
    if (shape == EmojiShape.SQUARE) return square

    val size = square.width
    val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = BitmapShader(square, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    }

    val rect = RectF(0f, 0f, size.toFloat(), size.toFloat())
    when (shape) {
      EmojiShape.CIRCLE -> {
        val radius = size / 2f
        canvas.drawCircle(radius, radius, radius, paint)
      }
      EmojiShape.ROUNDED -> {
        val corner = size * 0.22f
        canvas.drawRoundRect(rect, corner, corner, paint)
      }
      EmojiShape.SQUARE -> canvas.drawRect(rect, paint)
    }
    return output
  }
}
