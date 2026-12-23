package it.francesco.auguriwa.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import it.francesco.auguriwa.data.GreetingEvent
import it.francesco.auguriwa.data.SentHistoryEntry
import it.francesco.auguriwa.domain.GreetingLogic
import it.francesco.auguriwa.ui.theme.WhatsAppGreenDark

@Composable
fun AuguriRootScreen(viewModel: AuguriViewModel) {
  val context = LocalContext.current
  val dbState by viewModel.dbState.collectAsState()
  val contacts by viewModel.contacts.collectAsState()
  val isLoadingContacts by viewModel.isLoadingContacts.collectAsState()
  val hasContactsPermission by viewModel.hasContactsPermission.collectAsState()
  val queueState by viewModel.queueState.collectAsState()
  val showQueueScreen by viewModel.showQueueScreen.collectAsState()
  val snackbarMessage by viewModel.snackbarMessage.collectAsState()
  val pendingOpenEventId by viewModel.pendingOpenEventId.collectAsState()
  val pendingOpenHolidayId by viewModel.pendingOpenHolidayId.collectAsState()

  var selectedTab by remember { mutableIntStateOf(0) }
  var confirmingEvent by remember { mutableStateOf<GreetingEvent?>(null) }
  val snackbarHostState = remember { SnackbarHostState() }

  val permissionsToRequest = remember {
    buildList {
      add(Manifest.permission.READ_CONTACTS)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        add(Manifest.permission.POST_NOTIFICATIONS)
      }
    }.toTypedArray()
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions(),
  ) {
    viewModel.refreshContactsIfPermitted(context)
  }

  LaunchedEffect(Unit) {
    viewModel.refreshContactsIfPermitted(context)
    permissionLauncher.launch(permissionsToRequest)
  }

  LaunchedEffect(snackbarMessage) {
    snackbarMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      viewModel.clearSnackbar()
    }
  }

  LaunchedEffect(pendingOpenEventId, dbState.events) {
    val eventId = pendingOpenEventId ?: return@LaunchedEffect
    val found = dbState.events.firstOrNull { it.id == eventId }
    if (found != null) {
      selectedTab = 0
      confirmingEvent = found
    }
    viewModel.clearPendingEventDeepLink()
  }

  LaunchedEffect(pendingOpenHolidayId, dbState.holidays) {
    val holidayId = pendingOpenHolidayId ?: return@LaunchedEffect
    val found = dbState.holidays.firstOrNull { it.id == holidayId }
    selectedTab = 1
    if (found != null && found.recipients.isNotEmpty()) {
      viewModel.startHolidayQueue(found)
    }
    viewModel.clearPendingHolidayDeepLink()
  }

  if (showQueueScreen && queueState.isActive) {
    SendQueueScreen(
      queueState = queueState,
      onLaunchCurrent = { viewModel.launchCurrentQueueItem(context) },
      onLaunchAt = { idx -> viewModel.launchQueueItemAt(idx, context) },
      onMarkSentAndNext = { viewModel.markCurrentSentAndNext(context, autoLaunchNext = false) },
      onSkipCurrent = { viewModel.skipCurrentQueueItem() },
      onEditItem = { cid, msg, saveNext -> viewModel.updateQueueItemMessage(cid, msg, saveNext) },
      onResetItem = { cid -> viewModel.resetQueueItem(cid) },
      onClose = { viewModel.closeQueueScreen() },
      onFinishAndClear = { viewModel.closeAndClearQueue() },
    )
    return
  }

  Scaffold(
    snackbarHost = { SnackbarHost(snackbarHostState) },
    bottomBar = {
      NavigationBar {
        NavigationBarItem(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          icon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) },
          label = { Text("Calendario") },
        )
        NavigationBarItem(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          icon = { Icon(Icons.Rounded.Celebration, contentDescription = null) },
          label = { Text("Feste") },
        )
        NavigationBarItem(
          selected = selectedTab == 2,
          onClick = { selectedTab = 2 },
          icon = { Icon(Icons.Rounded.Forum, contentDescription = null) },
          label = { Text("Messaggi") },
        )
        NavigationBarItem(
          selected = selectedTab == 3,
          onClick = { selectedTab = 3 },
          icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
          label = { Text("Impostazioni") },
        )
      }
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      if (queueState.isActive && !queueState.isFinished) {
        Surface(
          color = WhatsAppGreenDark,
          contentColor = Color.White,
          modifier = Modifier
            .fillMaxWidth()
            .clickable { viewModel.openQueueScreen() },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
            Spacer(Modifier.width(10.dp))
            Text(
              "Coda ${queueState.campaignTitle} in corso (${queueState.sentCount}/${queueState.items.size}) — Tocca per continuare",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }

      Box(modifier = Modifier.weight(1f)) {
        when (selectedTab) {
          0 -> CalendarTab(
            dbState = dbState,
            contacts = contacts,
            hasContactsPermission = hasContactsPermission,
            isLoadingContacts = isLoadingContacts,
            onRequestContactsPermission = { permissionLauncher.launch(permissionsToRequest) },
            onImportBirthdays = { viewModel.importBirthdaysFromContacts(context) },
            onSaveEvent = { evt -> viewModel.saveEvent(context, evt) },
            onDeleteEvent = { id -> viewModel.deleteEvent(context, id) },
            onOpenSendDialog = { evt -> confirmingEvent = evt },
            onStartHolidayQueue = { hol -> viewModel.startHolidayQueue(hol) },
          )
          1 -> HolidaysTab(
            holidays = dbState.holidays,
            contacts = contacts,
            hasContactsPermission = hasContactsPermission,
            isLoadingContacts = isLoadingContacts,
            onRequestContactsPermission = { permissionLauncher.launch(permissionsToRequest) },
            onSaveHoliday = { hol -> viewModel.saveHoliday(context, hol) },
            onDeleteHoliday = { id -> viewModel.deleteHoliday(context, id) },
            onUpdateRecipients = { hid, recs -> viewModel.updateHolidayRecipients(context, hid, recs) },
            onStartQueue = { hol -> viewModel.startHolidayQueue(hol) },
          )
          2 -> TemplatesAndHistoryTab(
            dbState = dbState,
            onSaveTemplate = { cat, txt -> viewModel.updateTemplate(cat, txt) },
            onClearEventCustomMessage = { evtId -> viewModel.updateEventCustomMessage(evtId, null) },
            onClearHolidayRecipientMessage = { hid, cid ->
              viewModel.updateHolidayRecipientCustomMessage(hid, cid, null)
            },
            onReuseHistoryForNextYear = { entry -> viewModel.applyHistoryAsDefaultForNextYear(entry) },
            onDeleteHistoryEntry = { id -> viewModel.deleteHistoryEntry(id) },
          )
          3 -> SettingsTab(
            settings = dbState.settings,
            hasContactsPermission = hasContactsPermission,
            onRequestPermissions = { permissionLauncher.launch(permissionsToRequest) },
            onUpdateSettings = { transform -> viewModel.updateSettings(context, transform) },
            onTestNotification = { viewModel.triggerTestNotification(context) },
          )
        }
      }
    }
  }

  confirmingEvent?.let { evt ->
    val initialText = remember(evt.id, evt.customMessage, dbState.templates) {
      viewModel.resolveEventMessage(evt)
    }
    val previousEntry = remember(evt.id, dbState.history) {
      viewModel.latestHistoryFor(evt.id, evt.contactId)
    }
    SendConfirmationDialog(
      event = evt,
      initialMessage = initialText,
      previousHistory = previousEntry,
      onConfirmSend = { message, saveForNextYear ->
        viewModel.sendSingleGreeting(context, evt, message, saveForNextYear)
        confirmingEvent = null
      },
      onDismiss = { confirmingEvent = null },
    )
  }
}

@Composable
private fun SendConfirmationDialog(
  event: GreetingEvent,
  initialMessage: String,
  previousHistory: SentHistoryEntry?,
  onConfirmSend: (message: String, saveForNextYear: Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  var messageText by remember(event.id, initialMessage) { mutableStateOf(initialMessage) }
  var saveForNextYear by remember(event.id) {
    mutableStateOf(!event.customMessage.isNullOrBlank())
  }
  val (title, question) = remember(event) { GreetingLogic.buildEventNotificationCopy(event) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(question, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        Text(
          "Destinatario: ${event.contactFullName} (${event.phoneNumber})",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (previousHistory != null) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.History, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(
                  "Ultimo invio (${previousHistory.year}):",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
              Spacer(Modifier.height(2.dp))
              Text(previousHistory.sentMessage, style = MaterialTheme.typography.bodySmall)
              if (previousHistory.sentMessage != messageText) {
                TextButton(onClick = { messageText = previousHistory.sentMessage }) {
                  Text("Usa questo testo")
                }
              }
            }
          }
        }

        OutlinedTextField(
          value = messageText,
          onValueChange = { messageText = it },
          label = { Text("Messaggio personalizzato") },
          minLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .clickable { saveForNextYear = !saveForNextYear },
        ) {
          Checkbox(
            checked = saveForNextYear,
            onCheckedChange = { saveForNextYear = it },
          )
          Spacer(Modifier.width(4.dp))
          Text(
            "Salva questo testo per ${event.contactFirstName} così comparirà identico anche l'anno prossimo",
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirmSend(messageText.trim(), saveForNextYear) },
        enabled = messageText.isNotBlank(),
        colors = ButtonDefaults.buttonColors(
          containerColor = WhatsAppGreenDark,
          contentColor = Color.White,
        ),
      ) {
        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
        Spacer(Modifier.width(6.dp))
        Text("Invia su WhatsApp")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Non ora") }
    },
  )
}
