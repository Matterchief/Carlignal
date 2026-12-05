/*
 * Copyright 2026 Carlignal Contributors
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.carlignal.notifications

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.signal.core.models.recipients.RecipientId
import org.signal.core.util.logging.Log
import org.thoughtcrime.securesms.dependencies.AppDependencies
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap

/**
 * Local per-group smart notification rules for Carlignal.
 * 100% client-side and compatible with stock Signal servers and clients.
 */
object CarlignalGroupNotificationRules {

  private val TAG = Log.tag(CarlignalGroupNotificationRules::class.java)
  private const val PREFS_NAME = "carlignal_group_notification_rules"
  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  private val lastNotifiedTimestamps = ConcurrentHashMap<String, Long>()

  @Serializable
  data class GroupNotificationRule(
    val keywords: List<String> = emptyList(),
    val vipSenderIds: Set<String> = emptySet(),
    val mutedSenderIds: Set<String> = emptySet(),
    val quietHoursEnabled: Boolean = false,
    val quietStartHour: Int = 22,
    val quietEndHour: Int = 8,
    val cooldownMinutes: Int = 0
  ) {
    fun matchesKeyword(body: String?): Boolean {
      if (body.isNullOrBlank() || keywords.isEmpty()) {
        return false
      }
      return keywords.any { keyword ->
        keyword.isNotBlank() && body.contains(keyword.trim(), ignoreCase = true)
      }
    }

    fun isVipSender(senderId: RecipientId): Boolean {
      return vipSenderIds.contains(senderId.serialize())
    }

    fun isMutedSender(senderId: RecipientId): Boolean {
      return mutedSenderIds.contains(senderId.serialize())
    }

    fun isInQuietHours(currentHour: Int): Boolean {
      if (!quietHoursEnabled) {
        return false
      }
      val start = quietStartHour.coerceIn(0, 23)
      val end = quietEndHour.coerceIn(0, 23)
      return if (start == end) {
        false
      } else if (start < end) {
        currentHour in start until end
      } else {
        currentHour >= start || currentHour < end
      }
    }

    fun shouldSuppressForCooldown(lastNotifiedAtMs: Long, nowMs: Long): Boolean {
      if (cooldownMinutes <= 0 || lastNotifiedAtMs <= 0L) {
        return false
      }
      val cooldownMs = cooldownMinutes * 60_000L
      return (nowMs - lastNotifiedAtMs) < cooldownMs
    }

    fun hasAnyRule(): Boolean {
      return keywords.isNotEmpty() ||
        vipSenderIds.isNotEmpty() ||
        mutedSenderIds.isNotEmpty() ||
        quietHoursEnabled ||
        cooldownMinutes > 0
    }
  }

  @JvmStatic
  fun getRule(groupRecipientId: RecipientId): GroupNotificationRule {
    val prefs = AppDependencies.application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString(groupRecipientId.serialize(), null) ?: return GroupNotificationRule()
    return try {
      json.decodeFromString<GroupNotificationRule>(raw)
    } catch (e: Exception) {
      Log.w(TAG, "Failed to parse Carlignal notification rule for $groupRecipientId", e)
      GroupNotificationRule()
    }
  }

  @JvmStatic
  fun setRule(groupRecipientId: RecipientId, rule: GroupNotificationRule) {
    val prefs = AppDependencies.application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    if (!rule.hasAnyRule()) {
      prefs.edit().remove(groupRecipientId.serialize()).apply()
    } else {
      prefs.edit().putString(groupRecipientId.serialize(), json.encodeToString(rule)).apply()
    }
  }

  @JvmStatic
  fun parseKeywords(raw: String): List<String> {
    return raw.split(',', '\n')
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .distinctBy { it.lowercase() }
  }

  @JvmStatic
  fun currentHourOfDay(): Int {
    return Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
  }

  @JvmStatic
  fun shouldSuppressForCooldown(groupRecipientId: RecipientId, rule: GroupNotificationRule, nowMs: Long = System.currentTimeMillis()): Boolean {
    if (rule.cooldownMinutes <= 0) {
      return false
    }
    val key = groupRecipientId.serialize()
    val last = lastNotifiedTimestamps[key] ?: 0L
    return if (rule.shouldSuppressForCooldown(last, nowMs)) {
      true
    } else {
      lastNotifiedTimestamps[key] = nowMs
      false
    }
  }

  @JvmStatic
  fun resetCooldown(groupRecipientId: RecipientId) {
    lastNotifiedTimestamps.remove(groupRecipientId.serialize())
  }
}
