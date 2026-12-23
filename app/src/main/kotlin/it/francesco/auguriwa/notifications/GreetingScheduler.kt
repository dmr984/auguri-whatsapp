package it.francesco.auguriwa.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import it.francesco.auguriwa.data.AuguriDatabaseState
import it.francesco.auguriwa.data.GreetingEvent
import it.francesco.auguriwa.data.HolidayCampaign
import it.francesco.auguriwa.domain.GreetingLogic

object GreetingScheduler {

  const val EXTRA_TARGET_TYPE = "extra_target_type"
  const val EXTRA_TARGET_ID = "extra_target_id"
  const val TYPE_EVENT = "EVENT"
  const val TYPE_HOLIDAY = "HOLIDAY"

  fun canScheduleExactAlarms(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
      alarmManager.canScheduleExactAlarms()
    } else {
      true
    }
  }

  fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
        data = Uri.parse("package:${context.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      try {
        context.startActivity(intent)
      } catch (_: Exception) {
        val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
          data = Uri.parse("package:${context.packageName}")
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(fallback)
      }
    }
  }

  fun rescheduleAll(context: Context, state: AuguriDatabaseState) {
    state.events.forEach { event ->
      if (event.notifyEnabled) {
        scheduleEvent(context, event)
      } else {
        cancel(context, TYPE_EVENT, event.id)
      }
    }
    state.holidays.forEach { holiday ->
      if (holiday.notifyEnabled) {
        scheduleHoliday(context, holiday)
      } else {
        cancel(context, TYPE_HOLIDAY, holiday.id)
      }
    }
  }

  fun scheduleEvent(context: Context, event: GreetingEvent) {
    if (!event.notifyEnabled) {
      cancel(context, TYPE_EVENT, event.id)
      return
    }
    val triggerAt = GreetingLogic.computeNextTriggerMillis(
      month = event.month,
      day = event.day,
      hour = event.hour,
      minute = event.minute,
    )
    scheduleAlarm(context, TYPE_EVENT, event.id, triggerAt)
  }

  fun scheduleHoliday(context: Context, holiday: HolidayCampaign) {
    if (!holiday.notifyEnabled) {
      cancel(context, TYPE_HOLIDAY, holiday.id)
      return
    }
    val triggerAt = GreetingLogic.computeNextTriggerMillis(
      month = holiday.month,
      day = holiday.day,
      hour = holiday.hour,
      minute = holiday.minute,
    )
    scheduleAlarm(context, TYPE_HOLIDAY, holiday.id, triggerAt)
  }

  fun cancel(context: Context, type: String, targetId: String) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val pendingIntent = buildPendingIntent(context, type, targetId)
    alarmManager.cancel(pendingIntent)
  }

  private fun scheduleAlarm(context: Context, type: String, targetId: String, triggerAtMillis: Long) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val pendingIntent = buildPendingIntent(context, type, targetId)
    try {
      if (canScheduleExactAlarms(context)) {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
      } else {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
      }
    } catch (_: SecurityException) {
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
    }
  }

  private fun buildPendingIntent(context: Context, type: String, targetId: String): PendingIntent {
    val intent = Intent(context, GreetingAlarmReceiver::class.java).apply {
      putExtra(EXTRA_TARGET_TYPE, type)
      putExtra(EXTRA_TARGET_ID, targetId)
    }
    val requestCode = ("$type::$targetId").hashCode() and 0x7FFFFFFF
    return PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }
}
