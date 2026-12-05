/*
 * Copyright 2026 Carlignal Contributors
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.carlignal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.signal.core.models.recipients.RecipientId
import org.thoughtcrime.securesms.carlignal.groups.CarlignalEventFormatter
import org.thoughtcrime.securesms.carlignal.notifications.CarlignalGroupNotificationRules
import org.thoughtcrime.securesms.carlignal.notifications.CarlignalGroupNotificationRules.GroupNotificationRule

class CarlignalFeaturesTest {

  @Test
  fun keywordMatching_isCaseInsensitiveAndTrimmed() {
    val rule = GroupNotificationRule(keywords = CarlignalGroupNotificationRules.parseKeywords(" urgent, DINNER , @all , urgent "))
    assertEquals(listOf("urgent", "DINNER", "@all"), rule.keywords)
    assertTrue(rule.matchesKeyword("Hey everyone, URGENT update!"))
    assertTrue(rule.matchesKeyword("Who wants dinner tonight?"))
    assertFalse(rule.matchesKeyword("Just chatting about movies"))
    assertFalse(rule.matchesKeyword(null))
  }

  @Test
  fun quietHours_handlesOvernightAndSameDayRanges() {
    val overnight = GroupNotificationRule(quietHoursEnabled = true, quietStartHour = 22, quietEndHour = 8)
    assertTrue(overnight.isInQuietHours(22))
    assertTrue(overnight.isInQuietHours(23))
    assertTrue(overnight.isInQuietHours(0))
    assertTrue(overnight.isInQuietHours(7))
    assertFalse(overnight.isInQuietHours(8))
    assertFalse(overnight.isInQuietHours(15))

    val daytime = GroupNotificationRule(quietHoursEnabled = true, quietStartHour = 9, quietEndHour = 17)
    assertTrue(daytime.isInQuietHours(9))
    assertTrue(daytime.isInQuietHours(12))
    assertFalse(daytime.isInQuietHours(17))
    assertFalse(daytime.isInQuietHours(21))

    val disabled = GroupNotificationRule(quietHoursEnabled = false, quietStartHour = 0, quietEndHour = 23)
    assertFalse(disabled.isInQuietHours(12))
  }

  @Test
  fun cooldown_suppressesWithinWindowAndAllowsAfter() {
    val rule = GroupNotificationRule(cooldownMinutes = 5)
    val t0 = 1_000_000L
    assertFalse(rule.shouldSuppressForCooldown(0L, t0))
    assertTrue(rule.shouldSuppressForCooldown(t0, t0 + 60_000L))
    assertTrue(rule.shouldSuppressForCooldown(t0, t0 + 299_999L))
    assertFalse(rule.shouldSuppressForCooldown(t0, t0 + 300_000L))
  }

  @Test
  fun vipAndMutedSenders_matchSerializedRecipientId() {
    val alice = RecipientId.from(42L)
    val bob = RecipientId.from(99L)
    val rule = GroupNotificationRule(
      vipSenderIds = setOf(alice.serialize()),
      mutedSenderIds = setOf(bob.serialize())
    )
    assertTrue(rule.isVipSender(alice))
    assertFalse(rule.isVipSender(bob))
    assertTrue(rule.isMutedSender(bob))
    assertFalse(rule.isMutedSender(alice))
  }

  @Test
  fun eventFormatter_outputsCleanStockCompatibleText() {
    val formatted = CarlignalEventFormatter.formatEventMessage(
      title = "Friday Game Night",
      whenText = "Fri 8:00 PM",
      location = "Carl's place",
      notes = "Bring snacks"
    )
    assertTrue(formatted.contains("📅 Friday Game Night"))
    assertTrue(formatted.contains("🕒 Fri 8:00 PM"))
    assertTrue(formatted.contains("📍 Carl's place"))
    assertTrue(formatted.contains("📝 Bring snacks"))
    assertTrue(formatted.contains("👍 Going"))
  }
}
