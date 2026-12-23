package it.francesco.auguriwa.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import it.francesco.auguriwa.AuguriApp
import it.francesco.auguriwa.data.AuguriRepository
import it.francesco.auguriwa.domain.GreetingLogic
import it.francesco.auguriwa.whatsapp.WhatsAppLauncher

class GreetingAlarmReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val type = intent.getStringExtra(GreetingScheduler.EXTRA_TARGET_TYPE) ?: return
    val id = intent.getStringExtra(GreetingScheduler.EXTRA_TARGET_ID) ?: return
    val repo = runCatching { AuguriApp.instance.repository }.getOrElse { AuguriRepository(context) }

    when (type) {
      GreetingScheduler.TYPE_EVENT -> {
        val event = repo.findEvent(id) ?: return
        val template = repo.getTemplate(event.category)
        val message = GreetingLogic.resolveEffectiveMessage(
          customMessage = event.customMessage,
          defaultTemplate = template,
          firstName = event.contactFirstName,
        )
        GreetingNotificationHelper.showPersonalEventNotification(context, event, message)
        GreetingScheduler.scheduleEvent(context, event)
      }
      GreetingScheduler.TYPE_HOLIDAY -> {
        val holiday = repo.findHoliday(id) ?: return
        GreetingNotificationHelper.showHolidayNotification(context, holiday)
        GreetingScheduler.scheduleHoliday(context, holiday)
      }
    }
  }
}

class QuickSendActionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val eventId = intent.getStringExtra(GreetingNotificationHelper.EXTRA_QUICK_SEND_EVENT_ID) ?: return
    val notifId = intent.getIntExtra(GreetingNotificationHelper.EXTRA_NOTIFICATION_ID, -1)
    if (notifId >= 0) {
      NotificationManagerCompat.from(context).cancel(notifId)
    }

    val repo = runCatching { AuguriApp.instance.repository }.getOrElse { AuguriRepository(context) }
    val event = repo.findEvent(eventId) ?: return
    val template = repo.getTemplate(event.category)
    val message = GreetingLogic.resolveEffectiveMessage(
      customMessage = event.customMessage,
      defaultTemplate = template,
      firstName = event.contactFirstName,
    )
    val settings = repo.state.value.settings
    val opened = WhatsAppLauncher.openChat(
      context = context,
      rawPhone = event.phoneNumber,
      message = message,
      defaultCountryCode = settings.defaultCountryCode,
      preference = settings.whatsAppPreference,
    )
    if (opened) {
      repo.recordSentGreeting(
        category = event.category,
        sourceId = event.id,
        contactId = event.contactId,
        contactFullName = event.contactFullName,
        contactFirstName = event.contactFirstName,
        phoneNumber = event.phoneNumber,
        sentMessage = message,
        saveForNextYear = false,
      )
    }
  }
}

class BootRescheduleReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val repo = runCatching { AuguriApp.instance.repository }.getOrElse { AuguriRepository(context) }
    GreetingScheduler.rescheduleAll(context, repo.state.value)
  }
}
