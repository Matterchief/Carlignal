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
import androidx.compose.material3.Surface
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
import org.signal.core.models.recipients.RecipientId
import org.signal.core.ui.BottomSheetUtil
import org.signal.core.ui.compose.BottomSheets
import org.signal.core.ui.compose.ComposeBottomSheetDialogFragment
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.conversation.quotes.MessageQuotesBottomSheet
import org.thoughtcrime.securesms.database.MessageTable
import org.thoughtcrime.securesms.database.SignalDatabase
import org.thoughtcrime.securesms.database.model.MessageId
import org.thoughtcrime.securesms.database.model.MmsMessageRecord
import org.thoughtcrime.securesms.recipients.Recipient

/**
 * Displays all active reply threads in a group chat, sorted by most recent reply.
 * Tapping a thread opens [MessageQuotesBottomSheet] with Carlignal's inline thread reply composer.
 */
class CarlignalThreadsBottomSheet : ComposeBottomSheetDialogFragment() {

  override val peekHeightPercentage: Float = 0.72f

  private data class ThreadSummary(
    val rootMessageId: Long,
    val rootAuthorName: String,
    val rootPreview: String,
    val replyCount: Int,
    val latestReplyTimestamp: Long
  )

  @Composable
  override fun SheetContent() {
    val threadId = requireArguments().getLong(KEY_THREAD_ID)
    val conversationRecipientId = RecipientId.from(requireArguments().getString(KEY_RECIPIENT_ID)!!)

    var threads by remember { mutableStateOf<List<ThreadSummary>?>(null) }

    LaunchedEffect(threadId) {
      threads = withContext(Dispatchers.IO) {
        loadActiveThreads(threadId)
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
        text = stringResource(R.string.carlignal_threads_title),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold
      )
      Spacer(modifier = Modifier.height(12.dp))

      val loaded = threads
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
        loaded.isEmpty() -> {
          Text(
            text = stringResource(R.string.carlignal_threads_empty),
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
            items(loaded, key = { it.rootMessageId }) { summary ->
              ThreadRow(
                summary = summary,
                onClick = {
                  val manager = parentFragmentManager
                  dismiss()
                  MessageQuotesBottomSheet.show(
                    manager,
                    MessageId(summary.rootMessageId),
                    conversationRecipientId
                  )
                }
              )
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
          }
        }
      }
    }
  }

  @Composable
  private fun ThreadRow(
    summary: ThreadSummary,
    onClick: () -> Unit
  ) {
    val relativeTime = DateUtils.getRelativeTimeSpanString(
      summary.latestReplyTimestamp,
      System.currentTimeMillis(),
      DateUtils.MINUTE_IN_MILLIS
    ).toString()

    val countLabel = if (summary.replyCount == 1) {
      stringResource(R.string.carlignal_thread_reply_count_one, summary.replyCount)
    } else {
      stringResource(R.string.carlignal_thread_reply_count_other, summary.replyCount)
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clickable(onClick = onClick)
        .padding(vertical = 12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = summary.rootAuthorName,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
        )
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = MaterialTheme.shapes.small
        ) {
          Text(
            text = countLabel,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
          )
        }
      }
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = summary.rootPreview,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = stringResource(R.string.carlignal_threads_last_reply, relativeTime),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }

  private fun loadActiveThreads(threadId: Long): List<ThreadSummary> {
    val context = requireContext()
    val repliesByRoot = LinkedHashMap<Long, MutableList<Long>>()

    SignalDatabase.messages.getConversation(threadId, 0, 500).use { cursor ->
      MessageTable.mmsReaderFor(cursor).use { reader ->
        for (record in reader) {
          val mms = record as? MmsMessageRecord ?: continue
          if (mms.quote == null || mms.quote!!.groupRecipientId != null) continue
          val rootId = SignalDatabase.messages.getRootOfQuoteChain(MessageId(mms.id)).id
          if (rootId == mms.id) continue
          repliesByRoot.getOrPut(rootId) { mutableListOf() }.add(mms.dateReceived)
        }
      }
    }

    return repliesByRoot.entries.mapNotNull { (rootId, replyTimes) ->
      val rootRecord = SignalDatabase.messages.getMessageRecordOrNull(rootId) ?: return@mapNotNull null
      val author = Recipient.resolved(rootRecord.fromRecipient.id)
      val preview = rootRecord.body.ifBlank { "[Media / Attachment]" }
      ThreadSummary(
        rootMessageId = rootId,
        rootAuthorName = author.getDisplayName(context),
        rootPreview = preview,
        replyCount = replyTimes.size,
        latestReplyTimestamp = replyTimes.maxOrNull() ?: rootRecord.dateReceived
      )
    }.sortedByDescending { it.latestReplyTimestamp }
  }

  companion object {
    private const val KEY_THREAD_ID = "thread_id"
    private const val KEY_RECIPIENT_ID = "recipient_id"

    @JvmStatic
    fun show(fragmentManager: FragmentManager, threadId: Long, conversationRecipientId: RecipientId) {
      CarlignalThreadsBottomSheet().apply {
        arguments = Bundle().apply {
          putLong(KEY_THREAD_ID, threadId)
          putString(KEY_RECIPIENT_ID, conversationRecipientId.serialize())
        }
      }.show(fragmentManager, BottomSheetUtil.STANDARD_BOTTOM_SHEET_FRAGMENT_TAG)
    }
  }
}
