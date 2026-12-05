package org.thoughtcrime.securesms.components.settings.conversation.sounds

import org.signal.core.models.recipients.RecipientId
import org.thoughtcrime.securesms.carlignal.notifications.CarlignalGroupNotificationRules
import org.thoughtcrime.securesms.database.RecipientTable.NotificationSetting
import org.thoughtcrime.securesms.recipients.Recipient

data class GroupMemberOption(
  val serializedId: String,
  val displayName: String
)

data class SoundsAndNotificationsSettingsState(
  val recipientId: RecipientId = Recipient.UNKNOWN.id,
  val isGroup: Boolean = false,
  val muteUntil: Long = 0L,
  val mentionSetting: NotificationSetting = NotificationSetting.ALWAYS_NOTIFY,
  val callNotificationSetting: NotificationSetting = NotificationSetting.ALWAYS_NOTIFY,
  val replyNotificationSetting: NotificationSetting = NotificationSetting.ALWAYS_NOTIFY,
  val hasCustomNotificationSettings: Boolean = false,
  val hasMentionsSupport: Boolean = false,
  val channelConsistencyCheckComplete: Boolean = false,
  val unreadReminders: NotificationSetting = NotificationSetting.ALWAYS_NOTIFY,
  val carlignalRule: CarlignalGroupNotificationRules.GroupNotificationRule = CarlignalGroupNotificationRules.GroupNotificationRule(),
  val groupMembers: List<GroupMemberOption> = emptyList()
) {
  val isMuted = muteUntil > 0
}
