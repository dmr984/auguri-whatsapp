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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import it.francesco.auguriwa.ui.theme.WhatsAppGreen
import it.francesco.auguriwa.ui.theme.WhatsAppGreenDark
import it.francesco.auguriwa.whatsapp.QueueItemStatus
import it.francesco.auguriwa.whatsapp.QueueRecipientItem
import it.francesco.auguriwa.whatsapp.SendQueueState
import it.francesco.auguriwa.whatsapp.WhatsAppLauncher

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SendQueueScreen(
  queueState: SendQueueState,
  onLaunchCurrent: () -> Unit,
  onLaunchAt: (Int) -> Unit,
  onMarkSentAndNext: () -> Unit,
  onSkipCurrent: () -> Unit,
  onEditItem: (contactId: String, newMessage: String, saveForNextYear: Boolean) -> Unit,
  onResetItem: (contactId: String) -> Unit,
  onClose: () -> Unit,
  onFinishAndClear: () -> Unit,
) {
  val context = LocalContext.current
  val accessibilityOn = remember(queueState) {
    WhatsAppLauncher.isAccessibilityServiceEnabled(context)
  }
  var editingItem by remember { mutableStateOf<QueueRecipientItem?>(null) }

  val total = queueState.items.size.coerceAtLeast(1)
  val doneCount = queueState.items.count {
    it.status == QueueItemStatus.SENT || it.status == QueueItemStatus.SKIPPED
  }
  val progress = doneCount.toFloat() / total.toFloat()

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              "${queueState.category.emoji} Coda ${queueState.campaignTitle}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              "${queueState.sentCount} inviati su ${queueState.items.size}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        navigationIcon = {
          IconButton(onClick = onClose) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Indietro")
          }
        },
        actions = {
          TextButton(onClick = onFinishAndClear) {
            Text("Termina")
          }
        },
      )
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier.fillMaxWidth(),
        color = WhatsAppGreenDark,
      )

      // Accessibility auto-advance status pill
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (accessibilityOn) {
          MaterialTheme.colorScheme.primaryContainer
        } else {
          MaterialTheme.colorScheme.surfaceVariant
        },
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = if (accessibilityOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              if (accessibilityOn) {
                "Passaggio automatico attivo!"
              } else {
                "Vuoi passare al contatto successivo da WhatsApp?"
              },
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              if (accessibilityOn) {
                "Tocca Invia su WhatsApp e si aprirà da solo il contatto seguente."
              } else {
                "Attiva il servizio di accessibilità AuguriWA per aprire la chat successiva subito dopo aver toccato Invia."
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (!accessibilityOn) {
            TextButton(onClick = { WhatsAppLauncher.openAccessibilitySettings(context) }) {
              Text("Attiva")
            }
          }
        }
      }

      if (queueState.lastError != null) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.errorContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            queueState.lastError,
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      // Highlight card for current item or completion state
      if (queueState.isFinished) {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              Icons.Rounded.CheckCircle,
              contentDescription = null,
              tint = WhatsAppGreenDark,
              modifier = Modifier.size(48.dp),
            )
            Text(
              "Tutti gli auguri sono stati gestiti!",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              "${queueState.sentCount} messaggi inviati e salvati nello storico.",
              style = MaterialTheme.typography.bodyMedium,
            )
            Button(
              onClick = onFinishAndClear,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Chiudi coda")
            }
          }
        }
      } else {
        val current = queueState.currentItem
        if (current != null) {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, WhatsAppGreen),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    "PROSSIMO DESTINATARIO (${queueState.currentIndex + 1}/${queueState.items.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = WhatsAppGreenDark,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    current.firstName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    "${current.fullName} • ${current.phoneNumber}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                IconButton(onClick = { editingItem = current }) {
                  Icon(Icons.Rounded.Edit, contentDescription = "Modifica messaggio")
                }
              }

              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  current.message,
                  style = MaterialTheme.typography.bodyMedium,
                  modifier = Modifier.padding(12.dp),
                )
              }

              Button(
                onClick = onLaunchCurrent,
                colors = ButtonDefaults.buttonColors(
                  containerColor = WhatsAppGreenDark,
                  contentColor = Color.White,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(50.dp),
              ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                  "Apri WhatsApp per ${current.firstName}",
                  fontWeight = FontWeight.Bold,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = onMarkSentAndNext,
                  modifier = Modifier.weight(1f),
                ) {
                  Text("Segna inviato", maxLines = 1)
                }
                OutlinedButton(
                  onClick = onSkipCurrent,
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Salta", maxLines = 1)
                }
              }
            }
          }
        }
      }

      Text(
        "Elenco destinatari",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )

      LazyColumn(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        itemsIndexed(queueState.items, key = { _, item -> item.contactId }) { index, item ->
          val isCurrent = index == queueState.currentIndex && !queueState.isFinished
          Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
              containerColor = when (item.status) {
                QueueItemStatus.SENT -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                QueueItemStatus.OPENED -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
                QueueItemStatus.SKIPPED -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                QueueItemStatus.PENDING -> MaterialTheme.colorScheme.surface
              },
            ),
            border = if (isCurrent) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    item.firstName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    "(${item.fullName})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                  )
                }
                Text(
                  item.message,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 2,
                )
                val statusLabel = when (item.status) {
                  QueueItemStatus.SENT -> "✓ Inviato"
                  QueueItemStatus.OPENED -> "Aperto su WhatsApp"
                  QueueItemStatus.SKIPPED -> "Saltato"
                  QueueItemStatus.PENDING -> "In attesa"
                }
                Text(
                  if (item.saveForNextYear) "$statusLabel • Salvato anche per l'anno prossimo" else statusLabel,
                  style = MaterialTheme.typography.labelSmall,
                  color = if (item.status == QueueItemStatus.SENT) WhatsAppGreenDark else MaterialTheme.colorScheme.primary,
                )
              }

              IconButton(onClick = { editingItem = item }) {
                Icon(Icons.Rounded.Edit, contentDescription = "Modifica")
              }
              if (item.status == QueueItemStatus.SENT || item.status == QueueItemStatus.SKIPPED) {
                IconButton(onClick = { onResetItem(item.contactId) }) {
                  Icon(Icons.Rounded.Refresh, contentDescription = "Rimetti in coda")
                }
              } else {
                IconButton(onClick = { onLaunchAt(index) }) {
                  Icon(
                    Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Apri WhatsApp",
                    tint = WhatsAppGreenDark,
                  )
                }
              }
            }
          }
        }
        item { Spacer(Modifier.height(16.dp)) }
      }
    }
  }

  editingItem?.let { target ->
    var editedText by remember(target.contactId) { mutableStateOf(target.message) }
    var saveForNextYear by remember(target.contactId) { mutableStateOf(target.saveForNextYear) }
    AlertDialog(
      onDismissRequest = { editingItem = null },
      title = { Text("Personalizza per ${target.firstName}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = editedText,
            onValueChange = { editedText = it },
            label = { Text("Messaggio WhatsApp") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Checkbox(
              checked = saveForNextYear,
              onCheckedChange = { saveForNextYear = it },
            )
            Spacer(Modifier.width(4.dp))
            Text(
              "Salva questo testo per ${target.firstName} anche per il prossimo anno",
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onEditItem(target.contactId, editedText.trim(), saveForNextYear)
            editingItem = null
          },
          enabled = editedText.isNotBlank(),
        ) {
          Text("Salva")
        }
      },
      dismissButton = {
        TextButton(onClick = { editingItem = null }) { Text("Annulla") }
      },
    )
  }
}
