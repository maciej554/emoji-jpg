package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CustomEmojiEntity
import com.example.ui.MainViewModel
import com.example.ui.screens.EmojiCreatorSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme

private enum class AppTab(val route: String) {
  HOME("home"),
  LIBRARY("library"),
  SETTINGS("settings"),
}

class MainActivity : ComponentActivity() {
  private val viewModel: MainViewModel by viewModels()

  private val pendingTab = mutableStateOf<String?>(null)
  private val pendingPicker = mutableStateOf(false)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    consumeLaunchIntent(intent)

    setContent {
      MyApplicationTheme {
        FotoEmojiRoot(
          viewModel = viewModel,
          pendingTab = pendingTab.value,
          pendingPicker = pendingPicker.value,
          onConsumedIntent = {
            pendingTab.value = null
            pendingPicker.value = false
          },
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    consumeLaunchIntent(intent)
  }

  override fun onWindowFocusChanged(hasFocus: Boolean) {
    super.onWindowFocusChanged(hasFocus)
    if (hasFocus) {
      viewModel.refreshImeStatus()
    }
  }

  private fun consumeLaunchIntent(intent: Intent?) {
    if (intent == null) return
    val openTab = intent.getStringExtra(EXTRA_OPEN_TAB)
    val launchPicker = intent.getBooleanExtra(EXTRA_LAUNCH_PICKER, false)
    if (openTab != null) pendingTab.value = openTab
    if (launchPicker) pendingPicker.value = true
  }

  companion object {
    const val EXTRA_OPEN_TAB = "extra_open_tab"
    const val EXTRA_LAUNCH_PICKER = "extra_launch_picker"
    const val TAB_LIBRARY = "library"
  }
}

@Composable
private fun FotoEmojiRoot(
  viewModel: MainViewModel,
  pendingTab: String?,
  pendingPicker: Boolean,
  onConsumedIntent: () -> Unit,
) {
  var currentTab by remember { mutableStateOf(AppTab.HOME) }
  var pickedUri by remember { mutableStateOf<Uri?>(null) }
  var editingEmoji by remember { mutableStateOf<CustomEmojiEntity?>(null) }

  val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()
  val customEmojis by viewModel.customEmojis.collectAsStateWithLifecycle()
  val keyboardSettings by viewModel.keyboardSettings.collectAsStateWithLifecycle()
  val testMessages by viewModel.testMessages.collectAsStateWithLifecycle()
  val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  val lifecycleOwner = LocalLifecycleOwner.current

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri: Uri? ->
    if (uri != null) {
      editingEmoji = null
      pickedUri = uri
      currentTab = AppTab.LIBRARY
    }
  }

  val launchPicker = {
    photoPickerLauncher.launch(
      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    )
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshImeStatus()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  LaunchedEffect(Unit) {
    viewModel.messages.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  LaunchedEffect(pendingTab, pendingPicker) {
    if (pendingTab == MainActivity.TAB_LIBRARY) {
      currentTab = AppTab.LIBRARY
    }
    if (pendingPicker) {
      launchPicker()
    }
    if (pendingTab != null || pendingPicker) {
      onConsumedIntent()
    }
  }

  BackHandler(enabled = currentTab != AppTab.HOME) {
    currentTab = AppTab.HOME
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      containerColor = MaterialTheme.colorScheme.background,
      floatingActionButton = {
        if (currentTab == AppTab.LIBRARY) {
          ExtendedFloatingActionButton(
            onClick = launchPicker,
            shape = RoundedCornerShape(18.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            icon = {
              Icon(
                Icons.Default.AddPhotoAlternate,
                contentDescription = stringResource(R.string.cd_add_jpg),
              )
            },
            text = { Text(stringResource(R.string.fab_add_jpg)) },
            modifier = Modifier.testTag("fab_add_jpg"),
          )
        }
      },
      bottomBar = {
        if (!useRail) {
          NavigationBar {
            NavigationBarItem(
              selected = currentTab == AppTab.HOME,
              onClick = { currentTab = AppTab.HOME },
              icon = {
                Icon(
                  imageVector = if (currentTab == AppTab.HOME) Icons.Filled.Keyboard else Icons.Outlined.Keyboard,
                  contentDescription = stringResource(R.string.nav_home),
                )
              },
              label = { Text(stringResource(R.string.nav_home)) },
              modifier = Modifier.testTag("nav_tab_home"),
            )
            NavigationBarItem(
              selected = currentTab == AppTab.LIBRARY,
              onClick = { currentTab = AppTab.LIBRARY },
              icon = {
                Icon(
                  imageVector = if (currentTab == AppTab.LIBRARY) Icons.Filled.Collections else Icons.Outlined.Collections,
                  contentDescription = stringResource(R.string.nav_library),
                )
              },
              label = { Text(stringResource(R.string.nav_library)) },
              modifier = Modifier.testTag("nav_tab_library"),
            )
            NavigationBarItem(
              selected = currentTab == AppTab.SETTINGS,
              onClick = { currentTab = AppTab.SETTINGS },
              icon = {
                Icon(
                  imageVector = if (currentTab == AppTab.SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings,
                  contentDescription = stringResource(R.string.nav_settings),
                )
              },
              label = { Text(stringResource(R.string.nav_settings)) },
              modifier = Modifier.testTag("nav_tab_settings"),
            )
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useRail) {
          NavigationRail {
            NavigationRailItem(
              selected = currentTab == AppTab.HOME,
              onClick = { currentTab = AppTab.HOME },
              icon = {
                Icon(
                  imageVector = if (currentTab == AppTab.HOME) Icons.Filled.Keyboard else Icons.Outlined.Keyboard,
                  contentDescription = stringResource(R.string.nav_home),
                )
              },
              label = { Text(stringResource(R.string.nav_home)) },
            )
            NavigationRailItem(
              selected = currentTab == AppTab.LIBRARY,
              onClick = { currentTab = AppTab.LIBRARY },
              icon = {
                Icon(
                  imageVector = if (currentTab == AppTab.LIBRARY) Icons.Filled.Collections else Icons.Outlined.Collections,
                  contentDescription = stringResource(R.string.nav_library),
                )
              },
              label = { Text(stringResource(R.string.nav_library)) },
            )
            NavigationRailItem(
              selected = currentTab == AppTab.SETTINGS,
              onClick = { currentTab = AppTab.SETTINGS },
              icon = {
                Icon(
                  imageVector = if (currentTab == AppTab.SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings,
                  contentDescription = stringResource(R.string.nav_settings),
                )
              },
              label = { Text(stringResource(R.string.nav_settings)) },
            )
          }
        }

        Crossfade(targetState = currentTab, label = "tab_crossfade", modifier = Modifier.weight(1f)) { tab ->
          when (tab) {
            AppTab.HOME -> HomeScreen(
              imeStatus = imeStatus,
              customEmojis = customEmojis,
              testMessages = testMessages,
              onOpenLibrary = { currentTab = AppTab.LIBRARY },
              onAddJpgClick = launchPicker,
              onTestImageReceived = viewModel::addTestImageMessage,
              onTestTextSubmitted = viewModel::addTestTextMessage,
              onClearTestMessages = viewModel::clearTestMessages,
            )

            AppTab.LIBRARY -> LibraryScreen(
              emojis = customEmojis,
              onAddJpgClick = launchPicker,
              onEmojiClick = { emoji ->
                pickedUri = null
                editingEmoji = emoji
              },
              onToggleFavorite = viewModel::toggleFavorite,
            )

            AppTab.SETTINGS -> SettingsScreen(
              settings = keyboardSettings,
              onThemeChange = viewModel::setThemeMode,
              onHeightChange = viewModel::setHeightMode,
              onAccentChange = viewModel::setAccentColorHex,
              onCornerRadiusChange = viewModel::setCornerRadiusDp,
              onGlassOpacityChange = viewModel::setGlassOpacity,
              onBorderGlowChange = viewModel::setBorderGlow,
              onKeyFontSizeChange = viewModel::setKeyFontSizeSp,
              onKeySpacingChange = viewModel::setKeySpacingDp,
              onSpacebarLabelChange = viewModel::setSpacebarLabel,
              onShowKeyPopupChange = viewModel::setShowKeyPopup,
              onHapticsChange = viewModel::setHapticsEnabled,
              onSoundChange = viewModel::setSoundEnabled,
              onNumberRowChange = viewModel::setShowNumberRow,
              onPolishStripChange = viewModel::setShowPolishStrip,
              onResetIos27 = viewModel::resetToIos27Defaults,
            )
          }
        }
      }
    }
  }

  if (pickedUri != null || editingEmoji != null) {
    val activeExisting = editingEmoji
    val activeUri = pickedUri

    EmojiCreatorSheet(
      sourceUri = activeUri,
      existingEmoji = activeExisting,
      isSaving = isSaving,
      onDismiss = {
        if (!isSaving) {
          pickedUri = null
          editingEmoji = null
        }
      },
      onSave = { name, category, shape, size, favorite ->
        if (activeUri != null) {
          viewModel.addCustomEmoji(
            uri = activeUri,
            name = name,
            category = category,
            shape = shape,
            size = size,
            isFavorite = favorite,
          ) { ok ->
            if (ok) pickedUri = null
          }
        } else if (activeExisting != null) {
          viewModel.updateCustomEmoji(
            emoji = activeExisting,
            name = name,
            category = category,
            shape = shape,
            size = size,
            isFavorite = favorite,
          ) { ok ->
            if (ok) editingEmoji = null
          }
        }
      },
      onDelete = activeExisting?.let { entity ->
        {
          viewModel.deleteEmoji(entity)
          editingEmoji = null
        }
      },
    )
  }
}
