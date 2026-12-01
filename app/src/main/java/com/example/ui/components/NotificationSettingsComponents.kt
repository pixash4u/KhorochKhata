package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors
import com.example.util.ReminderNotificationHelper

@Composable
fun NotificationSettingsCard(
  onRequestNotificationPermission: () -> Unit,
  onSuppressNextAutoLock: () -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val strings = LocalAppStrings.current
  val lang = LocalAppLanguage.current
  val semantic = LocalSemanticColors.current
  val lifecycleOwner = LocalLifecycleOwner.current

  var refreshTick by remember { mutableIntStateOf(0) }
  val health =
    remember(context, lang, refreshTick) {
      ReminderNotificationHelper.inspectNotificationHealth(context, lang)
    }

  DisposableEffect(lifecycleOwner) {
    val obs = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        refreshTick++
      }
    }
    lifecycleOwner.lifecycle.addObserver(obs)
    onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
  }

  Card(
    modifier = modifier.fillMaxWidth().testTag("settings_notifications_card"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.NotificationsActive,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(26.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = strings.notifSettingsTitle,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = strings.notifSettingsDesc,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      val showWarning =
        health.isAppNotificationsBlocked ||
          health.anyAlertChannelMutedOrBlocked

      if (showWarning) {
        val warningTitle =
          if (health.isAppNotificationsBlocked) strings.notifWarningAppDisabledTitle
          else strings.notifWarningChannelMutedTitle
        val warningDesc =
          if (health.isAppNotificationsBlocked) strings.notifWarningAppDisabledDesc
          else strings.notifWarningChannelMutedDesc
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
          modifier = Modifier.fillMaxWidth().testTag("notif_warning_card"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Warning,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = warningTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
              Text(
                text = warningDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
            }
            Button(
              onClick = {
                when {
                  !health.hasPostNotificationPermission -> onRequestNotificationPermission()
                  !health.areAppNotificationsEnabled -> {
                    onSuppressNextAutoLock()
                    ReminderNotificationHelper.openAppNotificationSettings(context)
                  }
                  health.firstMutedAlertChannelId != null -> {
                    onSuppressNextAutoLock()
                    ReminderNotificationHelper.openChannelNotificationSettings(
                      context,
                      health.firstMutedAlertChannelId!!,
                    )
                  }
                }
              },
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.error,
                  contentColor = MaterialTheme.colorScheme.onError,
                ),
              modifier = Modifier.heightIn(min = 48.dp).testTag("notif_warning_fix_btn"),
            ) {
              Text(strings.notifWarningFixButton)
            }
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        health.channels.forEach { ch ->
          val channelTitle = strings.notifChannelRemindersName
          val channelDesc = strings.notifChannelRemindersDesc
          val isHealthy = ch.isEnabled && !ch.isMuted
          val badgeLabel =
            if (!isHealthy) strings.notifStatusMutedOrOff else strings.notifStatusActive
          val badgeBg =
            if (!isHealthy) MaterialTheme.colorScheme.errorContainer else semantic.neededContainer
          val badgeFg =
            if (!isHealthy) MaterialTheme.colorScheme.onErrorContainer else semantic.neededContent

          Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(14.dp),
            border =
              if (!isHealthy) {
                BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
              } else null,
            modifier = Modifier.fillMaxWidth().testTag("notif_channel_row_${ch.channelId}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = channelTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                  )
                  Surface(color = badgeBg, shape = RoundedCornerShape(8.dp)) {
                    Text(
                      text = badgeLabel,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = badgeFg,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                  }
                }
                Text(
                  text = channelDesc,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              OutlinedButton(
                onClick = {
                  onSuppressNextAutoLock()
                  ReminderNotificationHelper.openChannelNotificationSettings(context, ch.channelId)
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("notif_channel_btn_${ch.channelId}"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Tune,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.notifChannelSettingsButton, style = MaterialTheme.typography.labelMedium)
              }
            }
          }
        }
      }

      FilledTonalButton(
        onClick = {
          val sent = ReminderNotificationHelper.sendTestNotification(context, lang)
          refreshTick++
          if (sent) {
            onShowMessage(strings.notifTestSentSuccess)
          } else {
            onShowMessage(strings.notifTestBlockedError)
            onRequestNotificationPermission()
          }
        },
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("test_notification_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.VolumeUp,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = strings.notifTestButton,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
      }

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Icon(
            imageVector = Icons.Rounded.NotificationsOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp).padding(top = 2.dp),
          )
          Text(
            text = strings.notifDndSilentTip,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
fun NotificationPermissionDialog(
  onDismiss: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  val strings = LocalAppStrings.current
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Rounded.NotificationsActive,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
    },
    title = {
      Text(
        text = strings.notifPermScreenTitle,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Text(
        text = strings.notifPermScreenDesc,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    },
    confirmButton = {
      Button(
        onClick = onOpenSettings,
        modifier = Modifier.testTag("notif_perm_dialog_settings_btn"),
      ) {
        Text(strings.notifPermOpenSettingsButton)
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("notif_perm_dialog_later_btn"),
      ) {
        Text(strings.notifPermLaterButton)
      }
    },
  )
}

@Composable
fun NotificationPermissionRationaleDialog(
  onDismiss: () -> Unit,
  onAllowClick: () -> Unit,
) {
  val strings = LocalAppStrings.current
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Rounded.NotificationsActive,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
    },
    title = {
      Text(
        text = strings.notifPermRationaleTitle,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Text(
        text = strings.notifPermRationaleDesc,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    },
    confirmButton = {
      Button(
        onClick = onAllowClick,
        modifier = Modifier.testTag("notif_rationale_allow_btn"),
      ) {
        Text(strings.notifPermAllowButton)
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("notif_rationale_later_btn"),
      ) {
        Text(strings.notifPermLaterButton)
      }
    },
  )
}
