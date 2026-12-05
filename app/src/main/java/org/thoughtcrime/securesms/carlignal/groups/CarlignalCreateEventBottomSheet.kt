/*
 * Copyright 2026 Carlignal Contributors
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.thoughtcrime.securesms.carlignal.groups

import android.os.Bundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.signal.core.models.recipients.RecipientId
import org.signal.core.ui.BottomSheetUtil
import org.signal.core.ui.compose.BottomSheets
import org.signal.core.ui.compose.ComposeBottomSheetDialogFragment
import org.thoughtcrime.securesms.R
import org.thoughtcrime.securesms.mms.OutgoingMessage
import org.thoughtcrime.securesms.recipients.Recipient
import org.thoughtcrime.securesms.sms.MessageSender
import java.util.concurrent.TimeUnit

/**
 * Composer for stock-Signal-compatible group events with emoji RSVP prompts.
 */
class CarlignalCreateEventBottomSheet : ComposeBottomSheetDialogFragment() {

  override val peekHeightPercentage: Float = 0.85f

  @Composable
  override fun SheetContent() {
    val threadId = requireArguments().getLong(KEY_THREAD_ID)
    val recipientId = RecipientId.from(requireArguments().getString(KEY_RECIPIENT_ID)!!)
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("") }
    var whenText by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      BottomSheets.Handle(modifier = Modifier.align(Alignment.CenterHorizontally))
      Text(
        text = stringResource(R.string.carlignal_event_title_header),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold
      )

      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text(stringResource(R.string.carlignal_event_name_label)) },
        placeholder = { Text(stringResource(R.string.carlignal_event_name_placeholder)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
      )

      OutlinedTextField(
        value = whenText,
        onValueChange = { whenText = it },
        label = { Text(stringResource(R.string.carlignal_event_when_label)) },
        placeholder = { Text(stringResource(R.string.carlignal_event_when_placeholder)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
      )

      OutlinedTextField(
        value = location,
        onValueChange = { location = it },
        label = { Text(stringResource(R.string.carlignal_event_where_label)) },
        placeholder = { Text(stringResource(R.string.carlignal_event_where_placeholder)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
      )

      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text(stringResource(R.string.carlignal_event_notes_label)) },
        placeholder = { Text(stringResource(R.string.carlignal_event_notes_placeholder)) },
        maxLines = 3,
        modifier = Modifier.fillMaxWidth()
      )

      Text(
        text = stringResource(R.string.carlignal_event_compat_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      Spacer(modifier = Modifier.height(4.dp))

      Button(
        onClick = {
          if (title.isBlank() || sending) return@Button
          sending = true
          val body = CarlignalEventFormatter.formatEventMessage(title, whenText, location, notes)
          val appContext = requireContext().applicationContext
          scope.launch {
            withContext(Dispatchers.IO) {
              val recipient = Recipient.resolved(recipientId)
              val outgoing = OutgoingMessage(
                threadRecipient = recipient,
                sentTimeMillis = System.currentTimeMillis(),
                body = body,
                expiresIn = TimeUnit.SECONDS.toMillis(recipient.expiresInSeconds.toLong()),
                isSecure = true
              )
              MessageSender.send(
                appContext,
                outgoing,
                threadId,
                MessageSender.SendType.SIGNAL,
                null,
                null
              )
            }
            dismiss()
          }
        },
        enabled = title.isNotBlank() && !sending,
        modifier = Modifier.fillMaxWidth()
      ) {
        Text(text = stringResource(R.string.carlignal_event_send_button))
      }
    }
  }

  companion object {
    private const val KEY_THREAD_ID = "thread_id"
    private const val KEY_RECIPIENT_ID = "recipient_id"

    @JvmStatic
    fun show(fragmentManager: FragmentManager, threadId: Long, conversationRecipientId: RecipientId) {
      CarlignalCreateEventBottomSheet().apply {
        arguments = Bundle().apply {
          putLong(KEY_THREAD_ID, threadId)
          putString(KEY_RECIPIENT_ID, conversationRecipientId.serialize())
        }
      }.show(fragmentManager, BottomSheetUtil.STANDARD_BOTTOM_SHEET_FRAGMENT_TAG)
    }
  }
}
