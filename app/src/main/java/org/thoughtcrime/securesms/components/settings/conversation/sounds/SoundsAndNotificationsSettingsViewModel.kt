package org.thoughtcrime.securesms.components.settings.conversation.sounds

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.signal.core.models.recipients.RecipientId
import org.thoughtcrime.securesms.carlignal.notifications.CarlignalGroupNotificationRules
import org.thoughtcrime.securesms.database.GroupTable
import org.thoughtcrime.securesms.database.RecipientTable.NotificationSetting
import org.thoughtcrime.securesms.database.SignalDatabase
import org.thoughtcrime.securesms.dependencies.AppDependencies
import org.thoughtcrime.securesms.notifications.NotificationChannels
import org.thoughtcrime.securesms.recipients.Recipient
import org.thoughtcrime.securesms.recipients.RecipientForeverObserver

class SoundsAndNotificationsSettingsViewModel(
  private val recipientId: RecipientId
) : ViewModel(), RecipientForeverObserver {

  private val _state = MutableStateFlow(SoundsAndNotificationsSettingsState())
  val state: StateFlow<SoundsAndNotificationsSettingsState> = _state

  private val liveRecipient = Recipient.live(recipientId)

  init {
    liveRecipient.observeForever(this)
    onRecipientChanged(liveRecipient.get())

    viewModelScope.launch(Dispatchers.IO) {
      if (NotificationChannels.supported()) {
        NotificationChannels.getInstance().ensureCustomChannelConsistency()
      }
      val recipient = Recipient.resolved(recipientId)
      val rule = if (recipient.isGroup) {
        CarlignalGroupNotificationRules.getRule(recipientId)
      } else {
        CarlignalGroupNotificationRules.GroupNotificationRule()
      }
      val members = if (recipient.isGroup && recipient.groupId.isPresent) {
        val context = AppDependencies.application
        SignalDatabase.groups.getGroupMembers(recipient.groupId.get(), GroupTable.MemberSet.FULL_MEMBERS_EXCLUDING_SELF)
          .map { member ->
            GroupMemberOption(
              serializedId = member.id.serialize(),
              displayName = member.getDisplayName(context)
            )
          }
          .sortedBy { it.displayName.lowercase() }
      } else {
        emptyList()
      }
      _state.update {
        it.copy(
          channelConsistencyCheckComplete = true,
          carlignalRule = rule,
          groupMembers = members
        )
      }
    }
  }

  override fun onRecipientChanged(recipient: Recipient) {
    _state.update {
      it.copy(
        recipientId = recipientId,
        isGroup = recipient.isGroup,
        muteUntil = if (recipient.isMuted) recipient.muteUntil else 0L,
        mentionSetting = recipient.mentionSetting,
        callNotificationSetting = recipient.callNotificationSetting,
        replyNotificationSetting = recipient.replyNotificationSetting,
        hasMentionsSupport = recipient.isPushV2Group,
        hasCustomNotificationSettings = recipient.notificationChannel != null || !NotificationChannels.supported(),
        unreadReminders = recipient.unreadReminderSetting
      )
    }
  }

  override fun onCleared() {
    liveRecipient.removeForeverObserver(this)
  }

  fun onEvent(event: SoundsAndNotificationsEvent) {
    when (event) {
      is SoundsAndNotificationsEvent.SetMuteUntil -> applySetMuteUntil(event.muteUntil)
      is SoundsAndNotificationsEvent.Unmute -> applySetMuteUntil(0L)
      is SoundsAndNotificationsEvent.NavigateToCustomNotifications -> Unit // Navigation handled by UI
      is SoundsAndNotificationsEvent.NavigateToMutedNotifications -> Unit // Navigation handled by UI
      is SoundsAndNotificationsEvent.SetUnreadReminder -> applySetUnreadReminder(event.setting)
      is SoundsAndNotificationsEvent.UpdateKeywords -> updateCarlignalRule { it.copy(keywords = event.keywords) }
      is SoundsAndNotificationsEvent.UpdateQuietHours -> updateCarlignalRule {
        it.copy(
          quietHoursEnabled = event.enabled,
          quietStartHour = event.startHour.coerceIn(0, 23),
          quietEndHour = event.endHour.coerceIn(0, 23)
        )
      }
      is SoundsAndNotificationsEvent.UpdateCooldownMinutes -> {
        CarlignalGroupNotificationRules.resetCooldown(recipientId)
        updateCarlignalRule { it.copy(cooldownMinutes = event.minutes.coerceAtLeast(0)) }
      }
      is SoundsAndNotificationsEvent.UpdateVipSenders -> updateCarlignalRule { it.copy(vipSenderIds = event.senderIds) }
      is SoundsAndNotificationsEvent.UpdateMutedSenders -> updateCarlignalRule { it.copy(mutedSenderIds = event.senderIds) }
    }
  }

  private fun updateCarlignalRule(
    transform: (CarlignalGroupNotificationRules.GroupNotificationRule) -> CarlignalGroupNotificationRules.GroupNotificationRule
  ) {
    val updated = transform(_state.value.carlignalRule)
    _state.update { it.copy(carlignalRule = updated) }
    viewModelScope.launch(Dispatchers.IO) {
      CarlignalGroupNotificationRules.setRule(recipientId, updated)
    }
  }

  private fun applySetMuteUntil(muteUntil: Long) {
    viewModelScope.launch(Dispatchers.Default) {
      SignalDatabase.recipients.setMuted(recipientId, muteUntil)
    }
  }

  private fun applySetUnreadReminder(setting: NotificationSetting) {
    viewModelScope.launch(Dispatchers.Default) {
      SignalDatabase.recipients.setUnreadReminder(recipientId, setting)
    }
  }

  class Factory(private val recipientId: RecipientId) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return requireNotNull(modelClass.cast(SoundsAndNotificationsSettingsViewModel(recipientId)))
    }
  }
}
