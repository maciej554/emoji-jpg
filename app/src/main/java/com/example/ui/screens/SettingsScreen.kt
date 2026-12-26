package com.example.ui.screens

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.KeyboardAccentPresets
import com.example.data.KeyboardHeightMode
import com.example.data.KeyboardSettings
import com.example.data.KeyboardThemeMode
import com.example.ime.KeyboardThemePalette
import com.example.util.ImeStatusHelper
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
  settings: KeyboardSettings,
  onThemeChange: (KeyboardThemeMode) -> Unit,
  onHeightChange: (KeyboardHeightMode) -> Unit,
  onAccentChange: (String) -> Unit,
  onCornerRadiusChange: (Int) -> Unit,
  onGlassOpacityChange: (Float) -> Unit,
  onBorderGlowChange: (Boolean) -> Unit,
  onKeyFontSizeChange: (Int) -> Unit,
  onKeySpacingChange: (Int) -> Unit,
  onSpacebarLabelChange: (String) -> Unit,
  onShowKeyPopupChange: (Boolean) -> Unit,
  onHapticsChange: (Boolean) -> Unit,
  onSoundChange: (Boolean) -> Unit,
  onNumberRowChange: (Boolean) -> Unit,
  onPolishStripChange: (Boolean) -> Unit,
  onResetIos27: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val palette = KeyboardThemePalette.resolve(
    context = context,
    mode = settings.themeMode,
    accentHex = settings.accentColorHex,
    glassOpacity = settings.glassOpacity,
  )

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 640.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        Column {
          Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = stringResource(R.string.settings_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Live iOS 27 Liquid Glass Mini Keyboard Preview
      item {
        Card(
          shape = RoundedCornerShape(24.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = stringResource(R.string.pref_preview_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "iOS 27 Glass",
                style = MaterialTheme.typography.labelSmall,
                color = Color(palette.accentBg),
                fontWeight = FontWeight.Bold,
              )
            }
            Spacer(Modifier.height(10.dp))
            Ios27GlassKeyboardPreview(
              bgTop = Color(palette.bgTop),
              bgBottom = Color(palette.bgBottom),
              keyBg = Color(palette.keyBg),
              keyText = Color(palette.keyText),
              keyBorderLight = Color(palette.keyBorderLight),
              accentBg = Color(palette.accentBg),
              accentText = Color(palette.accentText),
              specialBg = Color(palette.specialKeyBg),
              toolbarBg = Color(palette.toolbarBg),
              outerBorder = Color(palette.outerBorder),
              settings = settings,
            )
          }
        }
      }

      // Theme & Accent Swatches Card
      item {
        Card(
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Text(
              text = stringResource(R.string.pref_theme_title),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
              listOf(
                KeyboardThemeMode.GLASS_LIGHT to stringResource(R.string.theme_glass_light),
                KeyboardThemeMode.GLASS_DARK to stringResource(R.string.theme_glass_dark),
                KeyboardThemeMode.SYSTEM to stringResource(R.string.theme_system),
                KeyboardThemeMode.OCEAN to stringResource(R.string.theme_ocean),
                KeyboardThemeMode.LAVENDER to stringResource(R.string.theme_lavender),
                KeyboardThemeMode.CORAL to stringResource(R.string.theme_coral),
                KeyboardThemeMode.MINT to stringResource(R.string.theme_mint),
                KeyboardThemeMode.OLED to stringResource(R.string.theme_oled),
              ).forEach { (mode, label) ->
                FilterChip(
                  selected = settings.themeMode == mode,
                  onClick = { onThemeChange(mode) },
                  label = { Text(label) },
                  modifier = Modifier.testTag("theme_chip_${mode.key}"),
                )
              }
            }

            Spacer(Modifier.height(16.dp))
            Text(
              text = stringResource(R.string.pref_accent_title),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(10.dp))
            Row(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
              KeyboardAccentPresets.all.forEach { (hex, label) ->
                val selected = settings.accentColorHex.equals(hex, ignoreCase = true)
                val swatchColor = Color(AndroidColor.parseColor(hex))
                Box(
                  modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (selected) swatchColor.copy(alpha = 0.22f) else Color.Transparent)
                    .clickable { onAccentChange(hex) }
                    .testTag("accent_swatch_${hex.removePrefix("#")}"),
                  contentAlignment = Alignment.Center,
                ) {
                  Box(
                    modifier = Modifier
                      .size(34.dp)
                      .clip(CircleShape)
                      .background(swatchColor)
                      .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.6f),
                        shape = CircleShape,
                      ),
                    contentAlignment = Alignment.Center,
                  ) {
                    if (selected) {
                      Icon(
                        Icons.Default.Check,
                        contentDescription = label,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                }
              }
            }

            Spacer(Modifier.height(16.dp))
            Text(
              text = stringResource(R.string.pref_height_title),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
              listOf(
                KeyboardHeightMode.COMPACT to stringResource(R.string.height_compact),
                KeyboardHeightMode.NORMAL to stringResource(R.string.height_normal),
                KeyboardHeightMode.TALL to stringResource(R.string.height_tall),
              ).forEach { (mode, label) ->
                FilterChip(
                  selected = settings.heightMode == mode,
                  onClick = { onHeightChange(mode) },
                  label = { Text(label) },
                  modifier = Modifier.testTag("height_chip_${mode.key}"),
                )
              }
            }
          }
        }
      }

      // Liquid Glass Geometry & Typography Sliders
      item {
        Card(
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = stringResource(R.string.pref_geometry_title),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            LabeledSlider(
              label = stringResource(R.string.pref_radius_label),
              valueText = "${settings.cornerRadiusDp} dp",
              value = settings.cornerRadiusDp.toFloat(),
              range = 6f..22f,
              steps = 15,
              onValueChange = { onCornerRadiusChange(it.roundToInt()) },
              testTag = "slider_corner_radius",
            )

            LabeledSlider(
              label = stringResource(R.string.pref_opacity_label),
              valueText = "${(settings.glassOpacity * 100).roundToInt()}%",
              value = settings.glassOpacity,
              range = 0.35f..1.0f,
              steps = 0,
              onValueChange = onGlassOpacityChange,
              testTag = "slider_glass_opacity",
            )

            LabeledSlider(
              label = stringResource(R.string.pref_font_size_label),
              valueText = "${settings.keyFontSizeSp} sp",
              value = settings.keyFontSizeSp.toFloat(),
              range = 15f..24f,
              steps = 8,
              onValueChange = { onKeyFontSizeChange(it.roundToInt()) },
              testTag = "slider_font_size",
            )

            LabeledSlider(
              label = stringResource(R.string.pref_spacing_label),
              valueText = "${settings.keySpacingDp} dp",
              value = settings.keySpacingDp.toFloat(),
              range = 1f..6f,
              steps = 4,
              onValueChange = { onKeySpacingChange(it.roundToInt()) },
              testTag = "slider_key_spacing",
            )

            OutlinedTextField(
              value = settings.spacebarLabel,
              onValueChange = onSpacebarLabelChange,
              label = { Text(stringResource(R.string.pref_spacebar_label)) },
              placeholder = { Text(stringResource(R.string.pref_spacebar_placeholder)) },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("input_spacebar_label"),
            )

            OutlinedButton(
              onClick = onResetIos27,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("button_reset_ios27"),
            ) {
              Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text(stringResource(R.string.pref_reset_ios27))
            }
          }
        }
      }

      // Behavior & Glass Effects Toggles
      item {
        Card(
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            SettingToggleRow(
              title = stringResource(R.string.pref_border_glow),
              description = stringResource(R.string.pref_border_glow_desc),
              checked = settings.borderGlow,
              onCheckedChange = onBorderGlowChange,
              testTag = "toggle_border_glow",
            )
            SettingToggleRow(
              title = stringResource(R.string.pref_key_popup),
              description = stringResource(R.string.pref_key_popup_desc),
              checked = settings.showKeyPopup,
              onCheckedChange = onShowKeyPopupChange,
              testTag = "toggle_key_popup",
            )
            SettingToggleRow(
              title = stringResource(R.string.pref_polish_strip),
              description = stringResource(R.string.pref_polish_strip_desc),
              checked = settings.showPolishStrip,
              onCheckedChange = onPolishStripChange,
              testTag = "toggle_polish_strip",
            )
            SettingToggleRow(
              title = stringResource(R.string.pref_number_row),
              description = stringResource(R.string.pref_number_row_desc),
              checked = settings.showNumberRow,
              onCheckedChange = onNumberRowChange,
              testTag = "toggle_number_row",
            )
            SettingToggleRow(
              title = stringResource(R.string.pref_haptics),
              description = stringResource(R.string.pref_haptics_desc),
              checked = settings.hapticsEnabled,
              onCheckedChange = onHapticsChange,
              testTag = "toggle_haptics",
            )
            SettingToggleRow(
              title = stringResource(R.string.pref_sound),
              description = stringResource(R.string.pref_sound_desc),
              checked = settings.soundEnabled,
              onCheckedChange = onSoundChange,
              testTag = "toggle_sound",
            )
          }
        }
      }

      // System Shortcuts
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          FilledTonalButton(
            onClick = { ImeStatusHelper.openDefaultAppsSettings(context) },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("settings_open_default_apps_button"),
          ) {
            Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.pref_open_default_apps))
          }
          FilledTonalButton(
            onClick = { ImeStatusHelper.openInputMethodSettings(context) },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("settings_open_ime_button"),
          ) {
            Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.pref_open_ime_settings))
          }
          FilledTonalButton(
            onClick = { ImeStatusHelper.showInputMethodPicker(context) },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("settings_switch_ime_button"),
          ) {
            Icon(Icons.Default.Keyboard, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.pref_switch_ime))
          }
        }
      }

      item {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.faq_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Spacer(Modifier.height(6.dp))
            Text(
              text = stringResource(R.string.faq_polish_chars),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Text(
              text = stringResource(R.string.faq_formats),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      item { Spacer(Modifier.height(8.dp)) }
    }
  }
}

@Composable
private fun LabeledSlider(
  label: String,
  valueText: String,
  value: Float,
  range: ClosedFloatingPointRange<Float>,
  steps: Int,
  onValueChange: (Float) -> Unit,
  testTag: String,
) {
  Column {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = valueText,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
      )
    }
    Slider(
      value = value,
      onValueChange = onValueChange,
      valueRange = range,
      steps = steps,
      modifier = Modifier.testTag(testTag),
    )
  }
}

@Composable
private fun SettingToggleRow(
  title: String,
  description: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 8.dp),
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = description,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}

@Composable
private fun Ios27GlassKeyboardPreview(
  bgTop: Color,
  bgBottom: Color,
  keyBg: Color,
  keyText: Color,
  keyBorderLight: Color,
  accentBg: Color,
  accentText: Color,
  specialBg: Color,
  toolbarBg: Color,
  outerBorder: Color,
  settings: KeyboardSettings,
) {
  val keyRadius = RoundedCornerShape((settings.cornerRadiusDp * 0.72f).dp)
  val spacing = (settings.keySpacingDp * 0.9f).coerceAtLeast(1f).dp
  val keyHeight = when (settings.heightMode) {
    KeyboardHeightMode.COMPACT -> 26.dp
    KeyboardHeightMode.NORMAL -> 31.dp
    KeyboardHeightMode.TALL -> 36.dp
  }
  val previewFontSize = (settings.keyFontSizeSp * 0.65f).coerceIn(10f, 16f).sp

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 14.dp, bottomEnd = 14.dp))
      .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
      .let {
        if (settings.borderGlow) {
          it.border(
            1.dp,
            outerBorder,
            RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 14.dp, bottomEnd = 14.dp),
          )
        } else it
      }
      .padding(8.dp),
    verticalArrangement = Arrangement.spacedBy(spacing + 2.dp),
  ) {
    // Floating glass top pill bar
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(50))
        .background(toolbarBg)
        .let { if (settings.borderGlow) it.border(1.dp, outerBorder, RoundedCornerShape(50)) else it }
        .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
      Surface(shape = RoundedCornerShape(50), color = accentBg) {
        Text(
          text = "JPG",
          color = accentText,
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
      }
      if (settings.showPolishStrip) {
        listOf("ą", "ć", "ę", "ł", "ń", "ó", "ś", "ź", "ż").forEach { ch ->
          Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Text(text = ch, color = keyText, fontSize = 11.sp)
          }
        }
      } else {
        Spacer(Modifier.weight(1f))
      }
      Text(text = "🌐", fontSize = 12.sp)
    }

    if (settings.showNumberRow) {
      Row(horizontalArrangement = Arrangement.spacedBy(spacing), modifier = Modifier.fillMaxWidth()) {
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").forEach { ch ->
          GlassKeyCell(
            label = ch,
            bg = keyBg,
            textColor = keyText,
            borderColor = keyBorderLight,
            shape = keyRadius,
            showBorder = settings.borderGlow,
            fontSize = 10.sp,
            modifier = Modifier.weight(1f).height(22.dp),
          )
        }
      }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(spacing), modifier = Modifier.fillMaxWidth()) {
      listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p").forEach { ch ->
        GlassKeyCell(
          label = ch,
          bg = keyBg,
          textColor = keyText,
          borderColor = keyBorderLight,
          shape = keyRadius,
          showBorder = settings.borderGlow,
          fontSize = previewFontSize,
          modifier = Modifier.weight(1f).height(keyHeight),
        )
      }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(spacing), modifier = Modifier.fillMaxWidth()) {
      GlassKeyCell(
        label = "123",
        bg = specialBg,
        textColor = keyText,
        borderColor = keyBorderLight,
        shape = keyRadius,
        showBorder = settings.borderGlow,
        fontSize = 10.sp,
        modifier = Modifier.weight(1.35f).height(keyHeight),
      )
      GlassKeyCell(
        label = settings.spacebarLabel.ifBlank { " " },
        bg = keyBg,
        textColor = keyText.copy(alpha = 0.68f),
        borderColor = keyBorderLight,
        shape = keyRadius,
        showBorder = settings.borderGlow,
        fontSize = 11.sp,
        modifier = Modifier.weight(3.8f).height(keyHeight),
      )
      GlassKeyCell(
        label = "↵",
        bg = accentBg,
        textColor = accentText,
        borderColor = Color.Transparent,
        shape = keyRadius,
        showBorder = false,
        fontSize = 13.sp,
        modifier = Modifier.weight(1.5f).height(keyHeight),
      )
    }
  }
}

@Composable
private fun GlassKeyCell(
  label: String,
  bg: Color,
  textColor: Color,
  borderColor: Color,
  shape: RoundedCornerShape,
  showBorder: Boolean,
  fontSize: androidx.compose.ui.unit.TextUnit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .clip(shape)
      .background(bg)
      .let { if (showBorder) it.border(1.dp, borderColor, shape) else it },
    contentAlignment = Alignment.Center,
  ) {
    Text(text = label, color = textColor, fontSize = fontSize)
  }
}
