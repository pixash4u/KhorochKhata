package com.example.ui.screens

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.ui.components.rememberKeyboardTracker
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.util.BengaliFormatters

fun Context.findFragmentActivity(): FragmentActivity? {
  var current = this
  while (current is ContextWrapper) {
    if (current is FragmentActivity) return current
    current = current.baseContext
  }
  return null
}

fun isDeviceBiometricAvailable(context: Context): Boolean {
  val manager = BiometricManager.from(context)
  return manager.canAuthenticate(BIOMETRIC_STRONG or BIOMETRIC_WEAK) ==
    BiometricManager.BIOMETRIC_SUCCESS
}

@Composable
fun AppLockScreen(
  isBiometricEnabled: Boolean,
  onVerifyPin: (String) -> Boolean,
  onBiometricUnlocked: () -> Unit,
  onToggleLanguage: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current

  var enteredPin by remember { mutableStateOf("") }
  var showError by remember { mutableStateOf(false) }

  val biometricAvailable =
    remember(context, isBiometricEnabled) {
      isBiometricEnabled && isDeviceBiometricAvailable(context)
    }

  val launchBiometricPrompt =
    remember(context, strings, biometricAvailable) {
      {
        val activity = context.findFragmentActivity()
        if (activity != null && biometricAvailable) {
          val executor = ContextCompat.getMainExecutor(context)
          val prompt =
            BiometricPrompt(
              activity,
              executor,
              object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(
                  result: BiometricPrompt.AuthenticationResult
                ) {
                  super.onAuthenticationSucceeded(result)
                  onBiometricUnlocked()
                }
              },
            )
          val info =
            BiometricPrompt.PromptInfo.Builder()
              .setTitle(strings.biometricPromptTitle)
              .setSubtitle(strings.biometricPromptSubtitle)
              .setNegativeButtonText(strings.biometricPromptCancel)
              .setConfirmationRequired(false)
              .build()
          prompt.authenticate(info)
        }
      }
    }

  LaunchedEffect(biometricAvailable) {
    if (biometricAvailable) {
      launchBiometricPrompt()
    }
  }

  val appendDigit: (Int) -> Unit = { digit ->
    if (enteredPin.length < 4) {
      val updated = enteredPin + digit.toString()
      enteredPin = updated
      showError = false
      if (updated.length == 4) {
        val ok = onVerifyPin(updated)
        if (!ok) {
          showError = true
          enteredPin = ""
        }
      }
    }
  }

  Surface(
    modifier = modifier.fillMaxSize().testTag("app_lock_screen"),
    color = MaterialTheme.colorScheme.background,
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(horizontal = 24.dp, vertical = 16.dp),
      contentAlignment = Alignment.Center,
    ) {
      // Language quick switch at top-right
      OutlinedButton(
        onClick = onToggleLanguage,
        shape = CircleShape,
        modifier =
          Modifier.align(Alignment.TopEnd).testTag("lock_language_toggle"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Language,
          contentDescription = strings.toggleLanguageCd,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = lang.toggleBadge,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
      }

      Column(
        modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Box(
          modifier =
            Modifier.size(72.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(36.dp),
          )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = strings.lockScreenTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = strings.lockScreenSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
        }

        // 4 PIN Dots
        Row(
          horizontalArrangement = Arrangement.spacedBy(18.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(vertical = 8.dp),
        ) {
          repeat(4) { index ->
            val filled = index < enteredPin.length
            val dotColor =
              when {
                showError -> MaterialTheme.colorScheme.error
                filled -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outline
              }
            Box(
              modifier =
                Modifier.size(20.dp)
                  .clip(CircleShape)
                  .background(
                    if (filled) dotColor else MaterialTheme.colorScheme.surfaceContainerLow
                  )
                  .border(2.dp, dotColor, CircleShape)
            )
          }
        }

        AnimatedVisibility(visible = showError) {
          Text(
            text = strings.wrongPinError,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.testTag("pin_error_text"),
          )
        }

        // Numeric Keypad
        Column(
          verticalArrangement = Arrangement.spacedBy(12.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9)).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
              row.forEach { digit ->
                PinDigitButton(
                  digit = digit,
                  label = BengaliFormatters.formatInt(digit, lang),
                  onClick = { appendDigit(digit) },
                )
              }
            }
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            // Biometric button or empty spacer
            if (biometricAvailable) {
              Surface(
                onClick = launchBiometricPrompt,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(68.dp).testTag("lock_biometric_button"),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.Fingerprint,
                    contentDescription = strings.unlockWithBiometric,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp),
                  )
                }
              }
            } else {
              Spacer(modifier = Modifier.size(68.dp))
            }

            PinDigitButton(
              digit = 0,
              label = BengaliFormatters.formatInt(0, lang),
              onClick = { appendDigit(0) },
            )

            // Backspace button
            Surface(
              onClick = {
                if (enteredPin.isNotEmpty()) {
                  enteredPin = enteredPin.dropLast(1)
                }
              },
              shape = CircleShape,
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              modifier = Modifier.size(68.dp).testTag("pin_backspace"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.Backspace,
                  contentDescription = strings.deleteAction,
                  tint = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(24.dp),
                )
              }
            }
          }
        }

        if (biometricAvailable) {
          TextButton(onClick = launchBiometricPrompt) {
            Icon(
              imageVector = Icons.Rounded.Fingerprint,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = strings.unlockWithBiometric)
          }
        }
      }
    }
  }
}

@Composable
private fun PinDigitButton(
  digit: Int,
  label: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    tonalElevation = 2.dp,
    modifier = Modifier.size(68.dp).testTag("pin_key_$digit"),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = label,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

enum class PinDialogMode {
  SET_NEW,
  CHANGE,
  DISABLE,
}

@Composable
fun PinSetupDialog(
  mode: PinDialogMode,
  onVerifyCurrentPin: (String) -> Boolean,
  onPinConfirmed: (String) -> Unit,
  onDisableConfirmed: () -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current

  var step by
    remember(mode) {
      mutableStateOf(
        when (mode) {
          PinDialogMode.SET_NEW -> 1 // enter new pin
          PinDialogMode.CHANGE -> 0 // verify current pin first
          PinDialogMode.DISABLE -> 0 // verify current pin first
        }
      )
    }
  var firstNewPin by remember { mutableStateOf("") }
  var pinInput by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }

  val title =
    when {
      step == 0 && mode == PinDialogMode.DISABLE -> strings.pinRemoveVerifyTitle
      step == 0 -> strings.pinVerifyCurrentTitle
      step == 1 -> strings.pinSetupEnterTitle
      else -> strings.pinSetupConfirmTitle
    }

  val focusManager = LocalFocusManager.current
  val keyboardController = LocalSoftwareKeyboardController.current

  AlertDialog(
    onDismissRequest = {
      focusManager.clearFocus()
      keyboardController?.hide()
      onDismiss()
    },
    properties = DialogProperties(dismissOnBackPress = false),
    title = { Text(text = title, style = MaterialTheme.typography.titleLarge) },
    text = {
      val keyboardTracker = rememberKeyboardTracker()
      val dismissKeyboard: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
      }

      BackHandler {
        val now = System.currentTimeMillis()
        when {
          keyboardTracker.isVisible -> dismissKeyboard()
          now - keyboardTracker.lastClosedAtMs < 400L -> Unit
          else -> onDismiss()
        }
      }

      Column(
        modifier =
          Modifier.fillMaxWidth().pointerInput(Unit) {
            detectTapGestures(onTap = { dismissKeyboard() })
          },
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = pinInput,
          onValueChange = { raw ->
            val asciiDigits = BengaliFormatters.toAsciiDigits(raw).filter { it.isDigit() }.take(4)
            pinInput = asciiDigits
            errorText = null
          },
          label = { Text(strings.pinDigitsHint) },
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
          keyboardActions = KeyboardActions(onDone = { dismissKeyboard() }),
          singleLine = true,
          isError = errorText != null,
          supportingText = errorText?.let { msg -> { Text(msg) } },
          modifier = Modifier.fillMaxWidth().testTag("pin_dialog_input"),
        )
        if (keyboardTracker.isVisible) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            FilledTonalButton(onClick = dismissKeyboard) {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(strings.doneKeyboardButton)
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          focusManager.clearFocus()
          keyboardController?.hide()
          if (pinInput.length != 4) {
            errorText = strings.pinDigitsHint
            return@Button
          }
          when (step) {
            0 -> {
              if (!onVerifyCurrentPin(pinInput)) {
                errorText = strings.wrongPinError
                pinInput = ""
              } else if (mode == PinDialogMode.DISABLE) {
                onDisableConfirmed()
              } else {
                firstNewPin = ""
                pinInput = ""
                step = 1
              }
            }
            1 -> {
              firstNewPin = pinInput
              pinInput = ""
              step = 2
            }
            2 -> {
              if (pinInput != firstNewPin) {
                errorText = strings.pinMismatchError
                pinInput = ""
              } else {
                onPinConfirmed(pinInput)
              }
            }
          }
        },
        modifier = Modifier.testTag("pin_dialog_confirm"),
      ) {
        Text(strings.okAction)
      }
    },
    dismissButton = {
      TextButton(
        onClick = {
          focusManager.clearFocus()
          keyboardController?.hide()
          onDismiss()
        }
      ) {
        Text(strings.cancelAction)
      }
    },
  )
}
