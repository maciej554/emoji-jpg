package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CustomEmojiEntity
import com.example.ui.TestChatMessage
import com.example.ui.components.RichContentTestField
import com.example.util.ImeStatus
import com.example.util.ImeStatusHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
  imeStatus: ImeStatus,
  customEmojis: List<CustomEmojiEntity>,
  testMessages: List<TestChatMessage>,
  onOpenLibrary: () -> Unit,
  onAddJpgClick: () -> Unit,
  onTestImageReceived: (android.net.Uri) -> Unit,
  onTestTextSubmitted: (String) -> Unit,
  onClearTestMessages: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val totalSent = customEmojis.sumOf { it.usageCount }
  val favoritesCount = customEmojis.count { it.isFavorite }

  val heroPreview = if (LocalInspectionMode.current) {
    painterResource(R.drawable.img_keyboard_hero)
  } else {
    null
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 640.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Hero Banner Card
      item {
        Card(
          shape = RoundedCornerShape(26.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f),
            ) {
              AsyncImage(
                model = R.drawable.img_keyboard_hero,
                contentDescription = stringResource(R.string.cd_hero_banner),
                placeholder = heroPreview,
                error = heroPreview,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.08f)),
                    )
                  ),
              )
              // Status pill overlay
              val statusColor = when {
                imeStatus.isDefault -> MaterialTheme.colorScheme.tertiary
                imeStatus.isEnabled -> MaterialTheme.colorScheme.secondary
                else -> MaterialTheme.colorScheme.primary
              }
              val statusText = when {
                imeStatus.isDefault -> stringResource(R.string.status_ready)
                imeStatus.isEnabled -> stringResource(R.string.status_enabled_not_default)
                else -> stringResource(R.string.status_disabled)
              }
              Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shadowElevation = 2.dp,
                modifier = Modifier
                  .align(Alignment.TopStart)
                  .padding(12.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(9.dp)
                      .clip(CircleShape)
                      .background(statusColor),
                  )
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }

            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
              Text(
                text = stringResource(R.string.home_headline),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(Modifier.height(6.dp))
              Text(
                text = stringResource(R.string.home_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(Modifier.height(14.dp))
              Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Button(
                  onClick = onAddJpgClick,
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("home_add_jpg_button"),
                  shape = RoundedCornerShape(14.dp),
                ) {
                  Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text(stringResource(R.string.fab_add_jpg))
                }
                FilledTonalButton(
                  onClick = onOpenLibrary,
                  modifier = Modifier
                    .height(48.dp)
                    .testTag("home_open_library_button"),
                  shape = RoundedCornerShape(14.dp),
                ) {
                  Text(stringResource(R.string.nav_library))
                  Spacer(Modifier.width(4.dp))
                  Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
              }
            }
          }
        }
      }

      // Quick Stats Row
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          StatMiniCard(
            value = customEmojis.size.toString(),
            label = stringResource(R.string.stats_emojis),
            tint = MaterialTheme.colorScheme.primaryContainer,
            onTint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.weight(1f),
          )
          StatMiniCard(
            value = totalSent.toString(),
            label = stringResource(R.string.stats_sent),
            tint = MaterialTheme.colorScheme.secondaryContainer,
            onTint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.weight(1f),
          )
          StatMiniCard(
            value = favoritesCount.toString(),
            label = stringResource(R.string.stats_favorites),
            tint = MaterialTheme.colorScheme.tertiaryContainer,
            onTint = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.weight(1f),
          )
        }
      }

      // Setup Step 1 & Step 2
      item {
        SetupStepCard(
          stepNumber = 1,
          title = stringResource(R.string.step_one_title),
          description = stringResource(R.string.step_one_desc),
          isDone = imeStatus.isEnabled,
          doneLabel = stringResource(R.string.step_one_done),
          actionLabel = stringResource(R.string.step_one_action),
          icon = Icons.Default.Settings,
          testTag = "enable_keyboard_button",
          onClick = { ImeStatusHelper.openInputMethodSettings(context) },
        )
      }

      item {
        SetupStepCard(
          stepNumber = 2,
          title = stringResource(R.string.step_two_title),
          description = stringResource(R.string.step_two_desc),
          isDone = imeStatus.isDefault,
          doneLabel = stringResource(R.string.step_two_done),
          actionLabel = stringResource(R.string.step_two_action),
          icon = Icons.Default.Keyboard,
          testTag = "select_default_keyboard_button",
          onClick = { ImeStatusHelper.openDefaultAppsSettings(context) },
          secondaryActionLabel = stringResource(R.string.step_two_picker_action),
          secondaryTestTag = "open_keyboard_picker_button",
          onSecondaryClick = { ImeStatusHelper.showInputMethodPicker(context) },
        )
      }

      // Interactive Rich Content Test Box
      item {
        Card(
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  Icons.Default.TouchApp,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.secondary,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                  text = stringResource(R.string.test_box_title),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              AnimatedVisibility(visible = testMessages.isNotEmpty()) {
                IconButton(
                  onClick = onClearTestMessages,
                  modifier = Modifier.testTag("clear_test_chat_button"),
                ) {
                  Icon(
                    Icons.Default.DeleteSweep,
                    contentDescription = stringResource(R.string.cd_clear_chat),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
            Text(
              text = stringResource(R.string.test_box_desc),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))

            if (testMessages.isNotEmpty()) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                  .padding(12.dp),
              ) {
                testMessages.forEach { msg ->
                  when (msg) {
                    is TestChatMessage.TextMessage -> {
                      Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                      ) {
                        Text(
                          text = msg.text,
                          style = MaterialTheme.typography.bodyMedium,
                          color = MaterialTheme.colorScheme.onPrimaryContainer,
                          modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                      }
                    }
                    is TestChatMessage.ImageMessage -> {
                      AsyncImage(
                        model = msg.uri,
                        contentDescription = stringResource(R.string.cd_custom_emoji_preview),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                          .size(64.dp)
                          .clip(RoundedCornerShape(14.dp))
                          .background(MaterialTheme.colorScheme.surface),
                      )
                    }
                  }
                }
              }
              Spacer(Modifier.height(10.dp))
            }

            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(
                  width = 1.dp,
                  color = MaterialTheme.colorScheme.outlineVariant,
                  shape = RoundedCornerShape(16.dp),
                )
                .padding(horizontal = 14.dp)
                .testTag("test_chat_input"),
              contentAlignment = Alignment.CenterStart,
            ) {
              RichContentTestField(
                placeholder = stringResource(R.string.test_box_placeholder),
                onImageReceived = onTestImageReceived,
                onTextSubmitted = onTestTextSubmitted,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }
      }

      // Honest Android Rich Content Info Card
      item {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(
              Icons.Default.Info,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column {
              Text(
                text = stringResource(R.string.info_how_it_works_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text = stringResource(R.string.info_how_it_works_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.88f),
              )
            }
          }
        }
      }

      item { Spacer(Modifier.height(8.dp)) }
    }
  }
}

@Composable
private fun StatMiniCard(
  value: String,
  label: String,
  tint: Color,
  onTint: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = tint,
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color = onTint,
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = onTint.copy(alpha = 0.85f),
      )
    }
  }
}

@Composable
private fun SetupStepCard(
  stepNumber: Int,
  title: String,
  description: String,
  isDone: Boolean,
  doneLabel: String,
  actionLabel: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  testTag: String,
  onClick: () -> Unit,
  secondaryActionLabel: String? = null,
  secondaryTestTag: String? = null,
  onSecondaryClick: (() -> Unit)? = null,
) {
  val containerColor = if (isDone) {
    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
  } else {
    MaterialTheme.colorScheme.surface
  }

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = containerColor),
    elevation = CardDefaults.cardElevation(defaultElevation = if (isDone) 0.dp else 1.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = if (isDone) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.size(44.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = if (isDone) Icons.Default.CheckCircle else icon,
              contentDescription = null,
              tint = if (isDone) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(22.dp),
            )
          }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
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
      }
      Spacer(Modifier.height(14.dp))
      Button(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = if (isDone) {
            MaterialTheme.colorScheme.surface
          } else if (stepNumber == 1) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.secondary
          },
          contentColor = if (isDone) {
            MaterialTheme.colorScheme.onSurface
          } else if (stepNumber == 1) {
            MaterialTheme.colorScheme.onPrimary
          } else {
            MaterialTheme.colorScheme.onSecondary
          },
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag(testTag),
      ) {
        Text(text = if (isDone) doneLabel else actionLabel)
      }
      if (secondaryActionLabel != null && onSecondaryClick != null) {
        Spacer(Modifier.height(8.dp))
        FilledTonalButton(
          onClick = onSecondaryClick,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .let { if (secondaryTestTag != null) it.testTag(secondaryTestTag) else it },
        ) {
          Text(text = secondaryActionLabel)
        }
      }
    }
  }
}
