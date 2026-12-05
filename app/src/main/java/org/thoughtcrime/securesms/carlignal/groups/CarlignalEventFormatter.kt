/*
 * Copyright 2026 Carlignal Contributors
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.carlignal.groups

/**
 * Formats group event announcements into clean, readable plain text with emoji RSVP cues
 * so both Carlignal and stock Signal clients display them seamlessly.
 */
object CarlignalEventFormatter {

  fun formatEventMessage(
    title: String,
    whenText: String,
    location: String = "",
    notes: String = ""
  ): String {
    val cleanTitle = title.trim()
    val cleanWhen = whenText.trim()
    val cleanLocation = location.trim()
    val cleanNotes = notes.trim()

    return buildString {
      append("📅 ").append(cleanTitle)
      if (cleanWhen.isNotEmpty()) {
        append("\n🕒 ").append(cleanWhen)
      }
      if (cleanLocation.isNotEmpty()) {
        append("\n📍 ").append(cleanLocation)
      }
      if (cleanNotes.isNotEmpty()) {
        append("\n📝 ").append(cleanNotes)
      }
      append("\n\nRSVP with a reaction:\n👍 Going · 🤔 Maybe · ❌ Can't make it")
    }
  }
}
