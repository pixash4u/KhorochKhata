package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.LocalAppStrings
import java.io.File
import kotlin.math.abs

private val avatarPalette =
  listOf(
    Color(0xFF0F766E),
    Color(0xFF1D4ED8),
    Color(0xFF9333EA),
    Color(0xFFC2410C),
    Color(0xFFBE123C),
    Color(0xFF047857),
    Color(0xFF0369A1),
  )

@Composable
fun ProfileAvatar(
  profileName: String,
  localAvatarPath: String?,
  avatarUpdatedAt: Long,
  googlePhotoUrl: String?,
  size: Dp,
  modifier: Modifier = Modifier,
  borderColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
) {
  val context = LocalContext.current
  val trimmedName = profileName.trim()
  val initialChar = trimmedName.firstOrNull()?.uppercaseChar()?.toString()

  val bgColor =
    if (trimmedName.isNotEmpty()) {
      avatarPalette[abs(trimmedName.hashCode()) % avatarPalette.size]
    } else {
      MaterialTheme.colorScheme.primaryContainer
    }

  val localFile =
    remember(localAvatarPath, avatarUpdatedAt) {
      localAvatarPath?.let { path -> File(path).takeIf { it.exists() && it.length() > 0 } }
    }

  val imageModel: Any? =
    remember(localFile, avatarUpdatedAt, googlePhotoUrl) {
      when {
        localFile != null ->
          ImageRequest.Builder(context)
            .data(localFile)
            .memoryCacheKey("local_avatar_$avatarUpdatedAt")
            .diskCacheKey("local_avatar_$avatarUpdatedAt")
            .crossfade(true)
            .build()
        !googlePhotoUrl.isNullOrBlank() ->
          ImageRequest.Builder(context)
            .data(googlePhotoUrl)
            .crossfade(true)
            .build()
        else -> null
      }
    }

  Surface(
    modifier = modifier.size(size),
    shape = CircleShape,
    color = bgColor,
    border = BorderStroke(1.5.dp, borderColor),
  ) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      if (initialChar != null) {
        Text(
          text = initialChar,
          color = Color.White,
          fontSize = (size.value * 0.42f).sp,
          fontWeight = FontWeight.Bold,
        )
      } else {
        Icon(
          imageVector = Icons.Rounded.Person,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.size(size * 0.56f),
        )
      }

      if (imageModel != null) {
        AsyncImage(
          model = imageModel,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize().clip(CircleShape),
        )
      }
    }
  }
}

@Composable
fun WelcomeNamePromptDialog(
  onConfirmName: (String) -> Unit,
) {
  val strings = LocalAppStrings.current
  var nameInput by remember { mutableStateOf("") }
  var showError by remember { mutableStateOf(false) }

  val submit = {
    val trimmed = nameInput.trim()
    if (trimmed.isBlank()) {
      showError = true
    } else {
      onConfirmName(trimmed)
    }
  }

  Dialog(
    onDismissRequest = {},
    properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
  ) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      modifier = Modifier.fillMaxWidth().testTag("welcome_name_dialog"),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.size(64.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.WavingHand,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(32.dp),
            )
          }
        }

        Text(
          text = strings.welcomeNameTitle,
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center,
          color = MaterialTheme.colorScheme.onSurface,
        )

        Text(
          text = strings.welcomeNameSubtitle,
          style = MaterialTheme.typography.bodyMedium,
          textAlign = TextAlign.Center,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(4.dp))

        OutlinedTextField(
          value = nameInput,
          onValueChange = {
            nameInput = it
            showError = false
          },
          label = { Text(strings.nameLabel) },
          placeholder = { Text(strings.namePlaceholder) },
          isError = showError,
          supportingText =
            if (showError) {
              { Text(strings.nameRequiredError) }
            } else {
              null
            },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          keyboardOptions =
            KeyboardOptions(
              capitalization = KeyboardCapitalization.Words,
              imeAction = ImeAction.Done,
            ),
          keyboardActions = KeyboardActions(onDone = { submit() }),
          modifier = Modifier.fillMaxWidth().testTag("welcome_name_input"),
        )

        Button(
          onClick = submit,
          shape = RoundedCornerShape(16.dp),
          modifier =
            Modifier.fillMaxWidth().height(52.dp).testTag("welcome_name_continue_button"),
        ) {
          Text(
            text = strings.continueAction,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}
