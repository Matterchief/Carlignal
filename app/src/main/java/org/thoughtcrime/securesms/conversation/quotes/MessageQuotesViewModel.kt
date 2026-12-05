package org.thoughtcrime.securesms.conversation.quotes

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.core.Completable
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.schedulers.Schedulers
import org.signal.core.models.recipients.RecipientId
import org.thoughtcrime.securesms.conversation.ConversationMessage
import org.thoughtcrime.securesms.conversation.colors.GroupAuthorNameColorHelper
import org.thoughtcrime.securesms.conversation.colors.NameColor
import org.thoughtcrime.securesms.database.SignalDatabase
import org.thoughtcrime.securesms.database.model.MessageId
import org.thoughtcrime.securesms.mms.OutgoingMessage
import org.thoughtcrime.securesms.mms.QuoteMissingState
import org.thoughtcrime.securesms.mms.QuoteModel
import org.thoughtcrime.securesms.recipients.Recipient
import org.thoughtcrime.securesms.sms.MessageSender
import java.util.concurrent.TimeUnit

class MessageQuotesViewModel(
  application: Application,
  private val messageId: MessageId,
  private val conversationRecipientId: RecipientId
) : AndroidViewModel(application) {

  private val groupAuthorNameColorHelper = GroupAuthorNameColorHelper()
  private val repository = MessageQuotesRepository()

  fun getMessages(): Observable<List<ConversationMessage>> {
    return repository
      .getMessagesInQuoteChain(getApplication(), messageId)
      .subscribeOn(Schedulers.io())
      .observeOn(AndroidSchedulers.mainThread())
  }

  fun getNameColorsMap(): Observable<Map<RecipientId, NameColor>> {
    return Observable.just(conversationRecipientId)
      .map { conversationRecipientId ->
        val conversationRecipient = Recipient.resolved(conversationRecipientId)

        if (conversationRecipient.groupId.isPresent) {
          groupAuthorNameColorHelper.getColorMap(conversationRecipient.groupId.get())
        } else {
          emptyMap()
        }
      }
      .subscribeOn(Schedulers.io())
      .observeOn(AndroidSchedulers.mainThread())
  }

  fun sendThreadReply(body: String): Completable {
    return Completable.fromAction {
      val trimmed = body.trim()
      if (trimmed.isEmpty()) return@fromAction

      val rootMessageId = SignalDatabase.messages.getRootOfQuoteChain(messageId)
      val rootRecord = SignalDatabase.messages.getMessageRecordOrNull(rootMessageId.id) ?: return@fromAction
      val conversationRecipient = Recipient.resolved(conversationRecipientId)

      val quoteModel = QuoteModel(
        id = rootRecord.dateSent,
        author = rootRecord.fromRecipient.id,
        text = rootRecord.body,
        missingState = QuoteMissingState.None,
        attachment = null,
        mentions = emptyList(),
        type = QuoteModel.Type.NORMAL,
        bodyRanges = null
      )

      val outgoingMessage = OutgoingMessage(
        threadRecipient = conversationRecipient,
        sentTimeMillis = System.currentTimeMillis(),
        body = trimmed,
        expiresIn = TimeUnit.SECONDS.toMillis(conversationRecipient.expiresInSeconds.toLong()),
        outgoingQuote = quoteModel,
        isSecure = true
      )

      MessageSender.send(
        getApplication(),
        outgoingMessage,
        rootRecord.threadId,
        MessageSender.SendType.SIGNAL,
        null,
        null
      )
    }
      .subscribeOn(Schedulers.io())
      .observeOn(AndroidSchedulers.mainThread())
  }

  class Factory(private val application: Application, private val messageId: MessageId, private val conversationRecipientId: RecipientId) : ViewModelProvider.NewInstanceFactory() {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return modelClass.cast(MessageQuotesViewModel(application, messageId, conversationRecipientId)) as T
    }
  }
}
