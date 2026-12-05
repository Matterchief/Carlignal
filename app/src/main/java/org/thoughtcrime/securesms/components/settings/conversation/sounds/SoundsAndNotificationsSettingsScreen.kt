/*
 * Copyright 2025 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.components.settings.conversation.sounds

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import org.thoughtcrime.securesms.carlignal.notifications.CarlignalGroupNotificationRules
import org.signal.core.ui.compose.DayNightPreviews
import org.signal.core.ui.compose.Dialogs
import org.signal.core.ui.compose.Dividers
import org.signal.core.ui.compose.Previews
import org.signal.core.ui.compose.Rows
import org.signal.core.ui.compose.Scaffolds
import org.signal.core.ui.compose.SignalIcons
import org.signal.core.ui.compose.Texts
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.database.RecipientTable.NotificationSetting
import org.signal.core.ui.R as CoreUiR

@Composable
fun SoundsAndNotificationsSettingsScreen(
  state: SoundsAndNotificationsSettingsState,
  formatMuteUntil: (Long) -> String,
  onEvent: (SoundsAndNotificationsEvent) -> Unit,
  onNavigationClick: () -> Unit,
  onMuteClick: () -> Unit
) {
  val isMuted = state.isMuted
  var showUnmuteDialog by remember { mutableStateOf(false) }
  var showKeywordsDialog by remember { mutableStateOf(false) }
  var showQuietHoursDialog by remember { mutableStateOf(false) }
  var showCooldownDialog by remember { mutableStateOf(false) }
  var showVipMembersDialog by remember { mutableStateOf(false) }
  var showMutedMembersDialog by remember { mutableStateOf(false) }

  Scaffolds.Settings(
    title = stringResource(R.string.ConversationSettingsFragment__sounds_and_notifications),
    onNavigationClick = onNavigationClick,
    navigationIcon = SignalIcons.ArrowStart.imageVector,
    navigationContentDescription = stringResource(R.string.CallScreenTopBar__go_back)
  ) { paddingValues ->
    LazyColumn(
      modifier = Modifier.padding(paddingValues)
    ) {
      // Custom notifications
      item {
        val summary = if (state.hasCustomNotificationSettings) {
          stringResource(CoreUiR.string.preferences_on)
        } else {
          stringResource(CoreUiR.string.preferences_off)
        }

        Rows.TextRow(
          text = stringResource(R.string.SoundsAndNotificationsSettingsFragment__custom_notifications),
          label = summary,
          icon = painterResource(R.drawable.ic_speaker_24),
          onClick = { onEvent(SoundsAndNotificationsEvent.NavigateToCustomNotifications) }
        )
      }

      item {
        Dividers.Default()
      }

      item {
        Texts.SectionHeader(text = stringResource(R.string.preferences__notifications))
      }

      // Mute
      item {
        val muteSummary = if (isMuted && state.muteUntil == Long.MAX_VALUE) {
          stringResource(R.string.ConversationSettingsFragment__conversation_muted_always)
        } else if (isMuted) {
          formatMuteUntil(state.muteUntil)
        } else {
          stringResource(R.string.SoundsAndNotificationsSettingsFragment__not_muted)
        }

        val muteIcon = if (isMuted) {
          R.drawable.ic_bell_disabled_24
        } else {
          R.drawable.ic_bell_24
        }

        Rows.TextRow(
          text = stringResource(R.string.SoundsAndNotificationsSettingsFragment__mute_notifications),
          label = muteSummary,
          icon = painterResource(muteIcon),
          onClick = {
            if (isMuted) showUnmuteDialog = true else onMuteClick()
          }
        )
      }

      item {
        Rows.TextRow(
          text = stringResource(R.string.SoundsAndNotificationsSettingsFragment__when_muted),
          label = getMuteSummary(state),
          icon = ImageVector.vectorResource(R.drawable.symbol_bell_badge_24),
          onClick = { onEvent(SoundsAndNotificationsEvent.NavigateToMutedNotifications) }
        )
      }

      item {
        Dividers.Default()
      }

      item {
        Rows.ToggleRow(
          text = stringResource(R.string.preferences_notifications__unread),
          label = stringResource(R.string.MutedNotificationsFragment__unread_body),
          icon = ImageVector.vectorResource(R.drawable.symbol_chat_badge_24),
          checked = state.unreadReminders == NotificationSetting.ALWAYS_NOTIFY,
          onCheckChanged = { onEvent(SoundsAndNotificationsEvent.SetUnreadReminder(if (it) NotificationSetting.ALWAYS_NOTIFY else NotificationSetting.DO_NOT_NOTIFY)) }
        )
      }

      if (state.isGroup) {
        item {
          Dividers.Default()
        }

        item {
          Texts.SectionHeader(text = stringResource(R.string.carlignal_smart_rules_header))
        }

        item {
          val keywordSummary = if (state.carlignalRule.keywords.isEmpty()) {
            stringResource(R.string.carlignal_keywords_empty)
          } else {
            state.carlignalRule.keywords.joinToString(", ")
          }
          Rows.TextRow(
            text = stringResource(R.string.carlignal_keywords_title),
            label = keywordSummary,
            icon = ImageVector.vectorResource(R.drawable.symbol_bell_badge_24),
            onClick = { showKeywordsDialog = true }
          )
        }

        item {
          val quietSummary = if (state.carlignalRule.quietHoursEnabled) {
            stringResource(
              R.string.carlignal_quiet_hours_range,
              formatHour(state.carlignalRule.quietStartHour),
              formatHour(state.carlignalRule.quietEndHour)
            )
          } else {
            stringResource(R.string.carlignal_quiet_hours_off)
          }
          Rows.TextRow(
            text = stringResource(R.string.carlignal_quiet_hours_title),
            label = quietSummary,
            icon = painterResource(R.drawable.ic_bell_disabled_24),
            onClick = { showQuietHoursDialog = true }
          )
        }

        item {
          val cooldownSummary = if (state.carlignalRule.cooldownMinutes <= 0) {
            stringResource(R.string.carlignal_cooldown_off)
          } else {
            stringResource(R.string.carlignal_cooldown_minutes, state.carlignalRule.cooldownMinutes)
          }
          Rows.TextRow(
            text = stringResource(R.string.carlignal_cooldown_title),
            label = cooldownSummary,
            icon = painterResource(R.drawable.ic_bell_24),
            onClick = { showCooldownDialog = true }
          )
        }

        if (state.groupMembers.isNotEmpty()) {
          item {
            val vipSummary = if (state.carlignalRule.vipSenderIds.isEmpty()) {
              stringResource(R.string.carlignal_members_none)
            } else {
              stringResource(R.string.carlignal_members_count, state.carlignalRule.vipSenderIds.size)
            }
            Rows.TextRow(
              text = stringResource(R.string.carlignal_vip_senders_title),
              label = vipSummary,
              onClick = { showVipMembersDialog = true }
            )
          }

          item {
            val mutedSummary = if (state.carlignalRule.mutedSenderIds.isEmpty()) {
              stringResource(R.string.carlignal_members_none)
            } else {
              stringResource(R.string.carlignal_members_count, state.carlignalRule.mutedSenderIds.size)
            }
            Rows.TextRow(
              text = stringResource(R.string.carlignal_muted_senders_title),
              label = mutedSummary,
              onClick = { showMutedMembersDialog = true }
            )
          }
        }
      }
    }
  }

  if (showKeywordsDialog) {
    var input by remember(state.carlignalRule.keywords) {
      mutableStateOf(state.carlignalRule.keywords.joinToString(", "))
    }
    AlertDialog(
      onDismissRequest = { showKeywordsDialog = false },
      title = { Text(stringResource(R.string.carlignal_keywords_dialog_title)) },
      text = {
        OutlinedTextField(
          value = input,
          onValueChange = { input = it },
          placeholder = { Text(stringResource(R.string.carlignal_keywords_dialog_hint)) },
          singleLine = false,
          maxLines = 4,
          modifier = Modifier.fillMaxWidth()
        )
      },
      confirmButton = {
        TextButton(onClick = {
          onEvent(SoundsAndNotificationsEvent.UpdateKeywords(CarlignalGroupNotificationRules.parseKeywords(input)))
          showKeywordsDialog = false
        }) {
          Text(stringResource(R.string.carlignal_save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showKeywordsDialog = false }) {
          Text(stringResource(R.string.carlignal_cancel))
        }
      }
    )
  }

  if (showQuietHoursDialog) {
    var enabled by remember(state.carlignalRule) { mutableStateOf(state.carlignalRule.quietHoursEnabled) }
    var startText by remember(state.carlignalRule) { mutableStateOf(state.carlignalRule.quietStartHour.toString()) }
    var endText by remember(state.carlignalRule) { mutableStateOf(state.carlignalRule.quietEndHour.toString()) }
    AlertDialog(
      onDismissRequest = { showQuietHoursDialog = false },
      title = { Text(stringResource(R.string.carlignal_quiet_hours_dialog_title)) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = stringResource(R.string.carlignal_quiet_hours_enable),
              modifier = Modifier.weight(1f)
            )
            Switch(checked = enabled, onCheckedChange = { enabled = it })
          }
          OutlinedTextField(
            value = startText,
            onValueChange = { startText = it.filter(Char::isDigit).take(2) },
            label = { Text(stringResource(R.string.carlignal_quiet_hours_start)) },
            enabled = enabled,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = endText,
            onValueChange = { endText = it.filter(Char::isDigit).take(2) },
            label = { Text(stringResource(R.string.carlignal_quiet_hours_end)) },
            enabled = enabled,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
        }
      },
      confirmButton = {
        TextButton(onClick = {
          val start = startText.toIntOrNull()?.coerceIn(0, 23) ?: 22
          val end = endText.toIntOrNull()?.coerceIn(0, 23) ?: 8
          onEvent(SoundsAndNotificationsEvent.UpdateQuietHours(enabled, start, end))
          showQuietHoursDialog = false
        }) {
          Text(stringResource(R.string.carlignal_save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showQuietHoursDialog = false }) {
          Text(stringResource(R.string.carlignal_cancel))
        }
      }
    )
  }

  if (showCooldownDialog) {
    val options = listOf(0, 1, 5, 15, 30)
    AlertDialog(
      onDismissRequest = { showCooldownDialog = false },
      title = { Text(stringResource(R.string.carlignal_cooldown_dialog_title)) },
      text = {
        Column {
          options.forEach { minutes ->
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  onEvent(SoundsAndNotificationsEvent.UpdateCooldownMinutes(minutes))
                  showCooldownDialog = false
                }
                .padding(vertical = 8.dp)
            ) {
              RadioButton(
                selected = state.carlignalRule.cooldownMinutes == minutes,
                onClick = {
                  onEvent(SoundsAndNotificationsEvent.UpdateCooldownMinutes(minutes))
                  showCooldownDialog = false
                }
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (minutes == 0) {
                  stringResource(R.string.carlignal_cooldown_off)
                } else {
                  stringResource(R.string.carlignal_cooldown_minutes, minutes)
                }
              )
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showCooldownDialog = false }) {
          Text(stringResource(R.string.carlignal_cancel))
        }
      }
    )
  }

  if (showVipMembersDialog) {
    MemberSelectionDialog(
      title = stringResource(R.string.carlignal_vip_senders_title),
      members = state.groupMembers,
      initialSelection = state.carlignalRule.vipSenderIds,
      onConfirm = {
        onEvent(SoundsAndNotificationsEvent.UpdateVipSenders(it))
        showVipMembersDialog = false
      },
      onDismiss = { showVipMembersDialog = false }
    )
  }

  if (showMutedMembersDialog) {
    MemberSelectionDialog(
      title = stringResource(R.string.carlignal_muted_senders_title),
      members = state.groupMembers,
      initialSelection = state.carlignalRule.mutedSenderIds,
      onConfirm = {
        onEvent(SoundsAndNotificationsEvent.UpdateMutedSenders(it))
        showMutedMembersDialog = false
      },
      onDismiss = { showMutedMembersDialog = false }
    )
  }

  if (showUnmuteDialog) {
    Dialogs.SimpleAlertDialog(
      title = Dialogs.NoTitle,
      body = formatMuteUntil(state.muteUntil),
      confirm = stringResource(R.string.ConversationSettingsFragment__unmute),
      dismiss = stringResource(android.R.string.cancel),
      onConfirm = { onEvent(SoundsAndNotificationsEvent.Unmute) },
      onDismiss = { showUnmuteDialog = false }
    )
  }
}

@Composable
private fun MemberSelectionDialog(
  title: String,
  members: List<GroupMemberOption>,
  initialSelection: Set<String>,
  onConfirm: (Set<String>) -> Unit,
  onDismiss: () -> Unit
) {
  var selected by remember(initialSelection) { mutableStateOf(initialSelection) }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
        items(members, key = { it.serializedId }) { member ->
          val isChecked = selected.contains(member.serializedId)
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                selected = if (isChecked) selected - member.serializedId else selected + member.serializedId
              }
              .padding(vertical = 4.dp)
          ) {
            Checkbox(
              checked = isChecked,
              onCheckedChange = { checked ->
                selected = if (checked) selected + member.serializedId else selected - member.serializedId
              }
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = member.displayName)
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = { onConfirm(selected) }) {
        Text(stringResource(R.string.carlignal_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.carlignal_cancel))
      }
    }
  )
}

private fun formatHour(hour: Int): String {
  return String.format("%02d:00", hour.coerceIn(0, 23))
}

@Composable
fun getMuteSummary(state: SoundsAndNotificationsSettingsState): String {
  val body = mutableListOf<String>()
  if (state.callNotificationSetting == NotificationSetting.ALWAYS_NOTIFY) {
    body.add(stringResource(R.string.MutedNotificationsFragment__calls))
  }
  if (state.hasMentionsSupport && state.mentionSetting == NotificationSetting.ALWAYS_NOTIFY) {
    body.add(stringResource(R.string.MutedNotificationsFragment__mentions))
  }
  if (state.replyNotificationSetting == NotificationSetting.ALWAYS_NOTIFY) {
    body.add(stringResource(R.string.MutedNotificationsFragment__replies))
  }
  return if (body.isNotEmpty()) {
    body.joinToString(", ")
  } else {
    stringResource(CoreUiR.string.preferences__none)
  }
}

@DayNightPreviews
@Composable
private fun SoundsAndNotificationsSettingsScreenMutedPreview() {
  Previews.Preview {
    SoundsAndNotificationsSettingsScreen(
      state = SoundsAndNotificationsSettingsState(
        muteUntil = Long.MAX_VALUE,
        callNotificationSetting = NotificationSetting.ALWAYS_NOTIFY,
        mentionSetting = NotificationSetting.ALWAYS_NOTIFY,
        replyNotificationSetting = NotificationSetting.DO_NOT_NOTIFY,
        hasMentionsSupport = true,
        hasCustomNotificationSettings = false,
        channelConsistencyCheckComplete = true
      ),
      formatMuteUntil = { "Always" },
      onEvent = {},
      onNavigationClick = {},
      onMuteClick = {}
    )
  }
}

@DayNightPreviews
@Composable
private fun SoundsAndNotificationsSettingsScreenUnmutedPreview() {
  Previews.Preview {
    SoundsAndNotificationsSettingsScreen(
      state = SoundsAndNotificationsSettingsState(
        muteUntil = 0L,
        callNotificationSetting = NotificationSetting.ALWAYS_NOTIFY,
        mentionSetting = NotificationSetting.ALWAYS_NOTIFY,
        replyNotificationSetting = NotificationSetting.ALWAYS_NOTIFY,
        hasMentionsSupport = false,
        hasCustomNotificationSettings = true,
        channelConsistencyCheckComplete = true
      ),
      formatMuteUntil = { "" },
      onEvent = {},
      onNavigationClick = {},
      onMuteClick = {}
    )
  }
}
