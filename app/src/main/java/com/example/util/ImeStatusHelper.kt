package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import com.example.ime.CustomEmojiImeService

data class ImeStatus(
  val isEnabled: Boolean,
  val isDefault: Boolean,
)

object ImeStatusHelper {
  fun checkStatus(context: Context): ImeStatus {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
      ?: return ImeStatus(isEnabled = false, isDefault = false)

    val expectedComponent = ComponentName(context, CustomEmojiImeService::class.java)
    val expectedFlat = expectedComponent.flattenToString()
    val expectedShort = expectedComponent.flattenToShortString()

    val isEnabled = imm.enabledInputMethodList.any { info ->
      info.packageName == context.packageName &&
        (info.serviceName == CustomEmojiImeService::class.java.name ||
          info.id == expectedFlat ||
          info.id == expectedShort)
    }

    val defaultId = runCatching {
      Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
    }.getOrNull()

    val isDefault = defaultId != null && (
      defaultId == expectedFlat ||
        defaultId == expectedShort ||
        defaultId.startsWith("${context.packageName}/")
      )

    return ImeStatus(isEnabled = isEnabled, isDefault = isDefault)
  }

  fun openInputMethodSettings(context: Context): Boolean {
    val intents = listOf(
      Intent(Settings.ACTION_INPUT_METHOD_SETTINGS),
      Intent(Settings.ACTION_SETTINGS),
    )
    return startFirstResolvable(context, intents)
  }

  /**
   * Opens Android's Default Apps settings screen (with graceful fallback to Input Method /
   * general Settings on OEM ROMs or Android versions that restrict the action).
   */
  fun openDefaultAppsSettings(context: Context): Boolean {
    val intents = listOf(
      Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
      Intent(Settings.ACTION_INPUT_METHOD_SETTINGS),
      Intent(Settings.ACTION_SETTINGS),
    )
    val opened = startFirstResolvable(context, intents)
    if (!opened) {
      Toast.makeText(
        context,
        "Nie udało się otworzyć ustawień systemowych.",
        Toast.LENGTH_SHORT,
      ).show()
    }
    return opened
  }

  fun showInputMethodPicker(context: Context) {
    val status = checkStatus(context)
    if (!status.isEnabled) {
      Toast.makeText(
        context,
        "Najpierw włącz „Klawiatura FotoEmoji” w ustawieniach.",
        Toast.LENGTH_SHORT,
      ).show()
      openInputMethodSettings(context)
      return
    }
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
    if (imm != null) {
      imm.showInputMethodPicker()
    } else {
      openDefaultAppsSettings(context)
    }
  }

  private fun startFirstResolvable(context: Context, intents: List<Intent>): Boolean {
    val pm = context.packageManager
    for (base in intents) {
      val intent = base.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
      if (intent.resolveActivity(pm) != null) {
        val started = runCatching { context.startActivity(intent) }.isSuccess
        if (started) return true
      }
    }
    return false
  }
}
