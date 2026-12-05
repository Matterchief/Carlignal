/*
 * Copyright 2026 Carlignal Contributors
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.carlignal.groups

import android.os.Bundle
import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.signal.core.ui.BottomSheetUtil
import org.signal.core.ui.compose.BottomSheets
import org.signal.core.ui.compose.ComposeBottomSheetDialogFragment
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.conversation.ConversationBottomSheetCallback
import org.thoughtcrime.securesms.database.MessageTable
import org.thoughtcrime.securesms.database.SignalDatabase
import org.thoughtcrime.securesms.database.model.MessageRecord
import org.thoughtcrime.securesms.database.model.MmsMessageRecord
import org.thoughtcrime.securesms.recipients.Recipient
import org.thoughtcrime.securesms.util.fragments.findListener

/**
 * Group Catch-Up Digest: summarizes recent mentions/replies to you, active polls,
 * pinned messages, and shared links so you don't have to scroll through hundreds of messages.
 */
class CarlignalCatchUpBottomSheet : ComposeBottomSheetDialogFragment() {

  override val peekHeightPercentage: Float = 0.78f

  private data class DigestItem(
    val record: MessageRecord,
    val authorName: String,
    val preview: String,
    val timestamp: Long
  )

  private data class CatchUpDigest(
    val mentionsAndReplies: List<DigestItem>,
    val activePolls: List<DigestItem>,
    val pinnedMessages: List<DigestItem>,
    val recentLinks: List<DigestItem>
  ) {
    val isEmpty: Boolean
      get() = mentionsAndReplies.isEmpty() && activePolls.isEmpty() && pinnedMessages.isEmpty() && recentLinks.isEmpty()
  }

  @Composable
  override fun SheetContent() {
    val threadId = requireArguments().getLong(KEY_THREAD_ID)
    var digest by remember { mutableStateOf<CatchUpDigest?>(null) }

    LaunchedEffect(threadId) {
      digest = withContext(Dispatchers.IO) {
        buildDigest(threadId)
      }
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp)
    ) {
      BottomSheets.Handle(modifier = Modifier.align(Alignment.CenterHorizontally))
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = stringResource(R.string.carlignal_catch_up_title),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold
      )
      Text(
        text = stringResource(R.string.carlignal_catch_up_subtitle),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Spacer(modifier = Modifier.height(12.dp))

      val loaded = digest
      when {
        loaded == null -> {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 32.dp),
            contentAlignment = Alignment.Center
          ) {
            CircularProgressIndicator()
          }
        }
        loaded.isEmpty -> {
          Text(
            text = stringResource(R.string.carlignal_catch_up_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 24.dp)
          )
        }
        else -> {
          LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
          ) {
            if (loaded.mentionsAndReplies.isNotEmpty()) {
              item { SectionTitle(stringResource(R.string.carlignal_catch_up_section_mentions)) }
              items(loaded.mentionsAndReplies, key = { "m_${it.record.id}" }) { item ->
                DigestRow(item = item, onClick = { jumpTo(item.record) })
              }
            }
            if (loaded.activePolls.isNotEmpty()) {
              item { SectionTitle(stringResource(R.string.carlignal_catch_up_section_polls)) }
              items(loaded.activePolls, key = { "p_${it.record.id}" }) { item ->
                DigestRow(item = item, onClick = { jumpTo(item.record) })
              }
            }
            if (loaded.pinnedMessages.isNotEmpty()) {
              item { SectionTitle(stringResource(R.string.carlignal_catch_up_section_pins)) }
              items(loaded.pinnedMessages, key = { "pin_${it.record.id}" }) { item ->
                DigestRow(item = item, onClick = { jumpTo(item.record) })
              }
            }
            if (loaded.recentLinks.isNotEmpty()) {
              item { SectionTitle(stringResource(R.string.carlignal_catch_up_section_links)) }
              items(loaded.recentLinks, key = { "l_${it.record.id}" }) { item ->
                DigestRow(item = item, onClick = { jumpTo(item.record) })
              }
            }
          }
        }
      }
    }
  }

  @Composable
  private fun SectionTitle(title: String) {
    Text(
      text = title,
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.primary,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
    )
  }

  @Composable
  private fun DigestRow(item: DigestItem, onClick: () -> Unit) {
    val relativeTime = DateUtils.getRelativeTimeSpanString(
      item.timestamp,
      System.currentTimeMillis(),
      DateUtils.MINUTE_IN_MILLIS
    ).toString()

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clickable(onClick = onClick)
        .padding(vertical = 8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = item.authorName,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
        )
        Text(
          text = relativeTime,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = item.preview,
        style = MaterialTheme.typography.bodyMedium,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )
      Spacer(modifier = Modifier.height(6.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    }
  }

  private fun jumpTo(record: MessageRecord) {
    dismiss()
    findListener<ConversationBottomSheetCallback>()?.jumpToMessage(record)
  }

  private fun buildDigest(threadId: Long): CatchUpDigest {
    val context = requireContext()
    val selfId = Recipient.self().id
    val mentionsAndReplies = mutableListOf<DigestItem>()
    val activePolls = mutableListOf<DigestItem>()
    val recentLinks = mutableListOf<DigestItem>()

    val pinned = SignalDatabase.messages.getPinnedMessages(threadId, true).map { rec ->
      DigestItem(
        record = rec,
        authorName = Recipient.resolved(rec.fromRecipient.id).getDisplayName(context),
        preview = rec.body.ifBlank { "[Pinned attachment]" },
        timestamp = rec.dateReceived
      )
    }

    SignalDatabase.messages.getConversation(threadId, 0, 300).use { cursor ->
      MessageTable.mmsReaderFor(cursor).use { reader ->
        for (record in reader) {
          val mms = record as? MmsMessageRecord ?: continue
          val authorName = Recipient.resolved(mms.fromRecipient.id).getDisplayName(context)

          val isReplyToSelf = !mms.isOutgoing && mms.quote?.author == selfId
          if ((mms.hasSelfMention() || isReplyToSelf) && mentionsAndReplies.size < 15) {
            mentionsAndReplies += DigestItem(
              record = mms,
              authorName = authorName,
              preview = mms.body.ifBlank { "[Replied with media]" },
              timestamp = mms.dateReceived
            )
          }

          val poll = mms.poll
          if (poll != null && !poll.hasEnded && activePolls.size < 10) {
            activePolls += DigestItem(
              record = mms,
              authorName = authorName,
              preview = "📊 ${poll.question}",
              timestamp = mms.dateReceived
            )
          }

          val hasLink = mms.linkPreviews.isNotEmpty() || URL_REGEX.containsMatchIn(mms.body)
          if (hasLink && recentLinks.size < 12) {
            recentLinks += DigestItem(
              record = mms,
              authorName = authorName,
              preview = mms.body.ifBlank { mms.linkPreviews.firstOrNull()?.url ?: "[Link]" },
              timestamp = mms.dateReceived
            )
          }
        }
      }
    }

    return CatchUpDigest(
      mentionsAndReplies = mentionsAndReplies,
      activePolls = activePolls,
      pinnedMessages = pinned,
      recentLinks = recentLinks
    )
  }

  companion object {
    private const val KEY_THREAD_ID = "thread_id"
    private val URL_REGEX = Regex("https?://\\S+", RegexOption.IGNORE_CASE)

    @JvmStatic
    fun show(fragmentManager: FragmentManager, threadId: Long) {
      CarlignalCatchUpBottomSheet().apply {
        arguments = Bundle().apply {
          putLong(KEY_THREAD_ID, threadId)
        }
      }.show(fragmentManager, BottomSheetUtil.STANDARD_BOTTOM_SHEET_FRAGMENT_TAG)
    }
  }
}
