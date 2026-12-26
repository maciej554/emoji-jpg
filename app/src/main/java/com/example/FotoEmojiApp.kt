package com.example

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.CustomEmojiRepository
import com.example.data.KeyboardPrefs

class FotoEmojiApp : Application() {
  val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
  val repository: CustomEmojiRepository by lazy {
    CustomEmojiRepository(this, database.customEmojiDao())
  }
  val keyboardPrefs: KeyboardPrefs by lazy { KeyboardPrefs(this) }
}
