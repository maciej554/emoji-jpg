package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class EmojiShape(val key: String) {
  ROUNDED("rounded"),
  CIRCLE("circle"),
  SQUARE("square");

  companion object {
    fun fromKey(key: String): EmojiShape =
      entries.firstOrNull { it.key == key } ?: ROUNDED
  }
}

enum class EmojiSize(val px: Int) {
  SMALL(160),
  MEDIUM(256),
  LARGE(512);

  companion object {
    fun fromPx(px: Int): EmojiSize =
      entries.firstOrNull { it.px == px } ?: MEDIUM
  }
}

enum class EmojiCategory(val key: String) {
  REACTIONS("Reakcje"),
  FUNNY("Śmieszne"),
  MEMES("Memy"),
  OTHER("Inne");

  companion object {
    val allKeys: List<String> = entries.map { it.key }
  }
}

@Entity(tableName = "custom_emojis")
data class CustomEmojiEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val filePath: String,
  val mimeType: String,
  val category: String = EmojiCategory.REACTIONS.key,
  val shape: String = EmojiShape.ROUNDED.key,
  val sizePx: Int = EmojiSize.MEDIUM.px,
  val isFavorite: Boolean = false,
  val usageCount: Int = 0,
  val createdAt: Long = System.currentTimeMillis(),
  val lastUsedAt: Long = 0L,
)
