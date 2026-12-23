package it.francesco.auguriwa.data

import kotlinx.serialization.Serializable

@Serializable
enum class EventCategory(
  val labelIt: String,
  val emoji: String,
  val colorHex: Long,
) {
  BIRTHDAY("Compleanno", "🎂", 0xFFE11D48),
  NAME_DAY("Onomastico", "🌟", 0xFFD97706),
  CHRISTMAS("Natale", "🎄", 0xFF15803D),
  NEW_YEAR("Capodanno", "🥂", 0xFF2563EB),
  CUSTOM("Evento", "💌", 0xFF0D9488),
}

@Serializable
enum class WhatsAppAppPreference(val labelIt: String) {
  AUTO("Automatico (WhatsApp / Business)"),
  WHATSAPP("WhatsApp"),
  WHATSAPP_BUSINESS("WhatsApp Business"),
}

@Serializable
data class PhoneContact(
  val id: String,
  val fullName: String,
  val firstName: String,
  val phoneNumber: String,
  val normalizedPhone: String,
  val birthdayMonth: Int? = null,
  val birthdayDay: Int? = null,
)

@Serializable
data class GreetingEvent(
  val id: String,
  val category: EventCategory,
  val contactId: String,
  val contactFullName: String,
  val contactFirstName: String,
  val phoneNumber: String,
  val month: Int,
  val day: Int,
  val hour: Int = 9,
  val minute: Int = 0,
  val customMessage: String? = null,
  val notifyEnabled: Boolean = true,
  val notes: String = "",
)

@Serializable
data class HolidayRecipient(
  val contactId: String,
  val contactFullName: String,
  val contactFirstName: String,
  val phoneNumber: String,
  val customMessage: String? = null,
)

@Serializable
data class HolidayCampaign(
  val id: String,
  val title: String,
  val category: EventCategory,
  val month: Int,
  val day: Int,
  val hour: Int = 9,
  val minute: Int = 0,
  val templateText: String,
  val recipients: List<HolidayRecipient> = emptyList(),
  val notifyEnabled: Boolean = true,
)

@Serializable
data class SentHistoryEntry(
  val id: String,
  val year: Int,
  val timestampMillis: Long,
  val category: EventCategory,
  val sourceId: String,
  val contactId: String,
  val contactFullName: String,
  val contactFirstName: String,
  val phoneNumber: String,
  val sentMessage: String,
  val savedForNextYear: Boolean = false,
)

@Serializable
data class AppSettings(
  val defaultCountryCode: String = "39",
  val whatsAppPreference: WhatsAppAppPreference = WhatsAppAppPreference.AUTO,
  val defaultReminderHour: Int = 9,
  val defaultReminderMinute: Int = 0,
  val autoMarkSentOnReturn: Boolean = true,
)

@Serializable
data class AuguriDatabaseState(
  val templates: Map<String, String> = DefaultData.defaultTemplates(),
  val events: List<GreetingEvent> = emptyList(),
  val holidays: List<HolidayCampaign> = DefaultData.defaultHolidays(),
  val history: List<SentHistoryEntry> = emptyList(),
  val settings: AppSettings = AppSettings(),
)

object DefaultData {
  const val HOLIDAY_CHRISTMAS_ID = "holiday_christmas"
  const val HOLIDAY_NEW_YEAR_ID = "holiday_new_year"

  fun defaultTemplates(): Map<String, String> = mapOf(
    EventCategory.CHRISTMAS.name to
      "Ciao {nome}, ti auguro un sereno e felice Natale pieno di gioia insieme ai tuoi cari! 🎄✨",
    EventCategory.NEW_YEAR.name to
      "Ciao {nome}, tantissimi auguri di buon anno! Che il nuovo anno ti porti salute, gioia e soddisfazioni! 🥂🎆",
    EventCategory.BIRTHDAY.name to
      "Ciao {nome}, tantissimi auguri di buon compleanno! Ti auguro una giornata splendida! 🎂🎉",
    EventCategory.NAME_DAY.name to
      "Ciao {nome}, tantissimi auguri di buon onomastico! 🌟🎉",
    EventCategory.CUSTOM.name to
      "Ciao {nome}, tantissimi auguri di cuore! 💌✨",
  )

  fun defaultHolidays(): List<HolidayCampaign> = listOf(
    HolidayCampaign(
      id = HOLIDAY_CHRISTMAS_ID,
      title = "Natale",
      category = EventCategory.CHRISTMAS,
      month = 12,
      day = 25,
      hour = 9,
      minute = 0,
      templateText = defaultTemplates().getValue(EventCategory.CHRISTMAS.name),
      recipients = emptyList(),
      notifyEnabled = true,
    ),
    HolidayCampaign(
      id = HOLIDAY_NEW_YEAR_ID,
      title = "Capodanno / Buon Anno",
      category = EventCategory.NEW_YEAR,
      month = 1,
      day = 1,
      hour = 0,
      minute = 5,
      templateText = defaultTemplates().getValue(EventCategory.NEW_YEAR.name),
      recipients = emptyList(),
      notifyEnabled = true,
    ),
  )
}
