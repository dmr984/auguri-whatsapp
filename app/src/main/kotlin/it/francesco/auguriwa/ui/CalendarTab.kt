package it.francesco.auguriwa.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import it.francesco.auguriwa.data.AuguriDatabaseState
import it.francesco.auguriwa.data.EventCategory
import it.francesco.auguriwa.data.GreetingEvent
import it.francesco.auguriwa.data.HolidayCampaign
import it.francesco.auguriwa.data.PhoneContact
import it.francesco.auguriwa.domain.GreetingLogic
import it.francesco.auguriwa.ui.theme.WhatsAppGreenDark
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarTab(
  dbState: AuguriDatabaseState,
  contacts: List<PhoneContact>,
  hasContactsPermission: Boolean,
  isLoadingContacts: Boolean,
  onRequestContactsPermission: () -> Unit,
  onImportBirthdays: () -> Unit,
  onSaveEvent: (GreetingEvent) -> Unit,
  onDeleteEvent: (String) -> Unit,
  onOpenSendDialog: (GreetingEvent) -> Unit,
  onStartHolidayQueue: (HolidayCampaign) -> Unit,
) {
  val today = remember { LocalDate.now() }
  var displayedMonth by remember { mutableStateOf(YearMonth.from(today)) }
  var selectedDate by remember { mutableStateOf(today) }
  var editingEvent by remember { mutableStateOf<GreetingEvent?>(null) }
  var showCreateDialog by remember { mutableStateOf(false) }

  val importableBirthdaysCount = remember(contacts, dbState.events) {
    val existingKeys = dbState.events
      .filter { it.category == EventCategory.BIRTHDAY }
      .map { "${it.contactId}::${it.month}-${it.day}" }
      .toSet()
    contacts.count { c ->
      c.birthdayMonth != null && c.birthdayDay != null &&
        "${c.id}::${c.birthdayMonth}-${c.birthdayDay}" !in existingKeys
    }
  }

  val selectedDayEvents = remember(dbState.events, selectedDate) {
    dbState.events.filter { it.month == selectedDate.monthValue && it.day == selectedDate.dayOfMonth }
  }
  val selectedDayHolidays = remember(dbState.holidays, selectedDate) {
    dbState.holidays.filter { it.month == selectedDate.monthValue && it.day == selectedDate.dayOfMonth }
  }

  val upcomingEvents = remember(dbState.events, today) {
    dbState.events
      .map { evt -> evt to GreetingLogic.daysUntilNextOccurrence(evt.month, evt.day, today) }
      .sortedBy { it.second }
      .take(15)
  }

  Scaffold(
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showCreateDialog = true },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
      ) {
        Icon(Icons.Rounded.Add, contentDescription = "Nuovo compleanno o onomastico")
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Spacer(Modifier.height(4.dp))
        Text(
          "Calendario Auguri",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          "Compleanni, onomastici, Natale e Capodanno con notifica",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (importableBirthdaysCount > 0) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                Icons.Rounded.Cake,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  "Trovati $importableBirthdaysCount compleanni in rubrica!",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  "Aggiungili al calendario in un solo tocco.",
                  style = MaterialTheme.typography.bodySmall,
                )
              }
              Button(onClick = onImportBirthdays) {
                Text("Importa")
              }
            }
          }
        }
      }

      // Monthly calendar card
      item {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              IconButton(onClick = { displayedMonth = displayedMonth.minusMonths(1) }) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Mese precedente")
              }
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  "${GreetingLogic.formatItalianMonth(displayedMonth.monthValue)} ${displayedMonth.year}",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                if (displayedMonth != YearMonth.from(today)) {
                  TextButton(
                    onClick = {
                      displayedMonth = YearMonth.from(today)
                      selectedDate = today
                    },
                  ) {
                    Text("Torna a oggi", style = MaterialTheme.typography.labelSmall)
                  }
                }
              }
              IconButton(onClick = { displayedMonth = displayedMonth.plusMonths(1) }) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Mese successivo")
              }
            }

            // Weekday headers
            val weekDays = listOf("Lun", "Mar", "Mer", "Gio", "Ven", "Sab", "Dom")
            Row(modifier = Modifier.fillMaxWidth()) {
              weekDays.forEach { dayName ->
                Text(
                  dayName,
                  modifier = Modifier.weight(1f),
                  textAlign = TextAlign.Center,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
            Spacer(Modifier.height(6.dp))

            // Days grid
            val firstDayOfMonth = displayedMonth.atDay(1)
            val leadingEmpty = firstDayOfMonth.dayOfWeek.value - 1 // Monday = 1 -> 0
            val daysInMonth = displayedMonth.lengthOfMonth()
            val totalCells = ((leadingEmpty + daysInMonth + 6) / 7) * 7

            for (weekStart in 0 until totalCells step 7) {
              Row(modifier = Modifier.fillMaxWidth()) {
                for (offset in 0 until 7) {
                  val cellIndex = weekStart + offset
                  val dayNumber = cellIndex - leadingEmpty + 1
                  if (dayNumber !in 1..daysInMonth) {
                    Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                  } else {
                    val cellDate = displayedMonth.atDay(dayNumber)
                    val isSelected = cellDate == selectedDate
                    val isToday = cellDate == today
                    val dotColors = buildList {
                      dbState.events
                        .filter { it.month == displayedMonth.monthValue && it.day == dayNumber }
                        .map { Color(it.category.colorHex) }
                        .distinct()
                        .forEach { add(it) }
                      dbState.holidays
                        .filter { it.month == displayedMonth.monthValue && it.day == dayNumber }
                        .map { Color(it.category.colorHex) }
                        .distinct()
                        .forEach { add(it) }
                    }.take(3)

                    Box(
                      modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .padding(2.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                          when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            isToday -> MaterialTheme.colorScheme.primaryContainer
                            else -> Color.Transparent
                          },
                        )
                        .clickable { selectedDate = cellDate },
                      contentAlignment = Alignment.Center,
                    ) {
                      Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                          "$dayNumber",
                          style = MaterialTheme.typography.bodyMedium,
                          fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                          color = when {
                            isSelected -> MaterialTheme.colorScheme.onPrimary
                            isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSurface
                          },
                        )
                        if (dotColors.isNotEmpty()) {
                          Spacer(Modifier.height(2.dp))
                          Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            dotColors.forEach { dotColor ->
                              Box(
                                modifier = Modifier
                                  .size(5.dp)
                                  .clip(CircleShape)
                                  .background(if (isSelected) Color.White else dotColor),
                              )
                            }
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Selected day section
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            "Giorno ${GreetingLogic.formatDayMonth(selectedDate.dayOfMonth, selectedDate.monthValue)}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          TextButton(onClick = { showCreateDialog = true }) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Aggiungi qui")
          }
        }
      }

      if (selectedDayEvents.isEmpty() && selectedDayHolidays.isEmpty()) {
        item {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              "Nessun compleanno, onomastico o festa in questa data. Tocca \"+\" per aggiungerlo.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(14.dp),
            )
          }
        }
      } else {
        items(selectedDayHolidays, key = { "hol_${it.id}" }) { holiday ->
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  "${holiday.category.emoji} ${holiday.title}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  "Programmato alle ${GreetingLogic.formatTime(holiday.hour, holiday.minute)} • ${holiday.recipients.size} contatti",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Button(
                onClick = { onStartHolidayQueue(holiday) },
                colors = ButtonDefaults.buttonColors(
                  containerColor = WhatsAppGreenDark,
                  contentColor = Color.White,
                ),
              ) {
                Text("Invia")
              }
            }
          }
        }

        items(selectedDayEvents, key = { "sel_${it.id}" }) { event ->
          PersonalEventCard(
            event = event,
            daysRemaining = GreetingLogic.daysUntilNextOccurrence(event.month, event.day, today),
            onSend = { onOpenSendDialog(event) },
            onEdit = { editingEvent = event },
            onDelete = { onDeleteEvent(event.id) },
          )
        }
      }

      // Upcoming personal events section
      item {
        Spacer(Modifier.height(6.dp))
        Text(
          "Prossimi compleanni e onomastici",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }

      if (upcomingEvents.isEmpty()) {
        item {
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                "Nessun compleanno o onomastico salvato",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                "Tocca il tasto + per aggiungere compleanni o onomastici dei tuoi contatti: il giorno giusto riceverai la notifica \"Oggi è il compleanno di..., vuoi mandargli gli auguri?\"",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Button(onClick = { showCreateDialog = true }) {
                Text("Aggiungi il primo evento")
              }
            }
          }
        }
      } else {
        items(upcomingEvents, key = { "up_${it.first.id}" }) { (event, days) ->
          PersonalEventCard(
            event = event,
            daysRemaining = days,
            onSend = { onOpenSendDialog(event) },
            onEdit = { editingEvent = event },
            onDelete = { onDeleteEvent(event.id) },
          )
        }
      }

      item { Spacer(Modifier.height(80.dp)) }
    }
  }

  if (showCreateDialog || editingEvent != null) {
    EventEditorDialog(
      initial = editingEvent,
      defaultDay = selectedDate.dayOfMonth,
      defaultMonth = selectedDate.monthValue,
      defaultHour = dbState.settings.defaultReminderHour,
      defaultMinute = dbState.settings.defaultReminderMinute,
      defaultTemplates = dbState.templates,
      contacts = contacts,
      hasContactsPermission = hasContactsPermission,
      isLoadingContacts = isLoadingContacts,
      onRequestContactsPermission = onRequestContactsPermission,
      onSave = { evt ->
        onSaveEvent(evt)
        showCreateDialog = false
        editingEvent = null
      },
      onDismiss = {
        showCreateDialog = false
        editingEvent = null
      },
    )
  }
}

@Composable
private fun PersonalEventCard(
  event: GreetingEvent,
  daysRemaining: Int,
  onSend: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val countdownText = when (daysRemaining) {
    0 -> "OGGI!"
    1 -> "Domani"
    else -> "Tra $daysRemaining giorni"
  }
  val accentColor = Color(event.category.colorHex)

  Card(
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(
      width = if (daysRemaining == 0) 1.5.dp else 1.dp,
      color = if (daysRemaining == 0) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
    ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              "${event.category.emoji} ${event.contactFirstName}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = accentColor.copy(alpha = 0.14f),
            ) {
              Text(
                countdownText,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
          Text(
            "${event.category.labelIt} • ${GreetingLogic.formatDayMonth(event.day, event.month)} alle ${GreetingLogic.formatTime(event.hour, event.minute)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            "${event.contactFullName} • ${event.phoneNumber}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Icon(
          if (event.notifyEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
          contentDescription = null,
          tint = if (event.notifyEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
      }

      if (!event.customMessage.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            "Testo salvato: \"${event.customMessage}\"",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(8.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = onSend,
          colors = ButtonDefaults.buttonColors(
            containerColor = WhatsAppGreenDark,
            contentColor = Color.White,
          ),
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Auguri WhatsApp", maxLines = 1)
        }
        IconButton(onClick = onEdit) {
          Icon(Icons.Rounded.Edit, contentDescription = "Modifica")
        }
        IconButton(onClick = onDelete) {
          Icon(Icons.Rounded.Delete, contentDescription = "Elimina", tint = MaterialTheme.colorScheme.error)
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventEditorDialog(
  initial: GreetingEvent?,
  defaultDay: Int,
  defaultMonth: Int,
  defaultHour: Int,
  defaultMinute: Int,
  defaultTemplates: Map<String, String>,
  contacts: List<PhoneContact>,
  hasContactsPermission: Boolean,
  isLoadingContacts: Boolean,
  onRequestContactsPermission: () -> Unit,
  onSave: (GreetingEvent) -> Unit,
  onDismiss: () -> Unit,
) {
  var category by remember { mutableStateOf(initial?.category ?: EventCategory.BIRTHDAY) }
  var contactId by remember { mutableStateOf(initial?.contactId ?: "") }
  var fullName by remember { mutableStateOf(initial?.contactFullName ?: "") }
  var firstName by remember { mutableStateOf(initial?.contactFirstName ?: "") }
  var phone by remember { mutableStateOf(initial?.phoneNumber ?: "") }
  var dayText by remember { mutableStateOf((initial?.day ?: defaultDay).toString()) }
  var monthText by remember { mutableStateOf((initial?.month ?: defaultMonth).toString()) }
  var hourText by remember { mutableStateOf((initial?.hour ?: defaultHour).toString()) }
  var minuteText by remember { mutableStateOf((initial?.minute ?: defaultMinute).toString().padStart(2, '0')) }
  var customMessage by remember { mutableStateOf(initial?.customMessage ?: "") }
  var notifyEnabled by remember { mutableStateOf(initial?.notifyEnabled ?: true) }
  var showContactPicker by remember { mutableStateOf(false) }

  val previewTemplate = defaultTemplates[category.name] ?: "Ciao {nome}, tantissimi auguri!"
  val previewMessage = GreetingLogic.resolveEffectiveMessage(
    customMessage = customMessage.ifBlank { null },
    defaultTemplate = previewTemplate,
    firstName = firstName.ifBlank { "Francesco" },
  )

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) "Nuovo evento in calendario" else "Modifica evento") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(EventCategory.BIRTHDAY, EventCategory.NAME_DAY, EventCategory.CUSTOM).forEach { cat ->
            FilterChip(
              selected = category == cat,
              onClick = { category = cat },
              label = { Text("${cat.emoji} ${cat.labelIt}") },
            )
          }
        }

        OutlinedButton(
          onClick = { showContactPicker = true },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Rounded.Contacts, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Scegli contatto dalla rubrica")
        }

        OutlinedTextField(
          value = firstName,
          onValueChange = { firstName = it },
          label = { Text("Nome usato negli auguri (solo nome)") },
          placeholder = { Text("Es. Francesco") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = fullName,
          onValueChange = { fullName = it },
          label = { Text("Nome completo (solo per te)") },
          placeholder = { Text("Es. Francesco Marino") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text("Numero WhatsApp") },
          placeholder = { Text("Es. 333 1234567") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = dayText,
            onValueChange = { dayText = it.filter { c -> c.isDigit() }.take(2) },
            label = { Text("Giorno") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = monthText,
            onValueChange = { monthText = it.filter { c -> c.isDigit() }.take(2) },
            label = { Text("Mese (1-12)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = hourText,
            onValueChange = { hourText = it.filter { c -> c.isDigit() }.take(2) },
            label = { Text("Ora notifica") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = minuteText,
            onValueChange = { minuteText = it.filter { c -> c.isDigit() }.take(2) },
            label = { Text("Minuti") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("Avvisami con notifica ogni anno", style = MaterialTheme.typography.bodyMedium)
          Switch(checked = notifyEnabled, onCheckedChange = { notifyEnabled = it })
        }

        OutlinedTextField(
          value = customMessage,
          onValueChange = { customMessage = it },
          label = { Text("Messaggio fisso per questa persona (opzionale)") },
          placeholder = { Text("Vuoto = usa testo preimpostato di ${category.labelIt}") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )

        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text(
              "Anteprima WhatsApp:",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(previewMessage, style = MaterialTheme.typography.bodySmall)
          }
        }
      }
    },
    confirmButton = {
      val parsedMonth = monthText.toIntOrNull()?.coerceIn(1, 12) ?: defaultMonth
      val parsedDay = dayText.toIntOrNull()?.coerceIn(1, 31) ?: defaultDay
      val parsedHour = hourText.toIntOrNull()?.coerceIn(0, 23) ?: defaultHour
      val parsedMinute = minuteText.toIntOrNull()?.coerceIn(0, 59) ?: defaultMinute
      Button(
        onClick = {
          val cleanFirst = firstName.trim().ifBlank {
            GreetingLogic.extractFirstName(givenName = null, displayName = fullName)
          }
          onSave(
            GreetingEvent(
              id = initial?.id ?: "",
              category = category,
              contactId = contactId.ifBlank { "manual_${phone.filter { it.isDigit() }}" },
              contactFullName = fullName.trim().ifBlank { cleanFirst },
              contactFirstName = cleanFirst,
              phoneNumber = phone.trim(),
              month = parsedMonth,
              day = parsedDay,
              hour = parsedHour,
              minute = parsedMinute,
              customMessage = customMessage.trim().takeIf { it.isNotBlank() },
              notifyEnabled = notifyEnabled,
            )
          )
        },
        enabled = (firstName.isNotBlank() || fullName.isNotBlank()) && phone.filter { it.isDigit() }.length >= 6,
      ) {
        Text("Salva")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Annulla") }
    },
  )

  if (showContactPicker) {
    SingleContactPickerDialog(
      contacts = contacts,
      hasPermission = hasContactsPermission,
      isLoading = isLoadingContacts,
      onRequestPermission = onRequestContactsPermission,
      onSelect = { contact ->
        contactId = contact.id
        fullName = contact.fullName
        firstName = contact.firstName
        phone = contact.phoneNumber
        if (category == EventCategory.BIRTHDAY && contact.birthdayMonth != null && contact.birthdayDay != null) {
          monthText = contact.birthdayMonth.toString()
          dayText = contact.birthdayDay.toString()
        }
        showContactPicker = false
      },
      onDismiss = { showContactPicker = false },
    )
  }
}
