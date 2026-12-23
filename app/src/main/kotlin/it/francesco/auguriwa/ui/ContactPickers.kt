package it.francesco.auguriwa.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import it.francesco.auguriwa.data.HolidayRecipient
import it.francesco.auguriwa.data.PhoneContact

@Composable
fun SingleContactPickerDialog(
  contacts: List<PhoneContact>,
  hasPermission: Boolean,
  isLoading: Boolean,
  onRequestPermission: () -> Unit,
  onSelect: (PhoneContact) -> Unit,
  onDismiss: () -> Unit,
) {
  var query by remember { mutableStateOf("") }
  val filtered = remember(contacts, query) {
    val q = query.trim().lowercase()
    if (q.isEmpty()) contacts
    else contacts.filter {
      it.fullName.lowercase().contains(q) ||
        it.firstName.lowercase().contains(q) ||
        it.phoneNumber.contains(q)
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Scegli contatto dalla rubrica") },
    text = {
      Column(modifier = Modifier.fillMaxWidth()) {
        if (!hasPermission) {
          Text(
            "Per leggere i nomi e numeri della tua rubrica serve il permesso Contatti.",
            style = MaterialTheme.typography.bodyMedium,
          )
          Spacer(Modifier.height(12.dp))
          Button(onClick = onRequestPermission, modifier = Modifier.fillMaxWidth()) {
            Text("Concedi accesso alla rubrica")
          }
        } else {
          OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Cerca nome o numero...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(Modifier.height(8.dp))
          if (isLoading) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
              horizontalArrangement = Arrangement.Center,
            ) {
              CircularProgressIndicator()
            }
          } else if (filtered.isEmpty()) {
            Text(
              "Nessun contatto trovato.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(16.dp),
            )
          } else {
            LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
              items(filtered, key = { it.id }) { contact ->
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(contact) }
                    .padding(vertical = 10.dp, horizontal = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    Icons.Rounded.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                  Spacer(Modifier.width(12.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      contact.fullName,
                      style = MaterialTheme.typography.bodyLarge,
                      fontWeight = FontWeight.Medium,
                    )
                    Text(
                      "Solo nome: ${contact.firstName} • ${contact.phoneNumber}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
              }
            }
          }
        }
      }
    },
    confirmButton = {},
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Chiudi") }
    },
  )
}

@Composable
fun MultiContactPickerDialog(
  title: String,
  contacts: List<PhoneContact>,
  initiallySelected: List<HolidayRecipient>,
  hasPermission: Boolean,
  isLoading: Boolean,
  onRequestPermission: () -> Unit,
  onConfirm: (List<HolidayRecipient>) -> Unit,
  onDismiss: () -> Unit,
) {
  var query by remember { mutableStateOf("") }
  val initialMap = remember(initiallySelected) {
    initiallySelected.associateBy { it.contactId }
  }
  var selectedIds by remember(initiallySelected) {
    mutableStateOf(initiallySelected.map { it.contactId }.toSet())
  }
  var showOnlySelected by remember { mutableStateOf(false) }

  val filtered = remember(contacts, query, showOnlySelected, selectedIds) {
    val q = query.trim().lowercase()
    contacts.filter { contact ->
      val matchesQuery = q.isEmpty() ||
        contact.fullName.lowercase().contains(q) ||
        contact.firstName.lowercase().contains(q) ||
        contact.phoneNumber.contains(q)
      val matchesFilter = !showOnlySelected || contact.id in selectedIds
      matchesQuery && matchesFilter
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Column {
        Text(title)
        Text(
          "${selectedIds.size} selezionati • negli auguri verrà usato solo il nome",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    text = {
      Column(modifier = Modifier.fillMaxWidth()) {
        if (!hasPermission) {
          Text(
            "Concedi il permesso Contatti per scegliere i destinatari dalla tua rubrica.",
            style = MaterialTheme.typography.bodyMedium,
          )
          Spacer(Modifier.height(12.dp))
          Button(onClick = onRequestPermission, modifier = Modifier.fillMaxWidth()) {
            Text("Concedi accesso alla rubrica")
          }
        } else {
          OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Cerca contatto...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = {
                selectedIds = selectedIds + filtered.map { it.id }
              },
              modifier = Modifier.weight(1f),
            ) {
              Text("Tutti (${filtered.size})", maxLines = 1)
            }
            OutlinedButton(
              onClick = { selectedIds = emptySet() },
              modifier = Modifier.weight(1f),
            ) {
              Text("Nessuno", maxLines = 1)
            }
          }
          Spacer(Modifier.height(4.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .fillMaxWidth()
              .clickable { showOnlySelected = !showOnlySelected }
              .padding(vertical = 4.dp),
          ) {
            Icon(
              if (showOnlySelected) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(8.dp))
            Text("Mostra solo selezionati", style = MaterialTheme.typography.bodySmall)
          }
          Spacer(Modifier.height(4.dp))
          if (isLoading) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
              horizontalArrangement = Arrangement.Center,
            ) {
              CircularProgressIndicator()
            }
          } else if (filtered.isEmpty()) {
            Text(
              "Nessun contatto trovato.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(16.dp),
            )
          } else {
            LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
              items(filtered, key = { it.id }) { contact ->
                val isChecked = contact.id in selectedIds
                val hasCustomSaved = !initialMap[contact.id]?.customMessage.isNullOrBlank()
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                      selectedIds = if (isChecked) selectedIds - contact.id else selectedIds + contact.id
                    }
                    .padding(vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Checkbox(
                    checked = isChecked,
                    onCheckedChange = { checked ->
                      selectedIds = if (checked) selectedIds + contact.id else selectedIds - contact.id
                    },
                  )
                  Spacer(Modifier.width(6.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      contact.fullName,
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.Medium,
                    )
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                      ) {
                        Text(
                          "Nome: ${contact.firstName}",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onPrimaryContainer,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                      }
                      if (hasCustomSaved) {
                        Surface(
                          shape = RoundedCornerShape(6.dp),
                          color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f),
                        ) {
                          Text(
                            "Testo salvato",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                          )
                        }
                      }
                    }
                  }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val contactsById = contacts.associateBy { it.id }
          val result = selectedIds.mapNotNull { id ->
            val phoneContact = contactsById[id]
            val existing = initialMap[id]
            when {
              phoneContact != null -> HolidayRecipient(
                contactId = phoneContact.id,
                contactFullName = phoneContact.fullName,
                contactFirstName = phoneContact.firstName,
                phoneNumber = phoneContact.phoneNumber,
                customMessage = existing?.customMessage,
              )
              existing != null -> existing
              else -> null
            }
          }.sortedBy { it.contactFullName.lowercase() }
          onConfirm(result)
        },
        enabled = hasPermission,
      ) {
        Text("Salva (${selectedIds.size})")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Annulla") }
    },
  )
}
