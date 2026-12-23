package it.francesco.auguriwa.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import it.francesco.auguriwa.data.DefaultData
import it.francesco.auguriwa.data.EventCategory
import it.francesco.auguriwa.data.HolidayCampaign
import it.francesco.auguriwa.data.HolidayRecipient
import it.francesco.auguriwa.data.PhoneContact
import it.francesco.auguriwa.domain.GreetingLogic
import it.francesco.auguriwa.ui.theme.WhatsAppGreenDark

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HolidaysTab(
  holidays: List<HolidayCampaign>,
  contacts: List<PhoneContact>,
  hasContactsPermission: Boolean,
  isLoadingContacts: Boolean,
  onRequestContactsPermission: () -> Unit,
  onSaveHoliday: (HolidayCampaign) -> Unit,
  onDeleteHoliday: (String) -> Unit,
  onUpdateRecipients: (holidayId: String, recipients: List<HolidayRecipient>) -> Unit,
  onStartQueue: (HolidayCampaign) -> Unit,
) {
  var pickingForHoliday by remember { mutableStateOf<HolidayCampaign?>(null) }
  var editingHoliday by remember { mutableStateOf<HolidayCampaign?>(null) }
  var showCreateHoliday by remember { mutableStateOf(false) }

  Scaffold(
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showCreateHoliday = true },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
      ) {
        Icon(Icons.Rounded.Add, contentDescription = "Nuova lista festività")
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Spacer(Modifier.height(4.dp))
        Text(
          "Feste e Invio Multiplo",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          "Scegli i contatti dalla rubrica, programma data e ora, modifica il testo: ogni persona riceve il proprio nome senza cognome.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      items(holidays, key = { it.id }) { holiday ->
        val accent = Color(holiday.category.colorHex)
        val daysLeft = GreetingLogic.daysUntilNextOccurrence(holiday.month, holiday.day)
        val daysBadge = when (daysLeft) {
          0 -> "OGGI!"
          1 -> "Domani"
          else -> "Tra $daysLeft giorni"
        }
        val sampleName = holiday.recipients.firstOrNull()?.contactFirstName ?: "Francesco"
        val preview = GreetingLogic.renderMessage(holiday.templateText, sampleName)
        val isBuiltIn = holiday.id == DefaultData.HOLIDAY_CHRISTMAS_ID ||
          holiday.id == DefaultData.HOLIDAY_NEW_YEAR_ID

        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    "${holiday.category.emoji} ${holiday.title}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                  )
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.14f),
                  ) {
                    Text(
                      daysBadge,
                      style = MaterialTheme.typography.labelSmall,
                      color = accent,
                      fontWeight = FontWeight.Bold,
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                  }
                }
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    Icons.Rounded.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    "${GreetingLogic.formatDayMonth(holiday.day, holiday.month)} alle ${GreetingLogic.formatTime(holiday.hour, holiday.minute)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              Switch(
                checked = holiday.notifyEnabled,
                onCheckedChange = { enabled ->
                  onSaveHoliday(holiday.copy(notifyEnabled = enabled))
                },
              )
            }

            // Message preview box
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text(
                  "Anteprima (solo nome: $sampleName):",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                Text(preview, style = MaterialTheme.typography.bodyMedium)
              }
            }

            // Selected recipients chips
            if (holiday.recipients.isEmpty()) {
              Text(
                "Nessun contatto selezionato: tocca \"Contatti\" per sceglierli dalla rubrica.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              Text(
                "${holiday.recipients.size} destinatari selezionati:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                holiday.recipients.take(8).forEach { rec ->
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                  ) {
                    Text(
                      if (!rec.customMessage.isNullOrBlank()) "${rec.contactFirstName} ★" else rec.contactFirstName,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                }
                if (holiday.recipients.size > 8) {
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                  ) {
                    Text(
                      "+ altri ${holiday.recipients.size - 8}",
                      style = MaterialTheme.typography.labelSmall,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                }
              }
            }

            // Action row
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = { pickingForHoliday = holiday },
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Contatti (${holiday.recipients.size})", maxLines = 1)
              }
              OutlinedButton(
                onClick = { editingHoliday = holiday },
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Testo / Data", maxLines = 1)
              }
              if (!isBuiltIn) {
                IconButton(onClick = { onDeleteHoliday(holiday.id) }) {
                  Icon(
                    Icons.Rounded.Delete,
                    contentDescription = "Elimina lista",
                    tint = MaterialTheme.colorScheme.error,
                  )
                }
              }
            }

            Button(
              onClick = { onStartQueue(holiday) },
              colors = ButtonDefaults.buttonColors(
                containerColor = WhatsAppGreenDark,
                contentColor = Color.White,
              ),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            ) {
              Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(
                if (holiday.recipients.isEmpty()) {
                  "Avvia invio WhatsApp"
                } else {
                  "Avvia invio WhatsApp (${holiday.recipients.size} contatti)"
                },
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      item { Spacer(Modifier.height(80.dp)) }
    }
  }

  pickingForHoliday?.let { holiday ->
    MultiContactPickerDialog(
      title = "Contatti per ${holiday.title}",
      contacts = contacts,
      initiallySelected = holiday.recipients,
      hasPermission = hasContactsPermission,
      isLoading = isLoadingContacts,
      onRequestPermission = onRequestContactsPermission,
      onConfirm = { selected ->
        onUpdateRecipients(holiday.id, selected)
        pickingForHoliday = null
      },
      onDismiss = { pickingForHoliday = null },
    )
  }

  if (showCreateHoliday || editingHoliday != null) {
    HolidayEditorDialog(
      initial = editingHoliday,
      onSave = { campaign ->
        onSaveHoliday(campaign)
        showCreateHoliday = false
        editingHoliday = null
      },
      onDismiss = {
        showCreateHoliday = false
        editingHoliday = null
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HolidayEditorDialog(
  initial: HolidayCampaign?,
  onSave: (HolidayCampaign) -> Unit,
  onDismiss: () -> Unit,
) {
  var title by remember { mutableStateOf(initial?.title ?: "") }
  var category by remember { mutableStateOf(initial?.category ?: EventCategory.CUSTOM) }
  var dayText by remember { mutableStateOf((initial?.day ?: 25).toString()) }
  var monthText by remember { mutableStateOf((initial?.month ?: 12).toString()) }
  var hourText by remember { mutableStateOf((initial?.hour ?: 9).toString()) }
  var minuteText by remember { mutableStateOf((initial?.minute ?: 0).toString().padStart(2, '0')) }
  var templateText by remember {
    mutableStateOf(
      initial?.templateText ?: "Ciao {nome}, tantissimi auguri! ✨"
    )
  }
  var notifyEnabled by remember { mutableStateOf(initial?.notifyEnabled ?: true) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) "Nuova lista auguri" else "Modifica ${initial.title}") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Nome festività o lista") },
          placeholder = { Text("Es. Natale, Pasqua, Clienti...") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        if (initial == null) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(EventCategory.CHRISTMAS, EventCategory.NEW_YEAR, EventCategory.CUSTOM).forEach { cat ->
              FilterChip(
                selected = category == cat,
                onClick = { category = cat },
                label = { Text("${cat.emoji} ${cat.labelIt}") },
              )
            }
          }
        }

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
          Text("Notifica programmata", style = MaterialTheme.typography.bodyMedium)
          Switch(checked = notifyEnabled, onCheckedChange = { notifyEnabled = it })
        }

        OutlinedTextField(
          value = templateText,
          onValueChange = { templateText = it },
          label = { Text("Testo preimpostato (usa {nome})") },
          minLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )

        AssistChip(
          onClick = { templateText = "$templateText {nome}".trim() },
          label = { Text("+ Inserisci {nome}") },
        )

        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text(
              "Anteprima con solo nome:",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              GreetingLogic.renderMessage(templateText, "Francesco"),
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            HolidayCampaign(
              id = initial?.id ?: "",
              title = title.trim(),
              category = category,
              month = monthText.toIntOrNull()?.coerceIn(1, 12) ?: 12,
              day = dayText.toIntOrNull()?.coerceIn(1, 31) ?: 25,
              hour = hourText.toIntOrNull()?.coerceIn(0, 23) ?: 9,
              minute = minuteText.toIntOrNull()?.coerceIn(0, 59) ?: 0,
              templateText = templateText.trim(),
              recipients = initial?.recipients ?: emptyList(),
              notifyEnabled = notifyEnabled,
            )
          )
        },
        enabled = title.isNotBlank() && templateText.isNotBlank(),
      ) {
        Text("Salva")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Annulla") }
    },
  )
}
