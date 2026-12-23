package it.francesco.auguriwa.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import it.francesco.auguriwa.MainActivity
import it.francesco.auguriwa.R
import it.francesco.auguriwa.data.GreetingEvent
import it.francesco.auguriwa.data.HolidayCampaign
import it.francesco.auguriwa.domain.GreetingLogic

object GreetingNotificationHelper {

  const val CHANNEL_ID = "auguri_events_channel"
  const val EXTRA_OPEN_EVENT_ID = "extra_open_event_id"
  const val EXTRA_OPEN_HOLIDAY_ID = "extra_open_holiday_id"
  const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
  const val EXTRA_QUICK_SEND_EVENT_ID = "extra_quick_send_event_id"

  fun ensureChannels(context: Context) {
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val channel = NotificationChannel(
      CHANNEL_ID,
      "Promemoria Auguri e Compleanni",
      NotificationManager.IMPORTANCE_HIGH,
    ).apply {
      description = "Avvisi per compleanni, onomastici, Natale, Capodanno ed eventi programmati"
      enableVibration(true)
    }
    manager.createNotificationChannel(channel)
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun showPersonalEventNotification(
    context: Context,
    event: GreetingEvent,
    resolvedMessage: String,
  ) {
    if (!hasNotificationPermission(context)) return
    ensureChannels(context)

    val notificationId = (event.id.hashCode() and 0x7FFFFFFF)
    val (title, body) = GreetingLogic.buildEventNotificationCopy(event)

    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(EXTRA_OPEN_EVENT_ID, event.id)
    }
    val openPendingIntent = PendingIntent.getActivity(
      context,
      notificationId,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val quickSendIntent = Intent(context, QuickSendActionReceiver::class.java).apply {
      putExtra(EXTRA_QUICK_SEND_EVENT_ID, event.id)
      putExtra(EXTRA_NOTIFICATION_ID, notificationId)
    }
    val quickSendPendingIntent = PendingIntent.getBroadcast(
      context,
      notificationId + 100_000,
      quickSendIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(
        NotificationCompat.BigTextStyle()
          .bigText("$body\n\nMessaggio pronto: \"$resolvedMessage\"")
      )
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(openPendingIntent)
      .addAction(0, "Invia su WhatsApp", quickSendPendingIntent)
      .addAction(0, "Modifica prima", openPendingIntent)
      .build()

    NotificationManagerCompat.from(context).notify(notificationId, notification)
  }

  fun showHolidayNotification(context: Context, holiday: HolidayCampaign) {
    if (!hasNotificationPermission(context)) return
    ensureChannels(context)

    val notificationId = (holiday.id.hashCode() and 0x7FFFFFFF)
    val title = "${holiday.category.emoji} Auguri di ${holiday.title}"
    val body = if (holiday.recipients.isNotEmpty()) {
      "È il momento degli auguri di ${holiday.title} per ${holiday.recipients.size} contatti. Vuoi iniziare l'invio?"
    } else {
      "Oggi è ${holiday.title}! Apri AuguriWA per selezionare i contatti e inviare gli auguri."
    }

    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(EXTRA_OPEN_HOLIDAY_ID, holiday.id)
    }
    val openPendingIntent = PendingIntent.getActivity(
      context,
      notificationId,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(openPendingIntent)
      .addAction(0, "Apri coda WhatsApp", openPendingIntent)
      .build()

    NotificationManagerCompat.from(context).notify(notificationId, notification)
  }

  fun showTestNotification(context: Context): Boolean {
    if (!hasNotificationPermission(context)) return false
    ensureChannels(context)

    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    val openPendingIntent = PendingIntent.getActivity(
      context,
      999_001,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("🎂 Compleanno di Francesco")
      .setContentText("Oggi è il compleanno di Francesco, vuoi mandargli gli auguri?")
      .setStyle(
        NotificationCompat.BigTextStyle()
          .bigText("Oggi è il compleanno di Francesco, vuoi mandargli gli auguri?\n\nQuesta è una notifica di prova: i tuoi promemoria sono attivi!")
      )
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(openPendingIntent)
      .build()

    NotificationManagerCompat.from(context).notify(999_001, notification)
    return true
  }
}
