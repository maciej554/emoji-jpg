package com.example.ime

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import com.example.data.KeyboardAccentPresets
import com.example.data.KeyboardThemeMode
import kotlin.math.roundToInt

data class ImePalette(
  val bgTop: Int,
  val bgBottom: Int,
  val keyBg: Int,
  val keyPressedBg: Int,
  val keyText: Int,
  val keySubText: Int,
  val specialKeyBg: Int,
  val accentBg: Int,
  val accentText: Int,
  val toolbarBg: Int,
  val chipSelectedBg: Int,
  val chipSelectedText: Int,
  val chipBg: Int,
  val divider: Int,
  val keyBorderLight: Int,
  val keyShadow: Int,
  val outerBorder: Int,
  val isDark: Boolean,
)

object KeyboardThemePalette {
  fun resolve(
    context: Context,
    mode: KeyboardThemeMode,
    accentHex: String = KeyboardAccentPresets.IOS_BLUE,
    glassOpacity: Float = 0.86f,
  ): ImePalette {
    val systemDark = (context.resources.configuration.uiMode and
      Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    val parsedAccent = runCatching { Color.parseColor(accentHex) }
      .getOrDefault(Color.parseColor(KeyboardAccentPresets.IOS_BLUE))

    val base = when (mode) {
      KeyboardThemeMode.GLASS_LIGHT -> glassLight(parsedAccent)
      KeyboardThemeMode.GLASS_DARK -> glassDark(parsedAccent)
      KeyboardThemeMode.SYSTEM -> if (systemDark) glassDark(parsedAccent) else glassLight(parsedAccent)
      KeyboardThemeMode.OCEAN -> ocean(parsedAccent)
      KeyboardThemeMode.LAVENDER -> lavender(parsedAccent)
      KeyboardThemeMode.CORAL -> coral(parsedAccent)
      KeyboardThemeMode.MINT -> mint(parsedAccent)
      KeyboardThemeMode.OLED -> oled(parsedAccent)
    }

    val keyAlpha = (glassOpacity.coerceIn(0.35f, 1f) * 255f).roundToInt()
    val specialAlpha = ((glassOpacity * 0.88f).coerceIn(0.30f, 0.96f) * 255f).roundToInt()

    return base.copy(
      keyBg = withAlpha(base.keyBg, keyAlpha),
      specialKeyBg = withAlpha(base.specialKeyBg, specialAlpha),
      chipBg = withAlpha(base.chipBg, specialAlpha),
      toolbarBg = withAlpha(base.toolbarBg, (glassOpacity.coerceIn(0.45f, 0.95f) * 210f).roundToInt()),
    )
  }

  private fun withAlpha(color: Int, alpha: Int): Int =
    Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

  private fun glassLight(accent: Int) = ImePalette(
    bgTop = Color.parseColor("#E6EAF2"),
    bgBottom = Color.parseColor("#D4DBE8"),
    keyBg = Color.parseColor("#FFFFFF"),
    keyPressedBg = Color.parseColor("#D8E6FF"),
    keyText = Color.parseColor("#111318"),
    keySubText = Color.parseColor("#5C6373"),
    specialKeyBg = Color.parseColor("#C2CAD8"),
    accentBg = accent,
    accentText = Color.WHITE,
    toolbarBg = Color.parseColor("#F0F3F9"),
    chipSelectedBg = accent,
    chipSelectedText = Color.WHITE,
    chipBg = Color.parseColor("#DCE2EC"),
    divider = Color.parseColor("#C2C9D6"),
    keyBorderLight = Color.parseColor("#D9FFFFFF"),
    keyShadow = Color.parseColor("#24111827"),
    outerBorder = Color.parseColor("#B8FFFFFF"),
    isDark = false,
  )

  private fun glassDark(accent: Int) = ImePalette(
    bgTop = Color.parseColor("#262A36"),
    bgBottom = Color.parseColor("#171923"),
    keyBg = Color.parseColor("#474C5E"),
    keyPressedBg = Color.parseColor("#656C85"),
    keyText = Color.parseColor("#F8FAFF"),
    keySubText = Color.parseColor("#B3B9CA"),
    specialKeyBg = Color.parseColor("#313545"),
    accentBg = accent,
    accentText = Color.WHITE,
    toolbarBg = Color.parseColor("#2B2F3E"),
    chipSelectedBg = accent,
    chipSelectedText = Color.WHITE,
    chipBg = Color.parseColor("#383D4F"),
    divider = Color.parseColor("#40465A"),
    keyBorderLight = Color.parseColor("#44FFFFFF"),
    keyShadow = Color.parseColor("#66000000"),
    outerBorder = Color.parseColor("#38FFFFFF"),
    isDark = true,
  )

  private fun ocean(accent: Int) = ImePalette(
    bgTop = Color.parseColor("#D6EEFF"),
    bgBottom = Color.parseColor("#B4DAFA"),
    keyBg = Color.parseColor("#F5FBFF"),
    keyPressedBg = Color.parseColor("#B9E0FF"),
    keyText = Color.parseColor("#0A2540"),
    keySubText = Color.parseColor("#4A6B8A"),
    specialKeyBg = Color.parseColor("#A7CEF0"),
    accentBg = accent,
    accentText = Color.WHITE,
    toolbarBg = Color.parseColor("#E3F3FF"),
    chipSelectedBg = accent,
    chipSelectedText = Color.WHITE,
    chipBg = Color.parseColor("#CBE4F9"),
    divider = Color.parseColor("#A5C9EA"),
    keyBorderLight = Color.parseColor("#E0FFFFFF"),
    keyShadow = Color.parseColor("#220A2540"),
    outerBorder = Color.parseColor("#C8FFFFFF"),
    isDark = false,
  )

  private fun lavender(accent: Int) = ImePalette(
    bgTop = Color.parseColor("#ECE4FF"),
    bgBottom = Color.parseColor("#D5C6FA"),
    keyBg = Color.parseColor("#FBF8FF"),
    keyPressedBg = Color.parseColor("#DFD1FF"),
    keyText = Color.parseColor("#231545"),
    keySubText = Color.parseColor("#63528A"),
    specialKeyBg = Color.parseColor("#C9B8F0"),
    accentBg = accent,
    accentText = Color.WHITE,
    toolbarBg = Color.parseColor("#F3EDFF"),
    chipSelectedBg = accent,
    chipSelectedText = Color.WHITE,
    chipBg = Color.parseColor("#DED1FA"),
    divider = Color.parseColor("#C1AFEC"),
    keyBorderLight = Color.parseColor("#E0FFFFFF"),
    keyShadow = Color.parseColor("#22231545"),
    outerBorder = Color.parseColor("#C8FFFFFF"),
    isDark = false,
  )

  private fun coral(accent: Int) = ImePalette(
    bgTop = Color.parseColor("#FFE7DF"),
    bgBottom = Color.parseColor("#FFD2C4"),
    keyBg = Color.parseColor("#FFF8F5"),
    keyPressedBg = Color.parseColor("#FFC5B3"),
    keyText = Color.parseColor("#3D160C"),
    keySubText = Color.parseColor("#8F4E3F"),
    specialKeyBg = Color.parseColor("#F4C4B5"),
    accentBg = accent,
    accentText = Color.WHITE,
    toolbarBg = Color.parseColor("#FFF0EB"),
    chipSelectedBg = accent,
    chipSelectedText = Color.WHITE,
    chipBg = Color.parseColor("#F9D4C8"),
    divider = Color.parseColor("#E9B9AA"),
    keyBorderLight = Color.parseColor("#DCFFFFFF"),
    keyShadow = Color.parseColor("#24A33317"),
    outerBorder = Color.parseColor("#B8FFFFFF"),
    isDark = false,
  )

  private fun mint(accent: Int) = ImePalette(
    bgTop = Color.parseColor("#DCF9EE"),
    bgBottom = Color.parseColor("#B9ECD9"),
    keyBg = Color.parseColor("#F6FFFB"),
    keyPressedBg = Color.parseColor("#B9F2DC"),
    keyText = Color.parseColor("#083326"),
    keySubText = Color.parseColor("#3E7060"),
    specialKeyBg = Color.parseColor("#A5DFC9"),
    accentBg = accent,
    accentText = Color.WHITE,
    toolbarBg = Color.parseColor("#E8FCF4"),
    chipSelectedBg = accent,
    chipSelectedText = Color.WHITE,
    chipBg = Color.parseColor("#CAEEE0"),
    divider = Color.parseColor("#A2DAC4"),
    keyBorderLight = Color.parseColor("#E0FFFFFF"),
    keyShadow = Color.parseColor("#20083326"),
    outerBorder = Color.parseColor("#C8FFFFFF"),
    isDark = false,
  )

  private fun oled(accent: Int) = ImePalette(
    bgTop = Color.parseColor("#0A0A0D"),
    bgBottom = Color.parseColor("#000000"),
    keyBg = Color.parseColor("#22232A"),
    keyPressedBg = Color.parseColor("#393B47"),
    keyText = Color.parseColor("#FFFFFF"),
    keySubText = Color.parseColor("#8F94A3"),
    specialKeyBg = Color.parseColor("#16171D"),
    accentBg = accent,
    accentText = Color.WHITE,
    toolbarBg = Color.parseColor("#0F1015"),
    chipSelectedBg = accent,
    chipSelectedText = Color.WHITE,
    chipBg = Color.parseColor("#1E2028"),
    divider = Color.parseColor("#2C2F3A"),
    keyBorderLight = Color.parseColor("#28FFFFFF"),
    keyShadow = Color.parseColor("#88000000"),
    outerBorder = Color.parseColor("#26FFFFFF"),
    isDark = true,
  )
}
