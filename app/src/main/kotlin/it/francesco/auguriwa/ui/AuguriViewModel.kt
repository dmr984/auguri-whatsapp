package it.francesco.auguriwa.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import it.francesco.auguriwa.AuguriApp
import it.francesco.auguriwa.data.AppSettings
import it.francesco.auguriwa.data.AuguriDatabaseState
import it.francesco.auguriwa.data.ContactsReader
import it.francesco.auguriwa.data.EventCategory
import it.francesco.auguriwa.data.GreetingEvent
import it.francesco.auguriwa.data.HolidayCampaign
import it.francesco.auguriwa.data.HolidayRecipient
import it.francesco.auguriwa.data.PhoneContact
import it.francesco.auguriwa.data.SentHistoryEntry
import it.francesco.auguriwa.domain.GreetingLogic
import it.francesco.auguriwa.notifications.GreetingNotificationHelper
import it.francesco.auguriwa.notifications.GreetingScheduler
import it.francesco.auguriwa.whatsapp.QueueRecipientItem
import it.francesco.auguriwa.whatsapp.SendQueueCoordinator
import it.francesco.auguriwa.whatsapp.SendQueueState
import it.francesco.auguriwa.whatsapp.WhatsAppLauncher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuguriViewModel : ViewModel() {

  private val repository = AuguriApp.instance.repository

  val dbState: StateFlow<AuguriDatabaseState> = repository.state
  val queueState: StateFlow<SendQueueState> = SendQueueCoordinator.state

  private val _contacts = MutableStateFlow<List<PhoneContact>>(emptyList())
  val contacts: StateFlow<List<PhoneContact>> = _contacts.asStateFlow()

  private val _isLoadingContacts = MutableStateFlow(false)
  val isLoadingContacts: StateFlow<Boolean> = _isLoadingContacts.asStateFlow()

  private val _hasContactsPermission = MutableStateFlow(false)
  val hasContactsPermission: StateFlow<Boolean> = _hasContactsPermission.asStateFlow()

  private val _snackbarMessage = MutableStateFlow<String?>(null)
  val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

  private val _pendingOpenEventId = MutableStateFlow<String?>(null)
  val pendingOpenEventId: StateFlow<String?> = _pendingOpenEventId.asStateFlow()

  private val _pendingOpenHolidayId = MutableStateFlow<String?>(null)
  val pendingOpenHolidayId: StateFlow<String?> = _pendingOpenHolidayId.asStateFlow()

  private val _showQueueScreen = MutableStateFlow(false)
  val showQueueScreen: StateFlow<Boolean> = _showQueueScreen.asStateFlow()

  fun clearSnackbar() {
    _snackbarMessage.value = null
  }

  fun showMessage(msg: String) {
    _snackbarMessage.value = msg
  }

  fun handleNotificationDeepLink(eventId: String?, holidayId: String?) {
    if (!eventId.isNullOrBlank()) {
      _pendingOpenEventId.value = eventId
    }
    if (!holidayId.isNullOrBlank()) {
      _pendingOpenHolidayId.value = holidayId
    }
  }

  fun clearPendingEventDeepLink() {
    _pendingOpenEventId.value = null
  }

  fun clearPendingHolidayDeepLink() {
    _pendingOpenHolidayId.value = null
  }

  fun openQueueScreen() {
    _showQueueScreen.value = true
  }

  fun closeQueueScreen() {
    _showQueueScreen.value = false
  }

  fun refreshContactsIfPermitted(context: Context) {
    val granted = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.READ_CONTACTS,
    ) == PackageManager.PERMISSION_GRANTED
    _hasContactsPermission.value = granted
    if (!granted) return

    viewModelScope.launch {
      _isLoadingContacts.value = true
      try {
        val code = repository.state.value.settings.defaultCountryCode
        _contacts.value = ContactsReader.loadPhoneContacts(context, code)
      } catch (_: Exception) {
        _snackbarMessage.value = "Impossibile leggere la rubrica in questo momento."
      } finally {
        _isLoadingContacts.value = false
      }
    }
  }

  fun importBirthdaysFromContacts(context: Context) {
    val list = _contacts.value
    if (list.isEmpty()) {
      _snackbarMessage.value = "Carica prima i contatti dalla rubrica."
      return
    }
    val imported = repository.importBirthdaysFromContacts(list)
    GreetingScheduler.rescheduleAll(context, repository.state.value)
    _snackbarMessage.value = if (imported > 0) {
      "Importati $imported compleanni dalla rubrica nel calendario!"
    } else {
      "Tutti i compleanni presenti in rubrica sono già nel calendario."
    }
  }

  fun saveEvent(context: Context, event: GreetingEvent) {
    val saved = repository.upsertEvent(event)
    GreetingScheduler.scheduleEvent(context, saved)
    _snackbarMessage.value = "Salvato: ${saved.category.labelIt} di ${saved.contactFirstName}"
  }

  fun deleteEvent(context: Context, eventId: String) {
    repository.deleteEvent(eventId)
    GreetingScheduler.cancel(context, GreetingScheduler.TYPE_EVENT, eventId)
    _snackbarMessage.value = "Evento eliminato dal calendario."
  }

  fun updateEventCustomMessage(eventId: String, message: String?) {
    repository.updateEventCustomMessage(eventId, message)
    _snackbarMessage.value = if (message.isNullOrBlank()) {
      "Ripristinato il testo predefinito per questo contatto."
    } else {
      "Messaggio personalizzato salvato per i prossimi anni."
    }
  }

  fun saveHoliday(context: Context, campaign: HolidayCampaign) {
    val saved = repository.upsertHoliday(campaign)
    GreetingScheduler.scheduleHoliday(context, saved)
    _snackbarMessage.value = "Lista \"${saved.title}\" salvata e programmata."
  }

  fun deleteHoliday(context: Context, holidayId: String) {
    repository.deleteHoliday(holidayId)
    GreetingScheduler.cancel(context, GreetingScheduler.TYPE_HOLIDAY, holidayId)
    _snackbarMessage.value = "Lista eliminata."
  }

  fun updateHolidayRecipients(context: Context, holidayId: String, recipients: List<HolidayRecipient>) {
    repository.updateHolidayRecipients(holidayId, recipients)
    repository.findHoliday(holidayId)?.let { GreetingScheduler.scheduleHoliday(context, it) }
    _snackbarMessage.value = "Aggiornati ${recipients.size} contatti selezionati."
  }

  fun updateHolidayRecipientCustomMessage(
    holidayId: String,
    contactId: String,
    message: String?,
  ) {
    repository.updateHolidayRecipientCustomMessage(holidayId, contactId, message)
    _snackbarMessage.value = if (message.isNullOrBlank()) {
      "Ripristinato il messaggio della festività."
    } else {
      "Messaggio personalizzato salvato per l'anno prossimo!"
    }
  }

  fun updateTemplate(category: EventCategory, text: String) {
    repository.updateTemplate(category, text)
    _snackbarMessage.value = "Testo preimpostato per ${category.labelIt} salvato."
  }

  fun resolveEventMessage(event: GreetingEvent): String {
    val template = repository.getTemplate(event.category)
    return GreetingLogic.resolveEffectiveMessage(
      customMessage = event.customMessage,
      defaultTemplate = template,
      firstName = event.contactFirstName,
    )
  }

  fun latestHistoryFor(sourceId: String, contactId: String): SentHistoryEntry? =
    repository.latestHistoryFor(sourceId, contactId)

  fun sendSingleGreeting(
    context: Context,
    event: GreetingEvent,
    finalMessage: String,
    saveForNextYear: Boolean,
  ) {
    val settings = repository.state.value.settings
    val opened = WhatsAppLauncher.openChat(
      context = context,
      rawPhone = event.phoneNumber,
      message = finalMessage,
      defaultCountryCode = settings.defaultCountryCode,
      preference = settings.whatsAppPreference,
    )
    if (opened) {
      repository.recordSentGreeting(
        category = event.category,
        sourceId = event.id,
        contactId = event.contactId,
        contactFullName = event.contactFullName,
        contactFirstName = event.contactFirstName,
        phoneNumber = event.phoneNumber,
        sentMessage = finalMessage,
        saveForNextYear = saveForNextYear,
      )
      _snackbarMessage.value = if (saveForNextYear) {
        "WhatsApp aperto per ${event.contactFirstName} e messaggio salvato anche per l'anno prossimo!"
      } else {
        "WhatsApp aperto per ${event.contactFirstName}."
      }
    } else {
      _snackbarMessage.value = "WhatsApp non trovato sul dispositivo."
    }
  }

  fun startHolidayQueue(holiday: HolidayCampaign) {
    if (holiday.recipients.isEmpty()) {
      _snackbarMessage.value = "Seleziona prima almeno un contatto dalla rubrica per ${holiday.title}."
      return
    }
    val items = holiday.recipients.map { rec ->
      val resolved = GreetingLogic.resolveEffectiveMessage(
        customMessage = rec.customMessage,
        defaultTemplate = holiday.templateText,
        firstName = rec.contactFirstName,
      )
      QueueRecipientItem(
        contactId = rec.contactId,
        fullName = rec.contactFullName,
        firstName = rec.contactFirstName,
        phoneNumber = rec.phoneNumber,
        message = resolved,
        saveForNextYear = !rec.customMessage.isNullOrBlank(),
      )
    }
    SendQueueCoordinator.startQueue(
      campaignId = holiday.id,
      campaignTitle = holiday.title,
      category = holiday.category,
      items = items,
    )
    _showQueueScreen.value = true
  }

  fun launchCurrentQueueItem(context: Context) {
    val ok = SendQueueCoordinator.launchCurrent(context, repository)
    if (!ok) {
      _snackbarMessage.value = "Impossibile aprire WhatsApp. Controlla che l'app sia installata."
    }
  }

  fun launchQueueItemAt(index: Int, context: Context) {
    SendQueueCoordinator.launchItemAt(index, context, repository)
  }

  fun markCurrentSentAndNext(context: Context, autoLaunchNext: Boolean) {
    SendQueueCoordinator.markCurrentSentAndAdvance(context, repository, autoLaunchNext)
  }

  fun skipCurrentQueueItem() {
    SendQueueCoordinator.skipCurrent()
  }

  fun updateQueueItemMessage(contactId: String, newMessage: String, saveForNextYear: Boolean) {
    SendQueueCoordinator.updateItemMessage(contactId, newMessage, saveForNextYear)
  }

  fun resetQueueItem(contactId: String) {
    SendQueueCoordinator.resetItemToPending(contactId)
  }

  fun closeAndClearQueue() {
    SendQueueCoordinator.clearQueue()
    _showQueueScreen.value = false
  }

  fun onAppResumed() {
    val autoMark = repository.state.value.settings.autoMarkSentOnReturn
    SendQueueCoordinator.onReturnedToApp(repository, autoMarkSent = autoMark)
  }

  fun applyHistoryAsDefaultForNextYear(entry: SentHistoryEntry) {
    val event = repository.findEvent(entry.sourceId)
    if (event != null) {
      repository.updateEventCustomMessage(event.id, entry.sentMessage)
      _snackbarMessage.value = "Messaggio salvato per ${entry.contactFirstName} anche per il prossimo anno!"
      return
    }
    val holiday = repository.findHoliday(entry.sourceId)
    if (holiday != null) {
      repository.updateHolidayRecipientCustomMessage(holiday.id, entry.contactId, entry.sentMessage)
      _snackbarMessage.value = "Messaggio salvato per ${entry.contactFirstName} (${holiday.title}) per il prossimo anno!"
      return
    }
    _snackbarMessage.value = "Evento originale non più presente nel calendario."
  }

  fun deleteHistoryEntry(id: String) {
    repository.deleteHistoryEntry(id)
  }

  fun updateSettings(context: Context, transform: (AppSettings) -> AppSettings) {
    repository.updateSettings(transform)
    GreetingScheduler.rescheduleAll(context, repository.state.value)
  }

  fun triggerTestNotification(context: Context) {
    val sent = GreetingNotificationHelper.showTestNotification(context)
    _snackbarMessage.value = if (sent) {
      "Notifica di prova inviata! Controlla la barra delle notifiche."
    } else {
      "Concedi prima il permesso Notifiche per vedere gli avvisi."
    }
  }
}
