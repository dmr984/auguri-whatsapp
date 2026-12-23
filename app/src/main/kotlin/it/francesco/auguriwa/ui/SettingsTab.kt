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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import it.francesco.auguriwa.data.AppSettings
import it.francesco.auguriwa.data.WhatsAppAppPreference
import it.francesco.auguriwa.notifications.GreetingNotificationHelper
import it.francesco.auguriwa.notifications.GreetingScheduler
import it.francesco.auguriwa.ui.theme.WhatsAppGreenDark
import it.francesco.auguriwa.whatsapp.WhatsAppLauncher

@Composable
fun SettingsTab(
  settings: AppSettings,
  hasContactsPermission: Boolean,
  onRequestPermissions: () -> Unit,
  onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
  onTestNotification: () -> Unit,
) {
  val context = LocalContext.current
  val hasNotifications = GreetingNotificationHelper.hasNotificationPermission(context)
  val hasExactAlarms = GreetingScheduler.canScheduleExactAlarms(context)
  val accessibilityEnabled = WhatsAppLauncher.isAccessibilityServiceEnabled(context)

  var countryCodeDraft by remember(settings.defaultCountryCode) {
    mutableStateOf(settings.defaultCountryCode)
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Spacer(Modifier.height(4.dp))
      Text(
        "Impostazioni",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
      )
      Text(
        "App autonoma 100% gratuita e offline per Samsung S25 Ultra.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    // Permissions card
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            "Permessi e promemoria",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          PermissionStatusRow(
            label = "Accesso alla rubrica",
            granted = hasContactsPermission,
            actionLabel = "Concedi",
            onAction = onRequestPermissions,
          )
          PermissionStatusRow(
            label = "Notifiche Android",
            granted = hasNotifications,
            actionLabel = "Attiva",
            onAction = onRequestPermissions,
          )
          PermissionStatusRow(
            label = "Allarmi esatti (orario preciso)",
            granted = hasExactAlarms,
            actionLabel = "Configura",
            onAction = { GreetingScheduler.openExactAlarmSettings(context) },
          )
          Button(
            onClick = onTestNotification,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Invia notifica di prova adesso")
          }
        }
      }
    }

    // Accessibility auto-advance card
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
          containerColor = if (accessibilityEnabled) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
          } else {
            MaterialTheme.colorScheme.surface
          },
        ),
        border = BorderStroke(
          1.dp,
          if (accessibilityEnabled) WhatsAppGreenDark else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
        ),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              Icons.Rounded.AutoAwesome,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(8.dp))
            Text(
              "Passaggio rapido da chat a chat",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (accessibilityEnabled) WhatsAppGreenDark.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Text(
              if (accessibilityEnabled) "STATO: ATTIVO" else "STATO: DISATTIVO (opzionale)",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = if (accessibilityEnabled) WhatsAppGreenDark else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
          Text(
            "Quando invii più auguri insieme (es. Natale), toccando la freccetta Invia su WhatsApp il servizio apre da solo la chat del contatto successivo, senza dover tornare ogni volta in AuguriWA.",
            style = MaterialTheme.typography.bodySmall,
          )
          Text(
            "Su Samsung S25 Ultra: Impostazioni → Accessibilità → App installate → AuguriWA → Attiva.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedButton(
            onClick = { WhatsAppLauncher.openAccessibilitySettings(context) },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(if (accessibilityEnabled) "Gestisci in Accessibilità" else "Apri Impostazioni Accessibilità")
          }
        }
      }
    }

    // WhatsApp preferences card
    item {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            "Preferenze WhatsApp",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )

          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            WhatsAppAppPreference.entries.forEach { pref ->
              FilterChip(
                selected = settings.whatsAppPreference == pref,
                onClick = { onUpdateSettings { it.copy(whatsAppPreference = pref) } },
                label = { Text(pref.labelIt) },
              )
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = countryCodeDraft,
              onValueChange = { countryCodeDraft = it.filter { c -> c.isDigit() }.take(4) },
              label = { Text("Prefisso internazionale predefinito") },
              prefix = { Text("+") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            Button(
              onClick = {
                val cleaned = countryCodeDraft.ifBlank { "39" }
                onUpdateSettings { it.copy(defaultCountryCode = cleaned) }
              },
              enabled = countryCodeDraft != settings.defaultCountryCode && countryCodeDraft.isNotBlank(),
            ) {
              Text("Salva")
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                "Segna inviato al rientro da WhatsApp",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
              )
              Text(
                "Utile se non usi il servizio di accessibilità: tornando indietro da WhatsApp passa subito al prossimo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = settings.autoMarkSentOnReturn,
              onCheckedChange = { checked ->
                onUpdateSettings { it.copy(autoMarkSentOnReturn = checked) }
              },
            )
          }
        }
      }
    }

    item {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          "AuguriWA v1.0.0 • Tutti i contatti, le date e i messaggi restano esclusivamente sul tuo telefono. Nessun abbonamento, nessuna API a pagamento.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(14.dp),
        )
      }
      Spacer(Modifier.height(24.dp))
    }
  }
}

@Composable
private fun PermissionStatusRow(
  label: String,
  granted: Boolean,
  actionLabel: String,
  onAction: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
      contentDescription = null,
      tint = if (granted) WhatsAppGreenDark else MaterialTheme.colorScheme.tertiary,
    )
    Spacer(Modifier.width(10.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
      Text(
        if (granted) "Attivo" else "Richiesto",
        style = MaterialTheme.typography.labelSmall,
        color = if (granted) WhatsAppGreenDark else MaterialTheme.colorScheme.tertiary,
      )
    }
    if (!granted) {
      OutlinedButton(onClick = onAction) {
        Text(actionLabel)
      }
    }
  }
}
