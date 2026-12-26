package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class KeyboardThemeMode(val key: String) {
  GLASS_LIGHT("glass_light"),
  GLASS_DARK("glass_dark"),
  SYSTEM("system"),
  OCEAN("ocean"),
  LAVENDER("lavender"),
  CORAL("coral"),
  MINT("mint"),
  OLED("oled");

  companion object {
    fun fromKey(key: String?): KeyboardThemeMode =
      entries.firstOrNull { it.key == key } ?: GLASS_LIGHT
  }
}

enum class KeyboardHeightMode(val key: String, val rowHeightDp: Int) {
  COMPACT("compact", 44),
  NORMAL("normal", 50),
  TALL("tall", 56);

  companion object {
    fun fromKey(key: String?): KeyboardHeightMode =
      entries.firstOrNull { it.key == key } ?: NORMAL
  }
}

object KeyboardAccentPresets {
  const val IOS_BLUE = "#007AFF"
  const val CORAL = "#FF5A36"
  const val INDIGO = "#5856D6"
  const val MINT = "#28C76F"
  const val ROSE = "#FF2D55"
  const val AMBER = "#FF9500"
  const val GRAPHITE = "#636366"

  val all: List<Pair<String, String>> = listOf(
    IOS_BLUE to "Niebieski iOS",
    CORAL to "Koralowy",
    INDIGO to "Indygo",
    MINT to "Miętowy",
    ROSE to "Różowy",
    AMBER to "Bursztynowy",
    GRAPHITE to "Grafit",
  )
}

data class KeyboardSettings(
  val themeMode: KeyboardThemeMode = KeyboardThemeMode.GLASS_LIGHT,
  val heightMode: KeyboardHeightMode = KeyboardHeightMode.NORMAL,
  val accentColorHex: String = KeyboardAccentPresets.IOS_BLUE,
  val cornerRadiusDp: Int = 14,
  val glassOpacity: Float = 0.86f,
  val borderGlow: Boolean = true,
  val keyFontSizeSp: Int = 20,
  val keySpacingDp: Int = 3,
  val spacebarLabel: String = "spacja",
  val showKeyPopup: Boolean = true,
  val hapticsEnabled: Boolean = true,
  val soundEnabled: Boolean = false,
  val showNumberRow: Boolean = false,
  val showPolishStrip: Boolean = true,
)

class KeyboardPrefs(context: Context) {
  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _settings = MutableStateFlow(readSettings())
  val settings: StateFlow<KeyboardSettings> = _settings.asStateFlow()

  fun current(): KeyboardSettings = readSettings()

  fun setThemeMode(mode: KeyboardThemeMode) {
    prefs.edit().putString(KEY_THEME, mode.key).apply()
    _settings.value = readSettings()
  }

  fun setHeightMode(mode: KeyboardHeightMode) {
    prefs.edit().putString(KEY_HEIGHT, mode.key).apply()
    _settings.value = readSettings()
  }

  fun setAccentColorHex(hex: String) {
    prefs.edit().putString(KEY_ACCENT, hex).apply()
    _settings.value = readSettings()
  }

  fun setCornerRadiusDp(radius: Int) {
    prefs.edit().putInt(KEY_CORNER_RADIUS, radius.coerceIn(6, 22)).apply()
    _settings.value = readSettings()
  }

  fun setGlassOpacity(opacity: Float) {
    prefs.edit().putFloat(KEY_GLASS_OPACITY, opacity.coerceIn(0.35f, 1.0f)).apply()
    _settings.value = readSettings()
  }

  fun setBorderGlow(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_BORDER_GLOW, enabled).apply()
    _settings.value = readSettings()
  }

  fun setKeyFontSizeSp(sizeSp: Int) {
    prefs.edit().putInt(KEY_FONT_SIZE, sizeSp.coerceIn(15, 24)).apply()
    _settings.value = readSettings()
  }

  fun setKeySpacingDp(spacingDp: Int) {
    prefs.edit().putInt(KEY_SPACING, spacingDp.coerceIn(1, 6)).apply()
    _settings.value = readSettings()
  }

  fun setSpacebarLabel(label: String) {
    prefs.edit().putString(KEY_SPACEBAR_LABEL, label.take(18)).apply()
    _settings.value = readSettings()
  }

  fun setShowKeyPopup(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_SHOW_POPUP, enabled).apply()
    _settings.value = readSettings()
  }

  fun setHapticsEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_HAPTICS, enabled).apply()
    _settings.value = readSettings()
  }

  fun setSoundEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_SOUND, enabled).apply()
    _settings.value = readSettings()
  }

  fun setShowNumberRow(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_NUMBER_ROW, enabled).apply()
    _settings.value = readSettings()
  }

  fun setShowPolishStrip(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_POLISH_STRIP, enabled).apply()
    _settings.value = readSettings()
  }

  fun resetToIos27Defaults() {
    prefs.edit()
      .putString(KEY_THEME, KeyboardThemeMode.GLASS_LIGHT.key)
      .putString(KEY_HEIGHT, KeyboardHeightMode.NORMAL.key)
      .putString(KEY_ACCENT, KeyboardAccentPresets.IOS_BLUE)
      .putInt(KEY_CORNER_RADIUS, 14)
      .putFloat(KEY_GLASS_OPACITY, 0.86f)
      .putBoolean(KEY_BORDER_GLOW, true)
      .putInt(KEY_FONT_SIZE, 20)
      .putInt(KEY_SPACING, 3)
      .putString(KEY_SPACEBAR_LABEL, "spacja")
      .putBoolean(KEY_SHOW_POPUP, true)
      .putBoolean(KEY_HAPTICS, true)
      .putBoolean(KEY_SOUND, false)
      .putBoolean(KEY_NUMBER_ROW, false)
      .putBoolean(KEY_POLISH_STRIP, true)
      .apply()
    _settings.value = readSettings()
  }

  private fun readSettings(): KeyboardSettings = KeyboardSettings(
    themeMode = KeyboardThemeMode.fromKey(prefs.getString(KEY_THEME, KeyboardThemeMode.GLASS_LIGHT.key)),
    heightMode = KeyboardHeightMode.fromKey(prefs.getString(KEY_HEIGHT, KeyboardHeightMode.NORMAL.key)),
    accentColorHex = prefs.getString(KEY_ACCENT, KeyboardAccentPresets.IOS_BLUE) ?: KeyboardAccentPresets.IOS_BLUE,
    cornerRadiusDp = prefs.getInt(KEY_CORNER_RADIUS, 14).coerceIn(6, 22),
    glassOpacity = prefs.getFloat(KEY_GLASS_OPACITY, 0.86f).coerceIn(0.35f, 1.0f),
    borderGlow = prefs.getBoolean(KEY_BORDER_GLOW, true),
    keyFontSizeSp = prefs.getInt(KEY_FONT_SIZE, 20).coerceIn(15, 24),
    keySpacingDp = prefs.getInt(KEY_SPACING, 3).coerceIn(1, 6),
    spacebarLabel = prefs.getString(KEY_SPACEBAR_LABEL, "spacja") ?: "spacja",
    showKeyPopup = prefs.getBoolean(KEY_SHOW_POPUP, true),
    hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
    soundEnabled = prefs.getBoolean(KEY_SOUND, false),
    showNumberRow = prefs.getBoolean(KEY_NUMBER_ROW, false),
    showPolishStrip = prefs.getBoolean(KEY_POLISH_STRIP, true),
  )

  companion object {
    private const val PREFS_NAME = "fotoemoji_keyboard_prefs"
    private const val KEY_THEME = "theme_mode"
    private const val KEY_HEIGHT = "height_mode"
    private const val KEY_ACCENT = "accent_color_hex"
    private const val KEY_CORNER_RADIUS = "corner_radius_dp"
    private const val KEY_GLASS_OPACITY = "glass_opacity"
    private const val KEY_BORDER_GLOW = "border_glow"
    private const val KEY_FONT_SIZE = "key_font_size_sp"
    private const val KEY_SPACING = "key_spacing_dp"
    private const val KEY_SPACEBAR_LABEL = "spacebar_label"
    private const val KEY_SHOW_POPUP = "show_key_popup"
    private const val KEY_HAPTICS = "haptics_enabled"
    private const val KEY_SOUND = "sound_enabled"
    private const val KEY_NUMBER_ROW = "show_number_row"
    private const val KEY_POLISH_STRIP = "show_polish_strip"
  }
}
