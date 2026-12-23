package it.francesco.auguriwa.data

import android.content.Context
import android.provider.ContactsContract
import it.francesco.auguriwa.domain.GreetingLogic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ContactsReader {

  private data class NameParts(val givenName: String?, val familyName: String?)

  suspend fun loadPhoneContacts(
    context: Context,
    defaultCountryCode: String = "39",
  ): List<PhoneContact> = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver

    // 1. Read structured names (GIVEN_NAME + FAMILY_NAME) keyed by CONTACT_ID
    val structuredNames = mutableMapOf<String, NameParts>()
    resolver.query(
      ContactsContract.Data.CONTENT_URI,
      arrayOf(
        ContactsContract.Data.CONTACT_ID,
        ContactsContract.CommonDataKinds.StructuredName.GIVEN_NAME,
        ContactsContract.CommonDataKinds.StructuredName.FAMILY_NAME,
      ),
      "${ContactsContract.Data.MIMETYPE} = ?",
      arrayOf(ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE),
      null,
    )?.use { cursor ->
      val idIdx = cursor.getColumnIndex(ContactsContract.Data.CONTACT_ID)
      val givenIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.StructuredName.GIVEN_NAME)
      val familyIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.StructuredName.FAMILY_NAME)
      while (cursor.moveToNext()) {
        val contactId = cursor.getString(idIdx) ?: continue
        val given = if (givenIdx >= 0) cursor.getString(givenIdx) else null
        val family = if (familyIdx >= 0) cursor.getString(familyIdx) else null
        if (!given.isNullOrBlank() || !family.isNullOrBlank()) {
          structuredNames.putIfAbsent(contactId, NameParts(given, family))
        }
      }
    }

    // 2. Read birthdays already stored in the phone's Contacts app
    val birthdays = mutableMapOf<String, Pair<Int, Int>>()
    resolver.query(
      ContactsContract.Data.CONTENT_URI,
      arrayOf(
        ContactsContract.Data.CONTACT_ID,
        ContactsContract.CommonDataKinds.Event.START_DATE,
      ),
      "${ContactsContract.Data.MIMETYPE} = ? AND ${ContactsContract.CommonDataKinds.Event.TYPE} = ?",
      arrayOf(
        ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.Event.TYPE_BIRTHDAY.toString(),
      ),
      null,
    )?.use { cursor ->
      val idIdx = cursor.getColumnIndex(ContactsContract.Data.CONTACT_ID)
      val dateIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Event.START_DATE)
      while (cursor.moveToNext()) {
        val contactId = cursor.getString(idIdx) ?: continue
        val rawDate = if (dateIdx >= 0) cursor.getString(dateIdx) else null
        val parsed = GreetingLogic.parseContactsBirthday(rawDate)
        if (parsed != null) {
          birthdays.putIfAbsent(contactId, parsed)
        }
      }
    }

    // 3. Read phone numbers and assemble clean deduplicated contacts
    val results = mutableListOf<PhoneContact>()
    val seenNormalizedPhones = mutableSetOf<String>()

    resolver.query(
      ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
      arrayOf(
        ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
        ContactsContract.CommonDataKinds.Phone.NUMBER,
      ),
      null,
      null,
      "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} ASC",
    )?.use { cursor ->
      val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
      val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
      val phoneIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
      while (cursor.moveToNext()) {
        val contactId = cursor.getString(idIdx) ?: continue
        val displayName = cursor.getString(nameIdx)?.trim().orEmpty()
        val rawPhone = cursor.getString(phoneIdx)?.trim().orEmpty()
        if (rawPhone.isBlank()) continue

        val normalized = GreetingLogic.normalizePhoneNumber(rawPhone, defaultCountryCode)
        if (normalized.length < 7) continue
        if (!seenNormalizedPhones.add("$contactId::$normalized")) continue

        val parts = structuredNames[contactId]
        val firstName = GreetingLogic.extractFirstName(
          givenName = parts?.givenName,
          familyName = parts?.familyName,
          displayName = displayName,
        )
        val bday = birthdays[contactId]

        results.add(
          PhoneContact(
            id = "${contactId}_$normalized",
            fullName = displayName.ifBlank { firstName },
            firstName = firstName,
            phoneNumber = rawPhone,
            normalizedPhone = normalized,
            birthdayMonth = bday?.first,
            birthdayDay = bday?.second,
          )
        )
      }
    }

    results.sortedBy { it.fullName.lowercase() }
  }
}
