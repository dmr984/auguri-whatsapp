package it.francesco.auguriwa

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import it.francesco.auguriwa.notifications.GreetingNotificationHelper
import it.francesco.auguriwa.ui.AuguriRootScreen
import it.francesco.auguriwa.ui.AuguriViewModel
import it.francesco.auguriwa.ui.theme.AuguriWATheme

class MainActivity : ComponentActivity() {

  private val viewModel: AuguriViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    handleIntentExtras(intent)

    enableEdgeToEdge()
    setContent {
      AuguriWATheme {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background,
        ) {
          AuguriRootScreen(viewModel = viewModel)
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleIntentExtras(intent)
  }

  override fun onResume() {
    super.onResume()
    viewModel.onAppResumed()
    viewModel.refreshContactsIfPermitted(this)
  }

  private fun handleIntentExtras(intent: Intent?) {
    if (intent == null) return
    val eventId = intent.getStringExtra(GreetingNotificationHelper.EXTRA_OPEN_EVENT_ID)
    val holidayId = intent.getStringExtra(GreetingNotificationHelper.EXTRA_OPEN_HOLIDAY_ID)
    if (!eventId.isNullOrBlank() || !holidayId.isNullOrBlank()) {
      viewModel.handleNotificationDeepLink(eventId, holidayId)
      intent.removeExtra(GreetingNotificationHelper.EXTRA_OPEN_EVENT_ID)
      intent.removeExtra(GreetingNotificationHelper.EXTRA_OPEN_HOLIDAY_ID)
    }
  }
}
