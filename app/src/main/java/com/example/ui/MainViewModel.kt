package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.FotoEmojiApp
import com.example.data.CustomEmojiEntity
import com.example.data.EmojiShape
import com.example.data.EmojiSize
import com.example.data.KeyboardHeightMode
import com.example.data.KeyboardSettings
import com.example.data.KeyboardThemeMode
import com.example.util.ImeStatus
import com.example.util.ImeStatusHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface TestChatMessage {
  val id: Long

  data class TextMessage(override val id: Long, val text: String) : TestChatMessage
  data class ImageMessage(override val id: Long, val uri: Uri) : TestChatMessage
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
  private val app = application as FotoEmojiApp
  private val repository = app.repository
  private val prefs = app.keyboardPrefs

  val customEmojis: StateFlow<List<CustomEmojiEntity>> = repository.allEmojis
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val keyboardSettings: StateFlow<KeyboardSettings> = prefs.settings

  private val _imeStatus = MutableStateFlow(ImeStatusHelper.checkStatus(application))
  val imeStatus: StateFlow<ImeStatus> = _imeStatus.asStateFlow()

  private val _testMessages = MutableStateFlow<List<TestChatMessage>>(emptyList())
  val testMessages: StateFlow<List<TestChatMessage>> = _testMessages.asStateFlow()

  private val _isSaving = MutableStateFlow(false)
  val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

  private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val messages: SharedFlow<String> = _messages.asSharedFlow()

  private var nextMsgId = 1L

  fun refreshImeStatus() {
    _imeStatus.value = ImeStatusHelper.checkStatus(getApplication())
  }

  fun addCustomEmoji(
    uri: Uri,
    name: String,
    category: String,
    shape: EmojiShape,
    size: EmojiSize,
    isFavorite: Boolean,
    onDone: (Boolean) -> Unit,
  ) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.addFromUri(uri, name, category, shape, size, isFavorite)
      _isSaving.value = false
      result.onSuccess {
        _messages.tryEmit("Zapisano! Jest już widoczne w klawiaturze.")
        onDone(true)
      }.onFailure {
        _messages.tryEmit("Nie udało się wczytać wybranego obrazu.")
        onDone(false)
      }
    }
  }

  fun updateCustomEmoji(
    emoji: CustomEmojiEntity,
    name: String,
    category: String,
    shape: EmojiShape,
    size: EmojiSize,
    isFavorite: Boolean,
    onDone: (Boolean) -> Unit,
  ) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.updateMetadata(emoji, name, category, shape, size, isFavorite)
      _isSaving.value = false
      result.onSuccess {
        _messages.tryEmit("Zaktualizowano emoji.")
        onDone(true)
      }.onFailure {
        _messages.tryEmit("Nie udało się zapisać zmian.")
        onDone(false)
      }
    }
  }

  fun toggleFavorite(emoji: CustomEmojiEntity) {
    viewModelScope.launch {
      repository.toggleFavorite(emoji.id, emoji.isFavorite)
    }
  }

  fun deleteEmoji(emoji: CustomEmojiEntity) {
    viewModelScope.launch {
      repository.delete(emoji)
      _messages.tryEmit("Usunięto emoji.")
    }
  }

  fun addTestTextMessage(text: String) {
    val clean = text.trim()
    if (clean.isEmpty()) return
    _testMessages.value = _testMessages.value + TestChatMessage.TextMessage(nextMsgId++, clean)
  }

  fun addTestImageMessage(uri: Uri) {
    _testMessages.value = _testMessages.value + TestChatMessage.ImageMessage(nextMsgId++, uri)
  }

  fun clearTestMessages() {
    _testMessages.value = emptyList()
  }

  fun setThemeMode(mode: KeyboardThemeMode) = prefs.setThemeMode(mode)
  fun setHeightMode(mode: KeyboardHeightMode) = prefs.setHeightMode(mode)
  fun setAccentColorHex(hex: String) = prefs.setAccentColorHex(hex)
  fun setCornerRadiusDp(radius: Int) = prefs.setCornerRadiusDp(radius)
  fun setGlassOpacity(opacity: Float) = prefs.setGlassOpacity(opacity)
  fun setBorderGlow(enabled: Boolean) = prefs.setBorderGlow(enabled)
  fun setKeyFontSizeSp(sizeSp: Int) = prefs.setKeyFontSizeSp(sizeSp)
  fun setKeySpacingDp(spacingDp: Int) = prefs.setKeySpacingDp(spacingDp)
  fun setSpacebarLabel(label: String) = prefs.setSpacebarLabel(label)
  fun setShowKeyPopup(enabled: Boolean) = prefs.setShowKeyPopup(enabled)
  fun setHapticsEnabled(enabled: Boolean) = prefs.setHapticsEnabled(enabled)
  fun setSoundEnabled(enabled: Boolean) = prefs.setSoundEnabled(enabled)
  fun setShowNumberRow(enabled: Boolean) = prefs.setShowNumberRow(enabled)
  fun setShowPolishStrip(enabled: Boolean) = prefs.setShowPolishStrip(enabled)
  fun resetToIos27Defaults() {
    prefs.resetToIos27Defaults()
    _messages.tryEmit("Przywrócono styl iOS 27 Liquid Glass.")
  }
}
