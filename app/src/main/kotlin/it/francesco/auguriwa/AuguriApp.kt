package it.francesco.auguriwa

import android.app.Application
import it.francesco.auguriwa.data.AuguriRepository
import it.francesco.auguriwa.notifications.GreetingNotificationHelper
import it.francesco.auguriwa.notifications.GreetingScheduler

class AuguriApp : Application() {

  lateinit var repository: AuguriRepository
    private set

  override fun onCreate() {
    super.onCreate()
    instance = this
    repository = AuguriRepository(this)
    GreetingNotificationHelper.ensureChannels(this)
    GreetingScheduler.rescheduleAll(this, repository.state.value)
  }

  companion object {
    @Volatile
    lateinit var instance: AuguriApp
      private set
  }
}
