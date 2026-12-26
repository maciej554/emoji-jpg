package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CustomEmojiEntity
import com.example.data.EmojiCategory
import com.example.data.EmojiShape
import com.example.data.EmojiSize
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmojiCreatorSheet(
  sourceUri: Uri?,
  existingEmoji: CustomEmojiEntity?,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onSave: (name: String, category: String, shape: EmojiShape, size: EmojiSize, favorite: Boolean) -> Unit,
  onDelete: (() -> Unit)? = null,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var name by remember(existingEmoji, sourceUri) {
    mutableStateOf(existingEmoji?.name ?: "")
  }
  var category by remember(existingEmoji, sourceUri) {
    mutableStateOf(existingEmoji?.category ?: EmojiCategory.REACTIONS.key)
  }
  var shape by remember(existingEmoji, sourceUri) {
    mutableStateOf(existingEmoji?.let { EmojiShape.fromKey(it.shape) } ?: EmojiShape.ROUNDED)
  }
  var size by remember(existingEmoji, sourceUri) {
    mutableStateOf(existingEmoji?.let { EmojiSize.fromPx(it.sizePx) } ?: EmojiSize.MEDIUM)
  }
  var isFavorite by remember(existingEmoji, sourceUri) {
    mutableStateOf(existingEmoji?.isFavorite ?: false)
  }

  val previewModel: Any? = sourceUri ?: existingEmoji?.let { File(it.filePath) }
  val previewClipShape = when (shape) {
    EmojiShape.CIRCLE -> CircleShape
    EmojiShape.ROUNDED -> RoundedCornerShape(28.dp)
    EmojiShape.SQUARE -> RectangleShape
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
    ) {
      Text(
        text = stringResource(
          if (existingEmoji == null) R.string.creator_title else R.string.creator_edit_title
        ),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(Modifier.height(16.dp))

      // Live shaped preview
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(148.dp)
          .clip(RoundedCornerShape(22.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
      ) {
        AsyncImage(
          model = previewModel,
          contentDescription = stringResource(R.string.cd_custom_emoji_preview),
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .size(116.dp)
            .clip(previewClipShape)
            .border(
              width = 2.dp,
              color = MaterialTheme.colorScheme.surface,
              shape = previewClipShape,
            ),
        )
      }

      Spacer(Modifier.height(16.dp))

      OutlinedTextField(
        value = name,
        onValueChange = { name = it.take(24) },
        label = { Text(stringResource(R.string.creator_name_label)) },
        placeholder = { Text(stringResource(R.string.creator_name_placeholder)) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("creator_name_input"),
      )

      Spacer(Modifier.height(14.dp))
      Text(
        text = stringResource(R.string.creator_shape_label),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(Modifier.height(6.dp))
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState()),
      ) {
        listOf(
          EmojiShape.ROUNDED to stringResource(R.string.shape_rounded),
          EmojiShape.CIRCLE to stringResource(R.string.shape_circle),
          EmojiShape.SQUARE to stringResource(R.string.shape_square),
        ).forEach { (item, label) ->
          FilterChip(
            selected = shape == item,
            onClick = { shape = item },
            label = { Text(label) },
            modifier = Modifier.testTag("shape_chip_${item.key}"),
          )
        }
      }

      Spacer(Modifier.height(12.dp))
      Text(
        text = stringResource(R.string.creator_size_label),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(Modifier.height(6.dp))
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState()),
      ) {
        listOf(
          EmojiSize.SMALL to stringResource(R.string.size_small),
          EmojiSize.MEDIUM to stringResource(R.string.size_medium),
          EmojiSize.LARGE to stringResource(R.string.size_large),
        ).forEach { (item, label) ->
          FilterChip(
            selected = size == item,
            onClick = { size = item },
            label = { Text(label) },
            modifier = Modifier.testTag("size_chip_${item.px}"),
          )
        }
      }

      Spacer(Modifier.height(12.dp))
      Text(
        text = stringResource(R.string.creator_category_label),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(Modifier.height(6.dp))
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.horizontalScroll(rememberScrollState()),
      ) {
        EmojiCategory.allKeys.forEach { cat ->
          FilterChip(
            selected = category == cat,
            onClick = { category = cat },
            label = { Text(cat) },
          )
        }
      }

      Spacer(Modifier.height(12.dp))
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 4.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
            contentDescription = null,
            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.width(10.dp))
          Text(
            text = stringResource(R.string.creator_favorite_label),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Switch(
          checked = isFavorite,
          onCheckedChange = { isFavorite = it },
          modifier = Modifier.testTag("creator_favorite_switch"),
        )
      }

      Spacer(Modifier.height(18.dp))
      Button(
        onClick = { onSave(name, category, shape, size, isFavorite) },
        enabled = !isSaving,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("creator_save_button"),
      ) {
        if (isSaving) {
          CircularProgressIndicator(
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(20.dp),
          )
          Spacer(Modifier.width(10.dp))
          Text(stringResource(R.string.creator_processing))
        } else {
          Text(stringResource(R.string.creator_save))
        }
      }

      if (onDelete != null) {
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
          onClick = onDelete,
          enabled = !isSaving,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("creator_delete_button"),
        ) {
          Icon(
            Icons.Default.Delete,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            stringResource(R.string.creator_delete),
            color = MaterialTheme.colorScheme.error,
          )
        }
      }

      TextButton(
        onClick = onDismiss,
        modifier = Modifier
          .align(Alignment.CenterHorizontally)
          .padding(top = 4.dp),
      ) {
        Text(stringResource(R.string.creator_cancel))
      }
    }
  }
}
