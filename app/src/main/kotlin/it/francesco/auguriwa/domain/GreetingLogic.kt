package it.francesco.auguriwa.domain

import it.francesco.auguriwa.data.EventCategory
import it.francesco.auguriwa.data.GreetingEvent
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

object GreetingLogic {

  private val honorificTitles = setOf(
    "dr", "dr.", "dott", "dott.", "dott.ssa", "dottssa", "ing", "ing.",
    "avv", "avv.", "prof", "prof.", "prof.ssa", "arch", "arch.",
    "geom", "geom.", "sig", "sig.", "sig.ra", "sig.na", "mr", "mr.",
    "mrs", "mrs.", "ms", "ms.", "don", "suor", "padre", "rag", "rag."
  )

  private val placeholderRegex = Regex("""\{\{?\s*nome\s*\}?\}|\[\s*nome\s*\]""", RegexOption.IGNORE_CASE)

  /**
   * Estrae SOLO il nome di battesimo senza cognome né titoli onorifici.
   */
  fun extractFirstName(
    givenName: String?,
    familyName: String? = null,
    displayName: String? = null,
  ): String {
    val cleanFamily = familyName?.trim().orEmpty()
    val rawGiven = givenName?.trim().orEmpty()
    val rawDisplay = displayName?.trim().orEmpty()

    val candidate = when {
      rawGiven.isNotBlank() -> {
        if (cleanFamily.isNotBlank()) {
          // If ContactsContract already separated givenName & familyName, keep givenName
          // while ensuring familyName isn't duplicated inside it.
          val stripped = stripTrailingFamily(rawGiven, cleanFamily)
          stripLeadingTitles(stripped)
        } else {
          // No familyName saved separately: take only the first real name token
          firstTokenWithoutTitle(rawGiven)
        }
      }
      rawDisplay.isNotBlank() -> {
        val withoutCommaSurname = if (rawDisplay.contains(',')) {
          // Format "Rossi, Francesco" -> take right side
          rawDisplay.substringAfter(',').trim().ifBlank { rawDisplay.substringBefore(',').trim() }
        } else {
          rawDisplay
        }
        firstTokenWithoutTitle(withoutCommaSurname)
      }
      else -> ""
    }

    val cleaned = candidate
      .trim()
      .trim(',', '.', ';', ':', '-', '_', '(', ')')
      .trim()

    return cleaned.ifBlank { "amico" }
  }

  private fun stripTrailingFamily(given: String, family: String): String {
    if (given.equals(family, ignoreCase = true)) return given
    val suffix = " $family"
    return if (given.endsWith(suffix, ignoreCase = true)) {
      given.dropLast(suffix.length).trim()
    } else {
      given
    }
  }

  private fun stripLeadingTitles(text: String): String {
    val tokens = text.split(Regex("""\s+""")).filter { it.isNotBlank() }
    val remaining = tokens.dropWhile { it.lowercase() in honorificTitles }
    return (if (remaining.isNotEmpty()) remaining else tokens).joinToString(" ")
  }

  private fun firstTokenWithoutTitle(text: String): String {
    val tokens = text.split(Regex("""\s+""")).filter { it.isNotBlank() }
    val remaining = tokens.dropWhile { it.lowercase() in honorificTitles }
    return remaining.firstOrNull() ?: tokens.firstOrNull().orEmpty()
  }

  /**
   * Normalizza un numero di telefono per WhatsApp (solo cifre con prefisso internazionale, es. 393331234567).
   */
  fun normalizePhoneNumber(rawPhone: String, defaultCountryCode: String = "39"): String {
    val trimmed = rawPhone.trim()
    val cleanCode = defaultCountryCode.filter { it.isDigit() }.ifBlank { "39" }
    val hasPlus = trimmed.startsWith("+")
    val digits = trimmed.filter { it.isDigit() }
    if (digits.isEmpty()) return ""

    return when {
      hasPlus -> digits
      digits.startsWith("00") && digits.length > 4 -> digits.drop(2)
      digits.startsWith(cleanCode) && digits.length >= cleanCode.length + 9 -> digits
      else -> cleanCode + digits
    }
  }

  /**
   * Sostituisce il segnaposto {nome} con il solo nome del contatto.
   */
  fun renderMessage(template: String, firstName: String): String {
    val safeName = firstName.trim().ifBlank { "amico" }
    return placeholderRegex.replace(template, safeName).trim()
  }

  /**
   * Risolve il messaggio effettivo: usa il messaggio personalizzato salvato per la persona se presente,
   * altrimenti il template preimpostato.
   */
  fun resolveEffectiveMessage(
    customMessage: String?,
    defaultTemplate: String,
    firstName: String,
  ): String {
    val source = if (!customMessage.isNullOrBlank()) customMessage else defaultTemplate
    return renderMessage(source, firstName)
  }

  /**
   * Converte una data grezza dalla rubrica Android (es. "1984-05-14", "--05-14", "14/05/1984") in Pair(mese, giorno).
   */
  fun parseContactsBirthday(rawDate: String?): Pair<Int, Int>? {
    if (rawDate.isNullOrBlank()) return null
    val trimmed = rawDate.trim()

    // --MM-DD
    val noYearMatch = Regex("""^--(\d{1,2})-(\d{1,2})$""").matchEntire(trimmed)
    if (noYearMatch != null) {
      val month = noYearMatch.groupValues[1].toIntOrNull() ?: return null
      val day = noYearMatch.groupValues[2].toIntOrNull() ?: return null
      return validateMonthDay(month, day)
    }

    // YYYY-MM-DD (or YYYY-MM-DDTHH:mm...)
    val isoMatch = Regex("""^(\d{4})-(\d{1,2})-(\d{1,2}).*$""").matchEntire(trimmed)
    if (isoMatch != null) {
      val month = isoMatch.groupValues[2].toIntOrNull() ?: return null
      val day = isoMatch.groupValues[3].toIntOrNull() ?: return null
      return validateMonthDay(month, day)
    }

    // DD/MM/YYYY or DD/MM
    val slashMatch = Regex("""^(\d{1,2})/(\d{1,2})(?:/\d{2,4})?$""").matchEntire(trimmed)
    if (slashMatch != null) {
      val day = slashMatch.groupValues[1].toIntOrNull() ?: return null
      val month = slashMatch.groupValues[2].toIntOrNull() ?: return null
      return validateMonthDay(month, day)
    }

    return null
  }

  private fun validateMonthDay(month: Int, day: Int): Pair<Int, Int>? {
    if (month !in 1..12) return null
    val maxDay = YearMonth.of(2024, month).lengthOfMonth() // 2024 is leap year to allow Feb 29
    if (day !in 1..maxDay) return null
    return month to day
  }

  fun safeDateForYear(year: Int, month: Int, day: Int): LocalDate {
    val clampedMonth = month.coerceIn(1, 12)
    val maxDay = YearMonth.of(year, clampedMonth).lengthOfMonth()
    return LocalDate.of(year, clampedMonth, day.coerceIn(1, maxDay))
  }

  fun computeNextTriggerMillis(
    month: Int,
    day: Int,
    hour: Int,
    minute: Int,
    now: ZonedDateTime = ZonedDateTime.now(),
  ): Long {
    val safeHour = hour.coerceIn(0, 23)
    val safeMinute = minute.coerceIn(0, 59)
    val thisYearDate = safeDateForYear(now.year, month, day)
    val thisYearTrigger = thisYearDate.atTime(safeHour, safeMinute).atZone(now.zone)
    val nextTrigger = if (thisYearTrigger.isAfter(now)) {
      thisYearTrigger
    } else {
      val nextYearDate = safeDateForYear(now.year + 1, month, day)
      nextYearDate.atTime(safeHour, safeMinute).atZone(now.zone)
    }
    return nextTrigger.toInstant().toEpochMilli()
  }

  fun daysUntilNextOccurrence(
    month: Int,
    day: Int,
    today: LocalDate = LocalDate.now(),
  ): Int {
    val thisYear = safeDateForYear(today.year, month, day)
    val target = if (!thisYear.isBefore(today)) {
      thisYear
    } else {
      safeDateForYear(today.year + 1, month, day)
    }
    return ChronoUnit.DAYS.between(today, target).toInt()
  }

  fun buildEventNotificationCopy(event: GreetingEvent): Pair<String, String> {
    val firstName = event.contactFirstName.ifBlank { "amico" }
    return when (event.category) {
      EventCategory.BIRTHDAY ->
        "🎂 Compleanno di $firstName" to
          "Oggi è il compleanno di $firstName, vuoi mandargli gli auguri?"
      EventCategory.NAME_DAY ->
        "🌟 Onomastico di $firstName" to
          "Oggi è l'onomastico di $firstName, vuoi mandargli gli auguri?"
      else ->
        "💌 Auguri per $firstName" to
          "Oggi hai un promemoria per $firstName, vuoi mandargli gli auguri?"
    }
  }

  fun formatItalianMonth(month: Int): String = when (month) {
    1 -> "Gennaio"
    2 -> "Febbraio"
    3 -> "Marzo"
    4 -> "Aprile"
    5 -> "Maggio"
    6 -> "Giugno"
    7 -> "Luglio"
    8 -> "Agosto"
    9 -> "Settembre"
    10 -> "Ottobre"
    11 -> "Novembre"
    12 -> "Dicembre"
    else -> ""
  }

  fun formatDayMonth(day: Int, month: Int): String = "$day ${formatItalianMonth(month)}"

  fun formatTime(hour: Int, minute: Int): String =
    "%02d:%02d".format(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
}
