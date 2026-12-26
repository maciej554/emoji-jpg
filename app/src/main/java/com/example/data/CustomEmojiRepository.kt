package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class CustomEmojiRepository(
  private val context: Context,
  private val dao: CustomEmojiDao,
) {
  val allEmojis: Flow<List<CustomEmojiEntity>> = dao.observeAll()

  suspend fun getAllNow(): List<CustomEmojiEntity> = withContext(Dispatchers.IO) {
    dao.getAllNow()
  }

  suspend fun getFavoritesNow(): List<CustomEmojiEntity> = withContext(Dispatchers.IO) {
    dao.getFavoritesNow()
  }

  suspend fun getRecentNow(): List<CustomEmojiEntity> = withContext(Dispatchers.IO) {
    dao.getRecentNow()
  }

  suspend fun addFromUri(
    uri: Uri,
    name: String,
    category: String,
    shape: EmojiShape,
    size: EmojiSize,
    isFavorite: Boolean,
  ): Result<CustomEmojiEntity> = withContext(Dispatchers.IO) {
    runCatching {
      val saved = EmojiImageProcessor.processAndSave(
        context = context,
        sourceUri = uri,
        shape = shape,
        size = size,
      )
      val cleanName = name.trim().ifEmpty { "Emoji" }
      val entity = CustomEmojiEntity(
        name = cleanName,
        filePath = saved.file.absolutePath,
        mimeType = saved.mimeType,
        category = category,
        shape = shape.key,
        sizePx = size.px,
        isFavorite = isFavorite,
      )
      val id = dao.insert(entity)
      entity.copy(id = id)
    }
  }

  suspend fun updateMetadata(
    emoji: CustomEmojiEntity,
    newName: String,
    newCategory: String,
    newShape: EmojiShape,
    newSize: EmojiSize,
    newFavorite: Boolean,
  ): Result<CustomEmojiEntity> = withContext(Dispatchers.IO) {
    runCatching {
      val oldShape = EmojiShape.fromKey(emoji.shape)
      val oldSize = EmojiSize.fromPx(emoji.sizePx)
      var updatedFile = emoji.filePath
      var updatedMime = emoji.mimeType

      if (oldShape != newShape || oldSize != newSize) {
        val oldFile = File(emoji.filePath)
        if (oldFile.exists()) {
          val saved = EmojiImageProcessor.processAndSave(
            context = context,
            sourceUri = Uri.fromFile(oldFile),
            shape = newShape,
            size = newSize,
          )
          oldFile.delete()
          updatedFile = saved.file.absolutePath
          updatedMime = saved.mimeType
        }
      }

      val updated = emoji.copy(
        name = newName.trim().ifEmpty { emoji.name },
        category = newCategory,
        shape = newShape.key,
        sizePx = newSize.px,
        filePath = updatedFile,
        mimeType = updatedMime,
        isFavorite = newFavorite,
      )
      dao.update(updated)
      updated
    }
  }

  suspend fun toggleFavorite(id: Long, current: Boolean) = withContext(Dispatchers.IO) {
    dao.setFavorite(id, !current)
  }

  suspend fun recordUsage(id: Long) = withContext(Dispatchers.IO) {
    dao.recordUsage(id)
  }

  suspend fun delete(emoji: CustomEmojiEntity) = withContext(Dispatchers.IO) {
    runCatching {
      val file = File(emoji.filePath)
      if (file.exists()) file.delete()
    }
    dao.deleteById(emoji.id)
  }
}
