package it.francesco.auguriwa.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate
import java.util.UUID

class AuguriRepository(context: Context) {

  private val appContext = context.applicationContext
  private val dbFile = File(appContext.filesDir, "auguri_db_v1.json")
  private val lock = Any()

  private val json = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  private val _state = MutableStateFlow(loadFromDisk())
  val state: StateFlow<AuguriDatabaseState> = _state.asStateFlow()

  private fun loadFromDisk(): AuguriDatabaseState {
    synchronized(lock) {
      if (!dbFile.exists()) {
        val initial = AuguriDatabaseState()
        saveToDiskLocked(initial)
        return initial
      }
      return try {
        val text = dbFile.readText(Charsets.UTF_8)
        val parsed = json.decodeFromString<AuguriDatabaseState>(text)
        // Ensure all default templates exist even after updates
        val mergedTemplates = DefaultData.defaultTemplates().toMutableMap().apply {
          putAll(parsed.templates)
        }
        val holidays = parsed.holidays.ifEmpty { DefaultData.defaultHolidays() }
        parsed.copy(templates = mergedTemplates, holidays = holidays)
      } catch (_: Exception) {
        val fallback = AuguriDatabaseState()
        saveToDiskLocked(fallback)
        fallback
      }
    }
  }

  private fun saveToDiskLocked(newState: AuguriDatabaseState) {
    val tmp = File(appContext.filesDir, "auguri_db_v1.json.tmp")
    tmp.writeText(json.encodeToString(newState), Charsets.UTF_8)
    if (dbFile.exists()) {
      dbFile.delete()
    }
    if (!tmp.renameTo(dbFile)) {
      dbFile.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
      tmp.delete()
    }
  }

  private fun updateState(transform: (AuguriDatabaseState) -> AuguriDatabaseState): AuguriDatabaseState {
    synchronized(lock) {
      val updated = transform(_state.value)
      saveToDiskLocked(updated)
      _state.value = updated
      return updated
    }
  }

  fun getTemplate(category: EventCategory): String {
    return _state.value.templates[category.name]
      ?: DefaultData.defaultTemplates()[category.name]
      ?: "Ciao {nome}, tantissimi auguri!"
  }

  fun updateTemplate(category: EventCategory, newText: String) {
    updateState { current ->
      val updatedTemplates = current.templates.toMutableMap().apply {
        put(category.name, newText)
      }
      // Keep default Christmas/New Year campaign template synced if user hasn't customized differently?
      // Better: keep templates independent and let users apply template or edit holiday directly.
      current.copy(templates = updatedTemplates)
    }
  }

  fun upsertEvent(event: GreetingEvent): GreetingEvent {
    val normalizedEvent = if (event.id.isBlank()) {
      event.copy(id = "evt_${UUID.randomUUID()}")
    } else {
      event
    }
    updateState { current ->
      val exists = current.events.any { it.id == normalizedEvent.id }
      val newEvents = if (exists) {
        current.events.map { if (it.id == normalizedEvent.id) normalizedEvent else it }
      } else {
        current.events + normalizedEvent
      }
      current.copy(events = newEvents)
    }
    return normalizedEvent
  }

  fun deleteEvent(eventId: String) {
    updateState { current ->
      current.copy(events = current.events.filterNot { it.id == eventId })
    }
  }

  fun updateEventCustomMessage(eventId: String, customMessage: String?) {
    val cleaned = customMessage?.trim()?.takeIf { it.isNotBlank() }
    updateState { current ->
      current.copy(
        events = current.events.map {
          if (it.id == eventId) it.copy(customMessage = cleaned) else it
        }
      )
    }
  }

  fun upsertHoliday(campaign: HolidayCampaign): HolidayCampaign {
    val normalized = if (campaign.id.isBlank()) {
      campaign.copy(id = "hol_${UUID.randomUUID()}")
    } else {
      campaign
    }
    updateState { current ->
      val exists = current.holidays.any { it.id == normalized.id }
      val newHolidays = if (exists) {
        current.holidays.map { if (it.id == normalized.id) normalized else it }
      } else {
        current.holidays + normalized
      }
      current.copy(holidays = newHolidays)
    }
    return normalized
  }

  fun deleteHoliday(holidayId: String) {
    updateState { current ->
      current.copy(holidays = current.holidays.filterNot { it.id == holidayId })
    }
  }

  fun updateHolidayRecipients(holidayId: String, recipients: List<HolidayRecipient>) {
    updateState { current ->
      current.copy(
        holidays = current.holidays.map { holiday ->
          if (holiday.id != holidayId) {
            holiday
          } else {
            // Preserve existing saved customMessage per contact!
            val existingByContact = holiday.recipients.associateBy { it.contactId }
            val merged = recipients.map { r ->
              val existing = existingByContact[r.contactId]
              if (r.customMessage == null && existing?.customMessage != null) {
                r.copy(customMessage = existing.customMessage)
              } else {
                r
              }
            }
            holiday.copy(recipients = merged)
          }
        }
      )
    }
  }

  fun updateHolidayRecipientCustomMessage(
    holidayId: String,
    contactId: String,
    customMessage: String?,
  ) {
    val cleaned = customMessage?.trim()?.takeIf { it.isNotBlank() }
    updateState { current ->
      current.copy(
        holidays = current.holidays.map { holiday ->
          if (holiday.id != holidayId) {
            holiday
          } else {
            holiday.copy(
              recipients = holiday.recipients.map { rec ->
                if (rec.contactId == contactId) rec.copy(customMessage = cleaned) else rec
              }
            )
          }
        }
      )
    }
  }

  fun recordSentGreeting(
    category: EventCategory,
    sourceId: String,
    contactId: String,
    contactFullName: String,
    contactFirstName: String,
    phoneNumber: String,
    sentMessage: String,
    saveForNextYear: Boolean,
  ) {
    val entry = SentHistoryEntry(
      id = "hist_${UUID.randomUUID()}",
      year = LocalDate.now().year,
      timestampMillis = System.currentTimeMillis(),
      category = category,
      sourceId = sourceId,
      contactId = contactId,
      contactFullName = contactFullName,
      contactFirstName = contactFirstName,
      phoneNumber = phoneNumber,
      sentMessage = sentMessage.trim(),
      savedForNextYear = saveForNextYear,
    )
    updateState { current ->
      var updatedEvents = current.events
      var updatedHolidays = current.holidays
      if (saveForNextYear) {
        updatedEvents = current.events.map { evt ->
          if (evt.id == sourceId) evt.copy(customMessage = entry.sentMessage) else evt
        }
        updatedHolidays = current.holidays.map { hol ->
          if (hol.id == sourceId) {
            hol.copy(
              recipients = hol.recipients.map { rec ->
                if (rec.contactId == contactId) rec.copy(customMessage = entry.sentMessage) else rec
              }
            )
          } else {
            hol
          }
        }
      }
      current.copy(
        events = updatedEvents,
        holidays = updatedHolidays,
        history = (listOf(entry) + current.history).take(500),
      )
    }
  }

  fun deleteHistoryEntry(entryId: String) {
    updateState { current ->
      current.copy(history = current.history.filterNot { it.id == entryId })
    }
  }

  fun importBirthdaysFromContacts(contacts: List<PhoneContact>): Int {
    val settings = _state.value.settings
    var addedCount = 0
    updateState { current ->
      val existingBirthdays = current.events
        .filter { it.category == EventCategory.BIRTHDAY }
        .map { "${it.contactId}::${it.month}-${it.day}" }
        .toMutableSet()

      val newEvents = current.events.toMutableList()
      for (contact in contacts) {
        val month = contact.birthdayMonth ?: continue
        val day = contact.birthdayDay ?: continue
        val key = "${contact.id}::$month-$day"
        if (existingBirthdays.add(key)) {
          newEvents.add(
            GreetingEvent(
              id = "evt_bday_${UUID.randomUUID()}",
              category = EventCategory.BIRTHDAY,
              contactId = contact.id,
              contactFullName = contact.fullName,
              contactFirstName = contact.firstName,
              phoneNumber = contact.phoneNumber,
              month = month,
              day = day,
              hour = settings.defaultReminderHour,
              minute = settings.defaultReminderMinute,
              notifyEnabled = true,
            )
          )
          addedCount++
        }
      }
      current.copy(events = newEvents)
    }
    return addedCount
  }

  fun updateSettings(transform: (AppSettings) -> AppSettings) {
    updateState { current ->
      current.copy(settings = transform(current.settings))
    }
  }

  fun findEvent(eventId: String): GreetingEvent? =
    _state.value.events.firstOrNull { it.id == eventId }

  fun findHoliday(holidayId: String): HolidayCampaign? =
    _state.value.holidays.firstOrNull { it.id == holidayId }

  fun latestHistoryFor(sourceId: String, contactId: String): SentHistoryEntry? =
    _state.value.history.firstOrNull { it.sourceId == sourceId && it.contactId == contactId }
}
