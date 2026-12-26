package com.example.ime

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.InputType
import android.util.LruCache
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import com.example.FotoEmojiApp
import com.example.MainActivity
import com.example.R
import com.example.data.CustomEmojiEntity
import com.example.data.KeyboardPrefs
import com.example.data.KeyboardSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class CustomEmojiImeService : InputMethodService() {

  private enum class KeyboardMode {
    ALPHA,
    SYMBOLS,
    SYMBOLS_ALT,
    EMOJI,
  }

  private enum class EmojiPanelTab {
    CUSTOM_JPG,
    UNICODE,
  }

  private enum class CustomFilter {
    ALL,
    FAVORITES,
    RECENT,
  }

  private enum class ShiftState {
    OFF,
    ON,
    CAPS_LOCK,
  }

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val mainHandler = Handler(Looper.getMainLooper())
  private val bitmapCache = LruCache<String, Bitmap>(48)

  private lateinit var prefs: KeyboardPrefs
  private lateinit var rootContainer: LinearLayout

  private var mode: KeyboardMode = KeyboardMode.ALPHA
  private var emojiTab: EmojiPanelTab = EmojiPanelTab.CUSTOM_JPG
  private var customFilter: CustomFilter = CustomFilter.ALL
  private var shiftState: ShiftState = ShiftState.OFF
  private var lastShiftClickMs: Long = 0L

  private var currentSettings: KeyboardSettings = KeyboardSettings()
  private var currentPalette: ImePalette? = null
  private var customEmojis: List<CustomEmojiEntity> = emptyList()
  private var activePopup: PopupWindow? = null
  private var keyPreviewPopup: PopupWindow? = null

  private var deleteRepeatRunnable: Runnable? = null

  override fun onCreate() {
    super.onCreate()
    prefs = (application as FotoEmojiApp).keyboardPrefs
    currentSettings = prefs.current()
  }

  override fun onCreateInputView(): View {
    currentSettings = prefs.current()
    currentPalette = resolvePalette()

    rootContainer = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT,
      )
    }

    ViewCompat.setOnApplyWindowInsetsListener(rootContainer) { view, insets ->
      val navBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
      view.setPadding(dp(4), dp(6), dp(4), navBottom + dp(4))
      insets
    }

    rebuildKeyboard()
    refreshCustomEmojis()
    return rootContainer
  }

  override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
    super.onStartInputView(info, restarting)
    dismissPopup()
    dismissKeyPreview()
    currentSettings = prefs.current()
    currentPalette = resolvePalette()
    shiftState = if (shouldAutoCap(info)) ShiftState.ON else ShiftState.OFF
    if (mode == KeyboardMode.EMOJI) {
      refreshCustomEmojis()
    }
    rebuildKeyboard()
  }

  override fun onFinishInputView(finishingInput: Boolean) {
    super.onFinishInputView(finishingInput)
    dismissPopup()
    dismissKeyPreview()
    stopDeleteRepeat()
  }

  override fun onDestroy() {
    dismissPopup()
    dismissKeyPreview()
    stopDeleteRepeat()
    serviceScope.cancel()
    bitmapCache.evictAll()
    super.onDestroy()
  }

  private fun resolvePalette(): ImePalette = KeyboardThemePalette.resolve(
    context = this,
    mode = currentSettings.themeMode,
    accentHex = currentSettings.accentColorHex,
    glassOpacity = currentSettings.glassOpacity,
  )

  private fun refreshCustomEmojis() {
    val repo = (application as FotoEmojiApp).repository
    serviceScope.launch {
      val list = when (customFilter) {
        CustomFilter.ALL -> repo.getAllNow()
        CustomFilter.FAVORITES -> repo.getFavoritesNow()
        CustomFilter.RECENT -> repo.getRecentNow()
      }
      customEmojis = list
      if (mode == KeyboardMode.EMOJI && emojiTab == EmojiPanelTab.CUSTOM_JPG) {
        rebuildKeyboard()
      }
    }
  }

  private fun rebuildKeyboard() {
    if (!::rootContainer.isInitialized) return
    val palette = currentPalette ?: resolvePalette()
    rootContainer.background = createGlassBackdropDrawable(palette)
    rootContainer.removeAllViews()

    rootContainer.addView(buildTopGlassBar(palette))

    when (mode) {
      KeyboardMode.ALPHA -> buildAlphaKeyboard(palette)
      KeyboardMode.SYMBOLS -> buildSymbolsKeyboard(palette, alt = false)
      KeyboardMode.SYMBOLS_ALT -> buildSymbolsKeyboard(palette, alt = true)
      KeyboardMode.EMOJI -> buildEmojiPanel(palette)
    }
  }

  private fun buildTopGlassBar(palette: ImePalette): View {
    val bar = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
      background = createFloatingPillBg(palette.toolbarBg, palette.outerBorder, 20)
      setPadding(dp(6), dp(4), dp(6), dp(4))
      layoutParams = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        dp(42),
      ).apply {
        setMargins(dp(4), dp(2), dp(4), dp(6))
      }
    }

    val isEmoji = mode == KeyboardMode.EMOJI
    bar.addView(
      buildToolbarButton(
        label = "JPG",
        selected = isEmoji && emojiTab == EmojiPanelTab.CUSTOM_JPG,
        palette = palette,
      ) {
        feedback()
        mode = KeyboardMode.EMOJI
        emojiTab = EmojiPanelTab.CUSTOM_JPG
        refreshCustomEmojis()
        rebuildKeyboard()
      }
    )

    bar.addView(
      buildToolbarButton(
        label = "😊",
        selected = isEmoji && emojiTab == EmojiPanelTab.UNICODE,
        palette = palette,
      ) {
        feedback()
        mode = KeyboardMode.EMOJI
        emojiTab = EmojiPanelTab.UNICODE
        rebuildKeyboard()
      }
    )

    if (mode == KeyboardMode.ALPHA && currentSettings.showPolishStrip) {
      val scroll = HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
          marginStart = dp(4)
          marginEnd = dp(4)
        }
      }
      val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
      }
      UnicodeEmojiData.polishDiacritics.forEach { ch ->
        val display = if (shiftState != ShiftState.OFF) ch.uppercase() else ch
        val btn = TextView(this).apply {
          text = display
          setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
          setTextColor(palette.keyText)
          gravity = Gravity.CENTER
          background = createPillDrawable(Color.TRANSPARENT, palette.keyPressedBg, 14)
          layoutParams = LinearLayout.LayoutParams(dp(34), dp(32)).apply {
            marginEnd = dp(2)
          }
          setOnClickListener {
            feedback()
            commitLetter(ch)
          }
        }
        row.addView(btn)
      }
      scroll.addView(row)
      bar.addView(scroll)
    } else {
      bar.addView(View(this).apply {
        layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
      })
    }

    bar.addView(
      buildToolbarButton(label = "+", selected = false, palette = palette, bold = true) {
        feedback()
        openAppToAddJpg()
      }
    )

    bar.addView(
      buildToolbarButton(label = "🌐", selected = false, palette = palette) {
        feedback()
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
      }
    )

    return bar
  }

  private fun buildToolbarButton(
    label: String,
    selected: Boolean,
    palette: ImePalette,
    bold: Boolean = false,
    onClick: () -> Unit,
  ): TextView = TextView(this).apply {
    text = label
    setTextSize(TypedValue.COMPLEX_UNIT_SP, if (bold) 18f else 13f)
    typeface = if (selected || bold) Typeface.DEFAULT_BOLD else Typeface.create("sans-serif-medium", Typeface.NORMAL)
    setTextColor(if (selected) palette.chipSelectedText else palette.keyText)
    gravity = Gravity.CENTER
    background = createPillDrawable(
      if (selected) palette.chipSelectedBg else palette.chipBg,
      palette.keyPressedBg,
      15,
    )
    setPadding(dp(10), 0, dp(10), 0)
    layoutParams = LinearLayout.LayoutParams(
      ViewGroup.LayoutParams.WRAP_CONTENT,
      dp(30),
    ).apply {
      marginEnd = dp(4)
    }
    minWidth = dp(36)
    setOnClickListener { onClick() }
  }

  private fun buildAlphaKeyboard(palette: ImePalette) {
    val keyHeight = dp(currentSettings.heightMode.rowHeightDp)
    val gap = dp(currentSettings.keySpacingDp)

    if (currentSettings.showNumberRow) {
      val digits = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
      rootContainer.addView(buildCharRow(digits, dp(36), palette, sidePadDp = 3, isDigitRow = true))
    }

    val row1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
    val row2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
    val row3 = listOf("z", "x", "c", "v", "b", "n", "m")

    rootContainer.addView(buildCharRow(row1, keyHeight, palette, sidePadDp = 3))
    rootContainer.addView(buildCharRow(row2, keyHeight, palette, sidePadDp = 18))

    val row3View = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      setPadding(dp(3), gap, dp(3), gap)
      layoutParams = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        keyHeight + gap * 2,
      )
    }

    val shiftLabel = when (shiftState) {
      ShiftState.OFF -> "⇧"
      ShiftState.ON -> "⬆"
      ShiftState.CAPS_LOCK -> "⇪"
    }
    val shiftBg = if (shiftState == ShiftState.OFF) palette.specialKeyBg else palette.accentBg
    val shiftTextColor = if (shiftState == ShiftState.OFF) palette.keyText else palette.accentText
    row3View.addView(
      createSpecialKey(shiftLabel, shiftBg, shiftTextColor, palette, 1.48f) {
        feedback()
        val now = System.currentTimeMillis()
        shiftState = when (shiftState) {
          ShiftState.OFF -> ShiftState.ON
          ShiftState.ON -> if (now - lastShiftClickMs < 350L) ShiftState.CAPS_LOCK else ShiftState.OFF
          ShiftState.CAPS_LOCK -> ShiftState.OFF
        }
        lastShiftClickMs = now
        rebuildKeyboard()
      }
    )

    row3.forEach { ch ->
      row3View.addView(createLetterKey(ch, palette))
    }

    row3View.addView(createBackspaceKey(palette, 1.48f))
    rootContainer.addView(row3View)

    rootContainer.addView(buildBottomRow(keyHeight, palette, modeLabel = "123"))
  }

  private fun buildSymbolsKeyboard(palette: ImePalette, alt: Boolean) {
    val keyHeight = dp(currentSettings.heightMode.rowHeightDp)
    val gap = dp(currentSettings.keySpacingDp)

    val row1 = if (!alt) {
      listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    } else {
      listOf("[", "]", "{", "}", "#", "%", "^", "*", "+", "=")
    }
    val row2 = if (!alt) {
      listOf("-", "/", ":", ";", "(", ")", "zł", "€", "&", "@")
    } else {
      listOf("_", "\\", "|", "~", "<", ">", "£", "¥", "•", "°")
    }
    val row3 = if (!alt) {
      listOf(".", ",", "?", "!", "'", "\"")
    } else {
      listOf("©", "®", "™", "✓", "×", "÷")
    }

    rootContainer.addView(buildCharRow(row1, keyHeight, palette, sidePadDp = 3, isDigitRow = true))
    rootContainer.addView(buildCharRow(row2, keyHeight, palette, sidePadDp = 3, isDigitRow = true))

    val row3View = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      setPadding(dp(3), gap, dp(3), gap)
      layoutParams = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        keyHeight + gap * 2,
      )
    }

    row3View.addView(
      createSpecialKey(
        label = if (!alt) "#+=" else "123",
        bg = palette.specialKeyBg,
        textColor = palette.keyText,
        palette = palette,
        weight = 1.48f,
      ) {
        feedback()
        mode = if (!alt) KeyboardMode.SYMBOLS_ALT else KeyboardMode.SYMBOLS
        rebuildKeyboard()
      }
    )

    row3.forEach { sym ->
      row3View.addView(createSymbolKey(sym, palette))
    }

    row3View.addView(createBackspaceKey(palette, 1.48f))
    rootContainer.addView(row3View)

    rootContainer.addView(buildBottomRow(keyHeight, palette, modeLabel = "ABC"))
  }

  private fun buildBottomRow(keyHeight: Int, palette: ImePalette, modeLabel: String): View {
    val gap = dp(currentSettings.keySpacingDp)
    val bottom = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      setPadding(dp(3), gap, dp(3), dp(6))
      layoutParams = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        keyHeight + gap + dp(6),
      )
    }

    bottom.addView(
      createSpecialKey(modeLabel, palette.specialKeyBg, palette.keyText, palette, 1.38f) {
        feedback()
        mode = if (mode == KeyboardMode.ALPHA) KeyboardMode.SYMBOLS else KeyboardMode.ALPHA
        rebuildKeyboard()
      }
    )

    bottom.addView(
      createSpecialKey("😊", palette.specialKeyBg, palette.keyText, palette, 1.12f) {
        feedback()
        mode = KeyboardMode.EMOJI
        refreshCustomEmojis()
        rebuildKeyboard()
      }
    )

    bottom.addView(
      createSpecialKey(
        label = currentSettings.spacebarLabel.ifBlank { " " },
        bg = palette.keyBg,
        textColor = palette.keySubText,
        palette = palette,
        weight = 4.2f,
        textSizeSp = 14f,
        isSpacebar = true,
      ) {
        feedback()
        currentInputConnection?.commitText(" ", 1)
      }
    )

    bottom.addView(createSymbolKey(".", palette, weight = 0.85f, bg = palette.specialKeyBg))

    bottom.addView(
      createSpecialKey(
        label = enterLabel(),
        bg = palette.accentBg,
        textColor = palette.accentText,
        palette = palette,
        weight = 1.65f,
        textSizeSp = 17f,
        isAccent = true,
      ) {
        feedback()
        performEnterAction()
      }
    )

    return bottom
  }

  private fun buildCharRow(
    chars: List<String>,
    keyHeight: Int,
    palette: ImePalette,
    sidePadDp: Int,
    isDigitRow: Boolean = false,
  ): View {
    val gap = dp(currentSettings.keySpacingDp)
    val row = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      setPadding(dp(sidePadDp), gap, dp(sidePadDp), gap)
      layoutParams = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        keyHeight + gap * 2,
      )
    }
    chars.forEach { ch ->
      row.addView(if (isDigitRow) createSymbolKey(ch, palette) else createLetterKey(ch, palette))
    }
    return row
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun createLetterKey(rawChar: String, palette: ImePalette): View {
    val display = if (shiftState != ShiftState.OFF) rawChar.uppercase() else rawChar
    val accents = UnicodeEmojiData.accentMap[rawChar.firstOrNull()]
    val gap = dp(currentSettings.keySpacingDp)

    val container = FrameLayout(this).apply {
      background = createGlassKeyDrawable(palette.keyBg, palette.keyPressedBg, palette, isAccent = false)
      layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
        marginStart = gap
        marginEnd = gap
      }
      isClickable = true
      isFocusable = false
    }

    val mainText = TextView(this).apply {
      text = display
      setTextSize(TypedValue.COMPLEX_UNIT_SP, currentSettings.keyFontSizeSp.toFloat())
      typeface = Typeface.create("sans-serif", Typeface.NORMAL)
      setTextColor(palette.keyText)
      gravity = Gravity.CENTER
      layoutParams = FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT,
      )
    }
    container.addView(mainText)

    if (!accents.isNullOrEmpty()) {
      val hint = TextView(this).apply {
        text = accents.first().let { if (shiftState != ShiftState.OFF) it.uppercase() else it }
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f)
        setTextColor(palette.keySubText)
        setPadding(0, dp(2), dp(4), 0)
        layoutParams = FrameLayout.LayoutParams(
          ViewGroup.LayoutParams.WRAP_CONTENT,
          ViewGroup.LayoutParams.WRAP_CONTENT,
          Gravity.TOP or Gravity.END,
        )
      }
      container.addView(hint)
    }

    container.setOnTouchListener { view, event ->
      when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
          if (currentSettings.showKeyPopup) {
            showKeyPreview(view, display, palette)
          }
          false
        }
        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
          dismissKeyPreview()
          false
        }
        else -> false
      }
    }

    container.setOnClickListener {
      dismissKeyPreview()
      feedback()
      commitLetter(rawChar)
    }

    if (!accents.isNullOrEmpty()) {
      container.setOnLongClickListener { anchor ->
        dismissKeyPreview()
        feedback()
        showAccentPopup(anchor, accents, palette)
        true
      }
    }

    return container
  }

  private fun createSymbolKey(
    symbol: String,
    palette: ImePalette,
    weight: Float = 1f,
    bg: Int = palette.keyBg,
  ): TextView {
    val gap = dp(currentSettings.keySpacingDp)
    return TextView(this).apply {
      text = symbol
      setTextSize(
        TypedValue.COMPLEX_UNIT_SP,
        if (symbol.length > 1) (currentSettings.keyFontSizeSp - 5).coerceAtLeast(13).toFloat()
        else (currentSettings.keyFontSizeSp - 1).coerceAtLeast(15).toFloat(),
      )
      setTextColor(palette.keyText)
      gravity = Gravity.CENTER
      background = createGlassKeyDrawable(bg, palette.keyPressedBg, palette, isAccent = false)
      layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, weight).apply {
        marginStart = gap
        marginEnd = gap
      }
      setOnClickListener {
        feedback()
        currentInputConnection?.commitText(symbol, 1)
      }
    }
  }

  private fun createSpecialKey(
    label: String,
    bg: Int,
    textColor: Int,
    palette: ImePalette,
    weight: Float,
    textSizeSp: Float = 15f,
    isAccent: Boolean = false,
    isSpacebar: Boolean = false,
    onClick: () -> Unit,
  ): TextView {
    val gap = dp(currentSettings.keySpacingDp)
    return TextView(this).apply {
      text = label
      setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeSp)
      typeface = if (isSpacebar) {
        Typeface.create("sans-serif", Typeface.NORMAL)
      } else {
        Typeface.create("sans-serif-medium", Typeface.NORMAL)
      }
      setTextColor(textColor)
      gravity = Gravity.CENTER
      background = createGlassKeyDrawable(bg, palette.keyPressedBg, palette, isAccent = isAccent)
      layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, weight).apply {
        marginStart = gap
        marginEnd = gap
      }
      setOnClickListener { onClick() }
    }
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun createBackspaceKey(palette: ImePalette, weight: Float): TextView {
    val gap = dp(currentSettings.keySpacingDp)
    return TextView(this).apply {
      text = "⌫"
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
      setTextColor(palette.keyText)
      gravity = Gravity.CENTER
      background = createGlassKeyDrawable(palette.specialKeyBg, palette.keyPressedBg, palette, isAccent = false)
      layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, weight).apply {
        marginStart = gap
        marginEnd = gap
      }
      setOnTouchListener { view, event ->
        when (event.actionMasked) {
          MotionEvent.ACTION_DOWN -> {
            view.isPressed = true
            feedback()
            deleteOneChar()
            startDeleteRepeat()
            true
          }
          MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
            view.isPressed = false
            stopDeleteRepeat()
            true
          }
          else -> false
        }
      }
    }
  }

  private fun buildEmojiPanel(palette: ImePalette) {
    val panelHeight = dp(240)

    if (emojiTab == EmojiPanelTab.CUSTOM_JPG) {
      val filterBar = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(8), dp(2), dp(8), dp(4))
        layoutParams = LinearLayout.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT,
          dp(36),
        )
      }
      listOf(
        CustomFilter.ALL to "Wszystkie",
        CustomFilter.FAVORITES to "★ Ulubione",
        CustomFilter.RECENT to "Ostatnie",
      ).forEach { (filter, label) ->
        val selected = customFilter == filter
        filterBar.addView(TextView(this).apply {
          text = label
          setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
          typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
          setTextColor(if (selected) palette.chipSelectedText else palette.keyText)
          gravity = Gravity.CENTER
          setPadding(dp(12), dp(4), dp(12), dp(4))
          background = createPillDrawable(
            if (selected) palette.chipSelectedBg else palette.chipBg,
            palette.keyPressedBg,
            15,
          )
          layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            dp(28),
          ).apply { marginEnd = dp(6) }
          setOnClickListener {
            feedback()
            customFilter = filter
            refreshCustomEmojis()
          }
        })
      }
      rootContainer.addView(filterBar)

      val scroll = ScrollView(this).apply {
        layoutParams = LinearLayout.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT,
          panelHeight - dp(84),
        )
      }

      if (customEmojis.isEmpty()) {
        val emptyWrap = LinearLayout(this).apply {
          orientation = LinearLayout.VERTICAL
          gravity = Gravity.CENTER
          setPadding(dp(16), dp(22), dp(16), dp(16))
        }
        emptyWrap.addView(TextView(this).apply {
          text = getString(R.string.ime_empty_custom)
          setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
          setTextColor(palette.keySubText)
          gravity = Gravity.CENTER
        })
        emptyWrap.addView(TextView(this).apply {
          text = "+ Dodaj zdjęcie JPG"
          setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
          typeface = Typeface.DEFAULT_BOLD
          setTextColor(palette.accentText)
          gravity = Gravity.CENTER
          setPadding(dp(18), dp(10), dp(18), dp(10))
          background = createPillDrawable(palette.accentBg, palette.keyPressedBg, 18)
          layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
          ).apply { topMargin = dp(12) }
          setOnClickListener {
            feedback()
            openAppToAddJpg()
          }
        })
        scroll.addView(emptyWrap)
      } else {
        val grid = GridLayout(this).apply {
          columnCount = 5
          setPadding(dp(6), dp(4), dp(6), dp(8))
          layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
          )
        }
        val tileSize = (resources.displayMetrics.widthPixels - dp(60)) / 5
        customEmojis.forEach { entity ->
          val itemFrame = FrameLayout(this).apply {
            background = createGlassKeyDrawable(palette.keyBg, palette.keyPressedBg, palette, isAccent = false)
            setPadding(dp(5), dp(5), dp(5), dp(5))
            layoutParams = GridLayout.LayoutParams().apply {
              width = tileSize
              height = tileSize
              setMargins(dp(4), dp(4), dp(4), dp(4))
            }
          }
          val imageView = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = entity.name
            layoutParams = FrameLayout.LayoutParams(
              ViewGroup.LayoutParams.MATCH_PARENT,
              ViewGroup.LayoutParams.MATCH_PARENT,
            )
          }
          loadThumbnailAsync(entity.filePath, imageView)
          itemFrame.addView(imageView)
          itemFrame.setOnClickListener {
            feedback()
            sendCustomEmoji(entity)
          }
          grid.addView(itemFrame)
        }
        scroll.addView(grid)
      }
      rootContainer.addView(scroll)
    } else {
      val scroll = ScrollView(this).apply {
        layoutParams = LinearLayout.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT,
          panelHeight - dp(48),
        )
      }
      val grid = GridLayout(this).apply {
        columnCount = 8
        setPadding(dp(4), dp(6), dp(4), dp(6))
        layoutParams = ViewGroup.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT,
          ViewGroup.LayoutParams.WRAP_CONTENT,
        )
      }
      val cellWidth = (resources.displayMetrics.widthPixels - dp(16)) / 8
      UnicodeEmojiData.allQuickUnicode.forEach { emoji ->
        val tv = TextView(this).apply {
          text = emoji
          setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
          gravity = Gravity.CENTER
          background = createPillDrawable(Color.TRANSPARENT, palette.keyPressedBg, 12)
          layoutParams = GridLayout.LayoutParams().apply {
            width = cellWidth
            height = dp(42)
          }
          setOnClickListener {
            feedback()
            currentInputConnection?.commitText(emoji, 1)
          }
        }
        grid.addView(tv)
      }
      scroll.addView(grid)
      rootContainer.addView(scroll)
    }

    val bottom = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      setPadding(dp(4), dp(4), dp(4), dp(6))
      layoutParams = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        dp(48),
      )
    }
    bottom.addView(
      createSpecialKey("ABC", palette.specialKeyBg, palette.keyText, palette, 1.45f) {
        feedback()
        mode = KeyboardMode.ALPHA
        rebuildKeyboard()
      }
    )
    bottom.addView(
      createSpecialKey("+ JPG", palette.accentBg, palette.accentText, palette, 2.0f, isAccent = true) {
        feedback()
        openAppToAddJpg()
      }
    )
    bottom.addView(
      createSpecialKey(currentSettings.spacebarLabel.ifBlank { " " }, palette.keyBg, palette.keySubText, palette, 2.8f, textSizeSp = 13f, isSpacebar = true) {
        feedback()
        currentInputConnection?.commitText(" ", 1)
      }
    )
    bottom.addView(createBackspaceKey(palette, 1.45f))
    rootContainer.addView(bottom)
  }

  private fun showKeyPreview(anchor: View, label: String, palette: ImePalette) {
    dismissKeyPreview()
    val bubble = TextView(this).apply {
      text = label
      setTextSize(TypedValue.COMPLEX_UNIT_SP, (currentSettings.keyFontSizeSp + 9).toFloat())
      typeface = Typeface.create("sans-serif", Typeface.NORMAL)
      setTextColor(palette.keyText)
      gravity = Gravity.CENTER
      background = createFloatingPillBg(
        color = palette.keyBg,
        borderColor = if (currentSettings.borderGlow) palette.keyBorderLight else palette.divider,
        radiusDp = (currentSettings.cornerRadiusDp + 4).coerceAtMost(24),
      )
      elevation = dp(10).toFloat()
      layoutParams = ViewGroup.LayoutParams(dp(50), dp(54))
    }

    val popup = PopupWindow(bubble, dp(50), dp(54), false).apply {
      setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
      isTouchable = false
    }

    val xOff = (anchor.width - dp(50)) / 2
    val yOff = -(anchor.height + dp(62))
    runCatching { popup.showAsDropDown(anchor, xOff, yOff) }
    keyPreviewPopup = popup
  }

  private fun dismissKeyPreview() {
    runCatching { keyPreviewPopup?.dismiss() }
    keyPreviewPopup = null
  }

  private fun showAccentPopup(anchor: View, accents: List<String>, palette: ImePalette) {
    dismissPopup()
    val popupLayout = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      setPadding(dp(5), dp(5), dp(5), dp(5))
      background = createFloatingPillBg(palette.keyBg, palette.keyBorderLight, 18)
      elevation = dp(12).toFloat()
    }
    accents.forEach { accent ->
      val tv = TextView(this).apply {
        text = if (shiftState != ShiftState.OFF) accent.uppercase() else accent
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f)
        setTextColor(palette.keyText)
        gravity = Gravity.CENTER
        background = createPillDrawable(Color.TRANSPARENT, palette.keyPressedBg, 14)
        layoutParams = LinearLayout.LayoutParams(dp(44), dp(46))
        setOnClickListener {
          feedback()
          commitLetter(accent)
          dismissPopup()
        }
      }
      popupLayout.addView(tv)
    }

    val popup = PopupWindow(
      popupLayout,
      ViewGroup.LayoutParams.WRAP_CONTENT,
      ViewGroup.LayoutParams.WRAP_CONTENT,
      false,
    ).apply {
      setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
      isOutsideTouchable = true
    }

    popupLayout.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
    val xOff = (anchor.width - popupLayout.measuredWidth) / 2
    val yOff = -(anchor.height + popupLayout.measuredHeight + dp(8))
    popup.showAsDropDown(anchor, xOff, yOff)
    activePopup = popup
  }

  private fun dismissPopup() {
    runCatching { activePopup?.dismiss() }
    activePopup = null
  }

  private fun sendCustomEmoji(entity: CustomEmojiEntity) {
    val file = File(entity.filePath)
    if (!file.exists()) {
      Toast.makeText(this, getString(R.string.ime_send_error), Toast.LENGTH_SHORT).show()
      return
    }

    val contentUri = runCatching {
      FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
    }.getOrNull() ?: run {
      Toast.makeText(this, getString(R.string.ime_send_error), Toast.LENGTH_SHORT).show()
      return
    }

    val editorInfo = currentInputEditorInfo
    val inputConnection = currentInputConnection
    val mimeTypes = if (editorInfo != null) EditorInfoCompat.getContentMimeTypes(editorInfo) else emptyArray()
    val supportsMime = mimeTypes.any { accepted ->
      ClipDescription.compareMimeTypes(entity.mimeType, accepted) ||
        ClipDescription.compareMimeTypes("image/*", accepted)
    }

    if (supportsMime && inputConnection != null && editorInfo != null) {
      val description = ClipDescription(entity.name, arrayOf(entity.mimeType))
      val contentInfo = InputContentInfoCompat(contentUri, description, null)
      val flags = InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
      val committed = runCatching {
        InputConnectionCompat.commitContent(inputConnection, editorInfo, contentInfo, flags, null)
      }.getOrDefault(false)

      if (committed) {
        val repo = (application as FotoEmojiApp).repository
        serviceScope.launch { repo.recordUsage(entity.id) }
        return
      }
    }

    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    val clip = ClipData.newUri(contentResolver, entity.name, contentUri)
    clipboard?.setPrimaryClip(clip)
    Toast.makeText(this, getString(R.string.ime_copied_fallback), Toast.LENGTH_SHORT).show()
  }

  private fun loadThumbnailAsync(path: String, target: ImageView) {
    val cached = bitmapCache.get(path)
    if (cached != null && !cached.isRecycled) {
      target.setImageBitmap(cached)
      return
    }
    target.tag = path
    serviceScope.launch {
      val bmp = withContext(Dispatchers.IO) {
        runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
      }
      if (bmp != null) {
        bitmapCache.put(path, bmp)
        if (target.tag == path) target.setImageBitmap(bmp)
      }
    }
  }

  private fun commitLetter(raw: String) {
    val text = if (shiftState != ShiftState.OFF) raw.uppercase() else raw
    currentInputConnection?.commitText(text, 1)
    if (shiftState == ShiftState.ON) {
      shiftState = ShiftState.OFF
      rebuildKeyboard()
    }
  }

  private fun deleteOneChar() {
    val ic = currentInputConnection ?: return
    val selected = ic.getSelectedText(0)
    if (!selected.isNullOrEmpty()) {
      ic.commitText("", 1)
    } else {
      ic.deleteSurroundingText(1, 0)
    }
  }

  private fun startDeleteRepeat() {
    stopDeleteRepeat()
    val runnable = object : Runnable {
      override fun run() {
        deleteOneChar()
        mainHandler.postDelayed(this, 65L)
      }
    }
    deleteRepeatRunnable = runnable
    mainHandler.postDelayed(runnable, 380L)
  }

  private fun stopDeleteRepeat() {
    deleteRepeatRunnable?.let { mainHandler.removeCallbacks(it) }
    deleteRepeatRunnable = null
  }

  private fun performEnterAction() {
    val ic = currentInputConnection ?: return
    val editorInfo = currentInputEditorInfo
    val actionId = editorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_UNSPECIFIED
    val noEnterAction = ((editorInfo?.imeOptions ?: 0) and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0

    if (!noEnterAction && actionId != EditorInfo.IME_ACTION_NONE && actionId != EditorInfo.IME_ACTION_UNSPECIFIED) {
      ic.performEditorAction(actionId)
    } else {
      ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
      ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
    }
  }

  private fun enterLabel(): String {
    val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
    return when (action) {
      EditorInfo.IME_ACTION_SEARCH -> "⌕"
      EditorInfo.IME_ACTION_SEND -> "➤"
      EditorInfo.IME_ACTION_GO -> "→"
      EditorInfo.IME_ACTION_DONE -> "✓"
      else -> "↵"
    }
  }

  private fun shouldAutoCap(info: EditorInfo?): Boolean {
    val inputType = info?.inputType ?: return false
    return (inputType and InputType.TYPE_TEXT_FLAG_CAP_SENTENCES) != 0 ||
      (inputType and InputType.TYPE_TEXT_FLAG_CAP_WORDS) != 0
  }

  private fun openAppToAddJpg() {
    val intent = Intent(this, MainActivity::class.java).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
      putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_LIBRARY)
      putExtra(MainActivity.EXTRA_LAUNCH_PICKER, true)
    }
    runCatching { startActivity(intent) }
  }

  private fun feedback() {
    if (currentSettings.hapticsEnabled) {
      rootContainer.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
      runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
          @Suppress("DEPRECATION")
          getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          vibrator?.vibrate(VibrationEffect.createOneShot(12L, VibrationEffect.DEFAULT_AMPLITUDE))
        }
      }
    }
    if (currentSettings.soundEnabled) {
      runCatching {
        val audio = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        audio?.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.45f)
      }
    }
  }

  private fun createGlassBackdropDrawable(palette: ImePalette): Drawable {
    val radius = dp(24).toFloat()
    val bg = GradientDrawable(
      GradientDrawable.Orientation.TOP_BOTTOM,
      intArrayOf(palette.bgTop, palette.bgBottom),
    ).apply {
      cornerRadii = floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f)
      if (currentSettings.borderGlow) {
        setStroke(dp(1), palette.outerBorder)
      }
    }
    return bg
  }

  private fun createFloatingPillBg(color: Int, borderColor: Int, radiusDp: Int): GradientDrawable =
    GradientDrawable().apply {
      shape = GradientDrawable.RECTANGLE
      cornerRadius = dp(radiusDp).toFloat()
      setColor(color)
      if (currentSettings.borderGlow) {
        setStroke(dp(1), borderColor)
      }
    }

  private fun createGlassKeyDrawable(
    normalColor: Int,
    pressedColor: Int,
    palette: ImePalette,
    isAccent: Boolean,
  ): StateListDrawable {
    val r = dp(currentSettings.cornerRadiusDp).toFloat()

    // Subtle bottom shadow layer for floating iOS 27 Liquid Glass depth
    val shadowLayer = GradientDrawable().apply {
      shape = GradientDrawable.RECTANGLE
      cornerRadius = r
      setColor(palette.keyShadow)
    }
    val faceLayer = GradientDrawable().apply {
      shape = GradientDrawable.RECTANGLE
      cornerRadius = r
      setColor(normalColor)
      if (currentSettings.borderGlow && !isAccent) {
        setStroke(dp(1), palette.keyBorderLight)
      }
    }
    val normal = LayerDrawable(arrayOf(shadowLayer, faceLayer)).apply {
      setLayerInset(0, 0, dp(2), 0, 0)
      setLayerInset(1, 0, 0, 0, dp(1))
    }

    val pressed = GradientDrawable().apply {
      shape = GradientDrawable.RECTANGLE
      cornerRadius = r
      setColor(if (isAccent) palette.accentBg else pressedColor)
      alpha = if (isAccent) 215 else 255
    }

    return StateListDrawable().apply {
      addState(intArrayOf(android.R.attr.state_pressed), pressed)
      addState(intArrayOf(), normal)
    }
  }

  private fun createPillDrawable(normalColor: Int, pressedColor: Int, radiusDp: Int): StateListDrawable {
    val normal = GradientDrawable().apply {
      shape = GradientDrawable.RECTANGLE
      cornerRadius = dp(radiusDp).toFloat()
      setColor(normalColor)
    }
    val pressed = GradientDrawable().apply {
      shape = GradientDrawable.RECTANGLE
      cornerRadius = dp(radiusDp).toFloat()
      setColor(pressedColor)
    }
    return StateListDrawable().apply {
      addState(intArrayOf(android.R.attr.state_pressed), pressed)
      addState(intArrayOf(), normal)
    }
  }

  private fun dp(value: Int): Int =
    TypedValue.applyDimension(
      TypedValue.COMPLEX_UNIT_DIP,
      value.toFloat(),
      resources.displayMetrics,
    ).toInt()
}
