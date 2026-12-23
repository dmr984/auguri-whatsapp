package it.francesco.auguriwa.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import it.francesco.auguriwa.data.AuguriDatabaseState
import it.francesco.auguriwa.data.DefaultData
import it.francesco.auguriwa.data.EventCategory
import it.francesco.auguriwa.data.SentHistoryEntry
import it.francesco.auguriwa.domain.GreetingLogic
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TemplatesAndHistoryTab(
  dbState: AuguriDatabaseState,
  onSaveTemplate: (EventCategory, String) -> Unit,
  onClearEventCustomMessage: (String) -> Unit,
  onClearHolidayRecipientMessage: (holidayId: String, contactId: String) -> Unit,
  onReuseHistoryForNextYear: (SentHistoryEntry) -> Unit,
  onDeleteHistoryEntry: (String) -> Unit,
) {
  var selectedSubTab by remember { mutableIntStateOf(0) }
  val subTabs = listOf("Preimpostati", "Per persona", "Storico")

  Column(modifier = Modifier.fillMaxSize()) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
      Text(
        "Messaggi e Storico",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
      )
      Text(
        "Modifica i testi preimpostati o rivedi i messaggi salvati per ogni persona anno per anno.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    TabRow(selectedTabIndex = selectedSubTab) {
      subTabs.forEachIndexed { idx, title ->
        Tab(
          selected = selectedSubTab == idx,
          onClick = { selectedSubTab = idx },
          text = { Text(title, maxLines = 1) },
        )
      }
    }

    when (selectedSubTab) {
      0 -> TemplatesEditorList(
        templates = dbState.templates,
        onSaveTemplate = onSaveTemplate,
      )
      1 -> SavedPerPersonList(
        dbState = dbState,
        onClearEventCustomMessage = onClearEventCustomMessage,
        onClearHolidayRecipientMessage = onClearHolidayRecipientMessage,
      )
      2 -> HistoryList(
        history = dbState.history,
        onReuseForNextYear = onReuseHistoryForNextYear,
        onDelete = onDeleteHistoryEntry,
      )
    }
  }
}

@Composable
private fun TemplatesEditorList(
  templates: Map<String, String>,
  onSaveTemplate: (EventCategory, String) -> Unit,
) {
  val defaults = remember { DefaultData.defaultTemplates() }
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item { Spacer(Modifier.height(4.dp)) }
    items(EventCategory.entries, key = { it.name }) { category ->
      val savedText = templates[category.name] ?: defaults.getValue(category.name)
      var draft by remember(savedText) { mutableStateOf(savedText) }
      val isDirty = draft.trim() != savedText.trim()

      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            "${category.emoji} ${category.labelIt}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            label = { Text("Testo modello (usa {nome})") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AssistChip(
              onClick = { draft = "$draft {nome}".trim() },
              label = { Text("+ {nome}") },
            )
            AssistChip(
              onClick = { draft = defaults.getValue(category.name) },
              leadingIcon = { Icon(Icons.Rounded.Restore, contentDescription = null) },
              label = { Text("Ripristina") },
            )
          }
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(10.dp)) {
              Text(
                "Anteprima con solo nome (es. Francesco):",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                GreetingLogic.renderMessage(draft, "Francesco"),
                style = MaterialTheme.typography.bodySmall,
              )
            }
          }
          Button(
            onClick = { onSaveTemplate(category, draft.trim()) },
            enabled = isDirty && draft.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(if (isDirty) "Salva testo preimpostato" else "Salvato")
          }
        }
      }
    }
    item { Spacer(Modifier.height(24.dp)) }
  }
}

@Composable
private fun SavedPerPersonList(
  dbState: AuguriDatabaseState,
  onClearEventCustomMessage: (String) -> Unit,
  onClearHolidayRecipientMessage: (holidayId: String, contactId: String) -> Unit,
) {
  val savedEvents = remember(dbState.events) {
    dbState.events.filter { !it.customMessage.isNullOrBlank() }
  }
  val savedHolidayRecipients = remember(dbState.holidays) {
    dbState.holidays.flatMap { holiday ->
      holiday.recipients
        .filter { !it.customMessage.isNullOrBlank() }
        .map { rec -> holiday to rec }
    }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item { Spacer(Modifier.height(4.dp)) }
    if (savedEvents.isEmpty() && savedHolidayRecipients.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            "Quando invii un augurio personalizzato a una persona e spunti \"Salva anche per il prossimo anno\", il suo messaggio fisso apparirà qui e verrà riproposto automaticamente negli anni successivi.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      items(savedEvents, key = { "pe_${it.id}" }) { evt ->
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                "${evt.category.emoji} ${evt.contactFirstName} (${evt.category.labelIt})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                evt.customMessage.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
              )
            }
            IconButton(onClick = { onClearEventCustomMessage(evt.id) }) {
              Icon(Icons.Rounded.Delete, contentDescription = "Rimuovi testo salvato")
            }
          }
        }
      }
      items(savedHolidayRecipients, key = { "phr_${it.first.id}_${it.second.contactId}" }) { (holiday, rec) ->
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                "${holiday.category.emoji} ${rec.contactFirstName} (${holiday.title})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                rec.customMessage.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
              )
            }
            IconButton(onClick = { onClearHolidayRecipientMessage(holiday.id, rec.contactId) }) {
              Icon(Icons.Rounded.Delete, contentDescription = "Rimuovi testo salvato")
            }
          }
        }
      }
    }
    item { Spacer(Modifier.height(24.dp)) }
  }
}

@Composable
private fun HistoryList(
  history: List<SentHistoryEntry>,
  onReuseForNextYear: (SentHistoryEntry) -> Unit,
  onDelete: (String) -> Unit,
) {
  val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.ITALY) }
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item { Spacer(Modifier.height(4.dp)) }
    if (history.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            "Qui troverai lo storico di tutti gli auguri inviati ogni anno, così potrai vedere cosa hai scritto a ciascuna persona e riutilizzarlo l'anno seguente.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      items(history, key = { it.id }) { entry ->
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  "${entry.category.emoji} ${entry.contactFirstName} • Anno ${entry.year}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  "${entry.category.labelIt} • ${dateFormatter.format(Date(entry.timestampMillis))}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(onClick = { onDelete(entry.id) }) {
                Icon(Icons.Rounded.Delete, contentDescription = "Elimina voce")
              }
            }
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                entry.sentMessage,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(10.dp),
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              if (entry.savedForNextYear) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    Icons.Rounded.BookmarkAdded,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                  Text(
                    " Salvato anche per il prossimo anno",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              } else {
                OutlinedButton(onClick = { onReuseForNextYear(entry) }) {
                  Text("Imposta uguale per il prossimo anno")
                }
              }
            }
          }
        }
      }
    }
    item { Spacer(Modifier.height(24.dp)) }
  }
}
