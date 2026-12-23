package it.francesco.auguriwa

import it.francesco.auguriwa.data.EventCategory
import it.francesco.auguriwa.data.GreetingEvent
import it.francesco.auguriwa.domain.GreetingLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class GreetingLogicTest {

  @Test
  fun extractFirstName_removesSurnameAndTitles() {
    assertEquals(
      "Francesco",
      GreetingLogic.extractFirstName(givenName = "Francesco", familyName = "Marino", displayName = "Francesco Marino"),
    )
    assertEquals(
      "Francesco",
      GreetingLogic.extractFirstName(givenName = null, familyName = null, displayName = "Francesco Marino"),
    )
    assertEquals(
      "Francesco",
      GreetingLogic.extractFirstName(givenName = null, familyName = null, displayName = "Dott. Francesco Marino"),
    )
    assertEquals(
      "Francesco",
      GreetingLogic.extractFirstName(givenName = null, familyName = null, displayName = "Marino, Francesco"),
    )
    assertEquals(
      "Maria Pia",
      GreetingLogic.extractFirstName(givenName = "Maria Pia", familyName = "Rossi", displayName = "Maria Pia Rossi"),
    )
    assertEquals(
      "Mario",
      GreetingLogic.extractFirstName(givenName = "Ing. Mario Rossi", familyName = "Rossi", displayName = "Ing. Mario Rossi"),
    )
    assertEquals(
      "amico",
      GreetingLogic.extractFirstName(givenName = "  ", familyName = null, displayName = ""),
    )
  }

  @Test
  fun normalizePhoneNumber_handlesItalianAndInternationalFormats() {
    assertEquals("393331234567", GreetingLogic.normalizePhoneNumber("333 123 4567", "39"))
    assertEquals("393331234567", GreetingLogic.normalizePhoneNumber("+39 333-123-4567", "39"))
    assertEquals("393331234567", GreetingLogic.normalizePhoneNumber("0039 333 1234567", "39"))
    assertEquals("393331234567", GreetingLogic.normalizePhoneNumber("393331234567", "39"))
    assertEquals("447911123456", GreetingLogic.normalizePhoneNumber("+44 7911 123456", "39"))
  }

  @Test
  fun renderAndResolveMessage_usesFirstNameAndCustomOverride() {
    val rendered = GreetingLogic.renderMessage("Ciao {nome}, buon Natale!", "Francesco")
    assertEquals("Ciao Francesco, buon Natale!", rendered)

    val customResolved = GreetingLogic.resolveEffectiveMessage(
      customMessage = "Auguri speciali caro {NOME}!",
      defaultTemplate = "Ciao {nome}, buon compleanno!",
      firstName = "Francesco",
    )
    assertEquals("Auguri speciali caro Francesco!", customResolved)

    val fallbackResolved = GreetingLogic.resolveEffectiveMessage(
      customMessage = "   ",
      defaultTemplate = "Ciao {{nome}}, buon onomastico!",
      firstName = "Marco",
    )
    assertEquals("Ciao Marco, buon onomastico!", fallbackResolved)
  }

  @Test
  fun parseContactsBirthday_parsesStandardAndroidFormats() {
    assertEquals(5 to 14, GreetingLogic.parseContactsBirthday("1984-05-14"))
    assertEquals(12 to 25, GreetingLogic.parseContactsBirthday("--12-25"))
    assertEquals(1 to 7, GreetingLogic.parseContactsBirthday("07/01/1990"))
    assertEquals(2 to 29, GreetingLogic.parseContactsBirthday("--02-29"))
    assertNull(GreetingLogic.parseContactsBirthday("invalid"))
    assertNull(GreetingLogic.parseContactsBirthday("1990-13-40"))
  }

  @Test
  fun buildEventNotificationCopy_matchesRequestedItalianWording() {
    val bday = GreetingEvent(
      id = "1",
      category = EventCategory.BIRTHDAY,
      contactId = "c1",
      contactFullName = "Francesco Marino",
      contactFirstName = "Francesco",
      phoneNumber = "3331234567",
      month = 5,
      day = 14,
    )
    val (bTitle, bBody) = GreetingLogic.buildEventNotificationCopy(bday)
    assertTrue(bTitle.contains("Francesco"))
    assertEquals("Oggi è il compleanno di Francesco, vuoi mandargli gli auguri?", bBody)

    val nameDay = bday.copy(category = EventCategory.NAME_DAY)
    val (_, nBody) = GreetingLogic.buildEventNotificationCopy(nameDay)
    assertEquals("Oggi è l'onomastico di Francesco, vuoi mandargli gli auguri?", nBody)
  }

  @Test
  fun computeNextTriggerMillis_handlesSameYearNextYearAndLeapYear() {
    val zone = ZoneId.of("Europe/Rome")
    val now = ZonedDateTime.of(2026, 12, 23, 17, 0, 0, 0, zone)

    // Christmas 2026 is still in the future
    val xmasMillis = GreetingLogic.computeNextTriggerMillis(12, 25, 9, 0, now)
    val xmasZdt = Instant.ofEpochMilli(xmasMillis).atZone(zone)
    assertEquals(2026, xmasZdt.year)
    assertEquals(12, xmasZdt.monthValue)
    assertEquals(25, xmasZdt.dayOfMonth)
    assertEquals(9, xmasZdt.hour)

    // Past date rolls over to 2027
    val pastMillis = GreetingLogic.computeNextTriggerMillis(12, 20, 9, 0, now)
    val pastZdt = Instant.ofEpochMilli(pastMillis).atZone(zone)
    assertEquals(2027, pastZdt.year)

    // Feb 29 in non-leap year 2027 clamps cleanly to Feb 28
    val leapMillis = GreetingLogic.computeNextTriggerMillis(2, 29, 9, 0, now)
    val leapZdt = Instant.ofEpochMilli(leapMillis).atZone(zone)
    assertEquals(2027, leapZdt.year)
    assertEquals(2, leapZdt.monthValue)
    assertEquals(28, leapZdt.dayOfMonth)

    // Days until New Year from Dec 23
    assertEquals(9, GreetingLogic.daysUntilNextOccurrence(1, 1, LocalDate.of(2026, 12, 23)))
    assertEquals(2, GreetingLogic.daysUntilNextOccurrence(12, 25, LocalDate.of(2026, 12, 23)))
    assertEquals(0, GreetingLogic.daysUntilNextOccurrence(12, 23, LocalDate.of(2026, 12, 23)))
  }
}
