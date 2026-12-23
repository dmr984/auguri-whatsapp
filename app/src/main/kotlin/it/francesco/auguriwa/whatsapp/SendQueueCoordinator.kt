package it.francesco.auguriwa.whatsapp

import android.content.Context
import android.content.Intent
import android.widget.Toast
import it.francesco.auguriwa.MainActivity
import it.francesco.auguriwa.data.AuguriRepository
import it.francesco.auguriwa.data.EventCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class QueueItemStatus {
  PENDING,
  OPENED,
  SENT,
  SKIPPED,
}

data class QueueRecipientItem(
  val contactId: String,
  val fullName: String,
  val firstName: String,
  val phoneNumber: String,
  val message: String,
  val saveForNextYear: Boolean = false,
  val status: QueueItemStatus = QueueItemStatus.PENDING,
)

data class SendQueueState(
  val isActive: Boolean = false,
  val campaignId: String = "",
  val campaignTitle: String = "",
  val category: EventCategory = EventCategory.CHRISTMAS,
  val items: List<QueueRecipientItem> = emptyList(),
  val currentIndex: Int = 0,
  val awaitingWhatsAppSend: Boolean = false,
  val lastOpenedTimestamp: Long = 0L,
  val lastError: String? = null,
) {
  val sentCount: Int get() = items.count { it.status == QueueItemStatus.SENT }
  val remainingCount: Int get() = items.count { it.status == QueueItemStatus.PENDING || it.status == QueueItemStatus.OPENED }
  val isFinished: Boolean get() = items.isNotEmpty() && remainingCount == 0
  val currentItem: QueueRecipientItem? get() = items.getOrNull(currentIndex)
}

object SendQueueCoordinator {

  private val lock = Any()
  private val _state = MutableStateFlow(SendQueueState())
  val state: StateFlow<SendQueueState> = _state.asStateFlow()

  fun startQueue(
    campaignId: String,
    campaignTitle: String,
    category: EventCategory,
    items: List<QueueRecipientItem>,
  ) {
    synchronized(lock) {
      _state.value = SendQueueState(
        isActive = items.isNotEmpty(),
        campaignId = campaignId,
        campaignTitle = campaignTitle,
        category = category,
        items = items,
        currentIndex = 0,
        awaitingWhatsAppSend = false,
        lastOpenedTimestamp = 0L,
        lastError = null,
      )
    }
  }

  fun updateItemMessage(contactId: String, newMessage: String, saveForNextYear: Boolean) {
    synchronized(lock) {
      val current = _state.value
      val updated = current.items.map { item ->
        if (item.contactId == contactId) {
          item.copy(message = newMessage, saveForNextYear = saveForNextYear)
        } else {
          item
        }
      }
      _state.value = current.copy(items = updated)
    }
  }

  fun launchItemAt(index: Int, context: Context, repository: AuguriRepository): Boolean {
    val target: QueueRecipientItem
    val settings = repository.state.value.settings
    synchronized(lock) {
      val current = _state.value
      if (!current.isActive || index !in current.items.indices) return false
      target = current.items[index]
      val updatedItems = current.items.mapIndexed { i, item ->
        when {
          i == index -> item.copy(status = QueueItemStatus.OPENED)
          item.status == QueueItemStatus.OPENED -> item.copy(status = QueueItemStatus.PENDING)
          else -> item
        }
      }
      _state.value = current.copy(
        items = updatedItems,
        currentIndex = index,
        awaitingWhatsAppSend = true,
        lastOpenedTimestamp = System.currentTimeMillis(),
        lastError = null,
      )
    }

    val opened = WhatsAppLauncher.openChat(
      context = context,
      rawPhone = target.phoneNumber,
      message = target.message,
      defaultCountryCode = settings.defaultCountryCode,
      preference = settings.whatsAppPreference,
    )
    if (!opened) {
      synchronized(lock) {
        _state.value = _state.value.copy(
          awaitingWhatsAppSend = false,
          lastError = "Impossibile aprire WhatsApp per ${target.firstName}. Verifica che WhatsApp sia installato.",
        )
      }
    }
    return opened
  }

  fun launchCurrent(context: Context, repository: AuguriRepository): Boolean {
    val current = _state.value
    val nextIdx = if (current.currentIndex in current.items.indices &&
      current.items[current.currentIndex].status != QueueItemStatus.SENT &&
      current.items[current.currentIndex].status != QueueItemStatus.SKIPPED
    ) {
      current.currentIndex
    } else {
      current.items.indexOfFirst { it.status == QueueItemStatus.PENDING }
    }
    if (nextIdx < 0) return false
    return launchItemAt(nextIdx, context, repository)
  }

  fun markCurrentSentAndAdvance(
    context: Context,
    repository: AuguriRepository,
    autoLaunchNext: Boolean,
  ) {
    val sentItem: QueueRecipientItem?
    val campaignId: String
    val category: EventCategory
    val nextIndex: Int

    synchronized(lock) {
      val current = _state.value
      if (!current.isActive || current.items.isEmpty()) return

      val idx = current.items.indexOfFirst { it.status == QueueItemStatus.OPENED }
        .takeIf { it >= 0 }
        ?: current.currentIndex.takeIf { it in current.items.indices }
        ?: return

      sentItem = current.items[idx]
      campaignId = current.campaignId
      category = current.category

      val updatedItems = current.items.mapIndexed { i, item ->
        if (i == idx) item.copy(status = QueueItemStatus.SENT) else item
      }
      nextIndex = updatedItems.indexOfFirst { it.status == QueueItemStatus.PENDING }

      _state.value = current.copy(
        items = updatedItems,
        currentIndex = if (nextIndex >= 0) nextIndex else idx,
        awaitingWhatsAppSend = false,
      )
    }

    if (sentItem != null) {
      repository.recordSentGreeting(
        category = category,
        sourceId = campaignId,
        contactId = sentItem.contactId,
        contactFullName = sentItem.fullName,
        contactFirstName = sentItem.firstName,
        phoneNumber = sentItem.phoneNumber,
        sentMessage = sentItem.message,
        saveForNextYear = sentItem.saveForNextYear,
      )
    }

    if (autoLaunchNext) {
      if (nextIndex >= 0) {
        launchItemAt(nextIndex, context, repository)
      } else {
        Toast.makeText(
          context,
          "Tutti gli auguri della coda sono stati inviati!",
          Toast.LENGTH_LONG,
        ).show()
        val returnIntent = Intent(context, MainActivity::class.java).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        try {
          context.startActivity(returnIntent)
        } catch (_: Exception) {
          // Ignore if background activity start is restricted
        }
      }
    }
  }

  fun onReturnedToApp(repository: AuguriRepository, autoMarkSent: Boolean) {
    val toRecord: Triple<EventCategory, String, QueueRecipientItem>?
    synchronized(lock) {
      val current = _state.value
      if (!current.isActive || !current.awaitingWhatsAppSend) return
      val openedIdx = current.items.indexOfFirst { it.status == QueueItemStatus.OPENED }
      if (openedIdx < 0) {
        _state.value = current.copy(awaitingWhatsAppSend = false)
        return
      }
      if (autoMarkSent) {
        val item = current.items[openedIdx]
        val updatedItems = current.items.mapIndexed { i, it ->
          if (i == openedIdx) it.copy(status = QueueItemStatus.SENT) else it
        }
        val nextIdx = updatedItems.indexOfFirst { it.status == QueueItemStatus.PENDING }
        _state.value = current.copy(
          items = updatedItems,
          currentIndex = if (nextIdx >= 0) nextIdx else openedIdx,
          awaitingWhatsAppSend = false,
        )
        toRecord = Triple(current.category, current.campaignId, item)
      } else {
        _state.value = current.copy(awaitingWhatsAppSend = false)
        toRecord = null
      }
    }

    if (toRecord != null) {
      val (category, campaignId, item) = toRecord
      repository.recordSentGreeting(
        category = category,
        sourceId = campaignId,
        contactId = item.contactId,
        contactFullName = item.fullName,
        contactFirstName = item.firstName,
        phoneNumber = item.phoneNumber,
        sentMessage = item.message,
        saveForNextYear = item.saveForNextYear,
      )
    }
  }

  fun skipCurrent() {
    synchronized(lock) {
      val current = _state.value
      if (!current.isActive || current.currentIndex !in current.items.indices) return
      val updated = current.items.mapIndexed { i, item ->
        if (i == current.currentIndex) item.copy(status = QueueItemStatus.SKIPPED) else item
      }
      val nextIdx = updated.indexOfFirst { it.status == QueueItemStatus.PENDING }
      _state.value = current.copy(
        items = updated,
        currentIndex = if (nextIdx >= 0) nextIdx else current.currentIndex,
        awaitingWhatsAppSend = false,
      )
    }
  }

  fun resetItemToPending(contactId: String) {
    synchronized(lock) {
      val current = _state.value
      val updated = current.items.map { item ->
        if (item.contactId == contactId) item.copy(status = QueueItemStatus.PENDING) else item
      }
      val nextIdx = updated.indexOfFirst { it.status == QueueItemStatus.PENDING }
      _state.value = current.copy(
        items = updated,
        currentIndex = if (nextIdx >= 0) nextIdx else current.currentIndex,
      )
    }
  }

  fun clearQueue() {
    synchronized(lock) {
      _state.value = SendQueueState()
    }
  }
}
