package com.example.ui.components

import android.content.ClipData
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.widget.EditText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.ViewCompat
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat

/**
 * Native EditText wrapper that advertises image MIME types and listens for commitContent()
 * so custom JPG emojis sent from FotoEmoji Keyboard appear immediately inside the app's test chat.
 */
@Composable
fun RichContentTestField(
  placeholder: String,
  onImageReceived: (Uri) -> Unit,
  onTextSubmitted: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
  val hintColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f).toArgb()
  val currentOnImage = rememberUpdatedState(onImageReceived)
  val currentOnSubmit = rememberUpdatedState(onTextSubmitted)

  AndroidView(
    modifier = modifier,
    factory = { context ->
      val acceptedMimes = arrayOf("image/jpeg", "image/png", "image/webp", "image/*")

      val editText = object : EditText(context) {
        override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection? {
          val ic = super.onCreateInputConnection(outAttrs) ?: return null
          EditorInfoCompat.setContentMimeTypes(outAttrs, acceptedMimes)
          val callback = InputConnectionCompat.OnCommitContentListener { inputContentInfo, flags, _ ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1 &&
              (flags and InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION) != 0
            ) {
              runCatching { inputContentInfo.requestPermission() }
            }
            val uri = inputContentInfo.contentUri
            currentOnImage.value(uri)
            true
          }
          return InputConnectionCompat.createWrapper(ic, outAttrs, callback)
        }
      }.apply {
        hint = placeholder
        setTextColor(textColor)
        setHintTextColor(hintColor)
        setBackgroundColor(Color.TRANSPARENT)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        gravity = Gravity.CENTER_VERTICAL
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        imeOptions = EditorInfo.IME_ACTION_SEND
        maxLines = 2
        setPadding(0, 0, 0, 0)
        setOnEditorActionListener { v, actionId, _ ->
          if (actionId == EditorInfo.IME_ACTION_SEND || actionId == EditorInfo.IME_ACTION_DONE) {
            val content = v.text.toString()
            if (content.isNotBlank()) {
              currentOnSubmit.value(content)
              v.setText("")
            }
            true
          } else {
            false
          }
        }
      }

      ViewCompat.setOnReceiveContentListener(editText, acceptedMimes) { _, payload ->
        val split = payload.partition { item: ClipData.Item -> item.uri != null }
        val uriContent = split.first
        val remaining = split.second
        if (uriContent != null) {
          val clip = uriContent.clip
          for (i in 0 until clip.itemCount) {
            clip.getItemAt(i).uri?.let { currentOnImage.value(it) }
          }
        }
        remaining
      }

      editText
    },
    update = { editText ->
      editText.hint = placeholder
      editText.setTextColor(textColor)
      editText.setHintTextColor(hintColor)
    },
  )
}
