package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomEmojiDao {
  @Query("SELECT * FROM custom_emojis ORDER BY createdAt DESC")
  fun observeAll(): Flow<List<CustomEmojiEntity>>

  @Query("SELECT * FROM custom_emojis ORDER BY createdAt DESC")
  suspend fun getAllNow(): List<CustomEmojiEntity>

  @Query("SELECT * FROM custom_emojis WHERE isFavorite = 1 ORDER BY lastUsedAt DESC, createdAt DESC")
  suspend fun getFavoritesNow(): List<CustomEmojiEntity>

  @Query("SELECT * FROM custom_emojis WHERE lastUsedAt > 0 ORDER BY lastUsedAt DESC LIMIT 24")
  suspend fun getRecentNow(): List<CustomEmojiEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entity: CustomEmojiEntity): Long

  @Update
  suspend fun update(entity: CustomEmojiEntity)

  @Query("UPDATE custom_emojis SET isFavorite = :isFavorite WHERE id = :id")
  suspend fun setFavorite(id: Long, isFavorite: Boolean)

  @Query("UPDATE custom_emojis SET usageCount = usageCount + 1, lastUsedAt = :timestamp WHERE id = :id")
  suspend fun recordUsage(id: Long, timestamp: Long = System.currentTimeMillis())

  @Query("DELETE FROM custom_emojis WHERE id = :id")
  suspend fun deleteById(id: Long)
}
