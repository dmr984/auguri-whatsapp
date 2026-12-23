package it.francesco.auguriwa.whatsapp

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import it.francesco.auguriwa.data.WhatsAppAppPreference
import it.francesco.auguriwa.domain.GreetingLogic

object WhatsAppLauncher {

  const val PKG_WHATSAPP = "com.whatsapp"
  const val PKG_WHATSAPP_BUSINESS = "com.whatsapp.w4b"

  fun isPackageInstalled(context: Context, packageName: String): Boolean {
    return try {
      context.packageManager.getPackageInfo(packageName, 0)
      true
    } catch (_: PackageManager.NameNotFoundException) {
      false
    }
  }

  fun openChat(
    context: Context,
    rawPhone: String,
    message: String,
    defaultCountryCode: String = "39",
    preference: WhatsAppAppPreference = WhatsAppAppPreference.AUTO,
  ): Boolean {
    val normalized = GreetingLogic.normalizePhoneNumber(rawPhone, defaultCountryCode)
    if (normalized.isBlank()) return false

    val uri = Uri.parse("https://api.whatsapp.com/send")
      .buildUpon()
      .appendQueryParameter("phone", normalized)
      .appendQueryParameter("text", message)
      .build()

    val preferredPackages = when (preference) {
      WhatsAppAppPreference.WHATSAPP -> listOf(PKG_WHATSAPP, PKG_WHATSAPP_BUSINESS)
      WhatsAppAppPreference.WHATSAPP_BUSINESS -> listOf(PKG_WHATSAPP_BUSINESS, PKG_WHATSAPP)
      WhatsAppAppPreference.AUTO -> listOf(PKG_WHATSAPP, PKG_WHATSAPP_BUSINESS)
    }

    val chosenPackage = preferredPackages.firstOrNull { isPackageInstalled(context, it) }

    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      if (chosenPackage != null) {
        setPackage(chosenPackage)
      }
    }

    return try {
      context.startActivity(intent)
      true
    } catch (_: Exception) {
      // Fallback without explicit package
      try {
        val fallback = Intent(Intent.ACTION_VIEW, uri).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(fallback)
        true
      } catch (_: Exception) {
        false
      }
    }
  }

  fun isAccessibilityServiceEnabled(context: Context): Boolean {
    val expected = ComponentName(context, WhatsAppQueueAccessibilityService::class.java)
    val enabledServices = Settings.Secure.getString(
      context.contentResolver,
      Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
    ) ?: return false

    return enabledServices
      .split(':')
      .mapNotNull { ComponentName.unflattenFromString(it) }
      .any { it == expected }
  }

  fun openAccessibilitySettings(context: Context) {
    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
  }
}
