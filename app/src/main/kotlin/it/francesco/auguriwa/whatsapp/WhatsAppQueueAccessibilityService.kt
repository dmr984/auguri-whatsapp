package it.francesco.auguriwa.whatsapp

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import it.francesco.auguriwa.AuguriApp

/**
 * Servizio opzionale: attivo SOLO quando l'utente ha avviato una coda di invio in AuguriWA.
 * Quando l'utente tocca manualmente il tasto Invia su WhatsApp, il servizio rileva il tocco
 * e apre automaticamente la chat del contatto successivo nella coda.
 */
class WhatsAppQueueAccessibilityService : AccessibilityService() {

  private val mainHandler = Handler(Looper.getMainLooper())
  private var lastHandledTriggerMs = 0L

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    if (event == null) return
    val pkg = event.packageName?.toString() ?: return
    if (pkg != WhatsAppLauncher.PKG_WHATSAPP && pkg != WhatsAppLauncher.PKG_WHATSAPP_BUSINESS) {
      return
    }

    val queueState = SendQueueCoordinator.state.value
    if (!queueState.isActive || !queueState.awaitingWhatsAppSend) return

    if (event.eventType != AccessibilityEvent.TYPE_VIEW_CLICKED) return

    val now = System.currentTimeMillis()
    // Ignore stale clicks immediately after launching WhatsApp or duplicate click events
    if (now - queueState.lastOpenedTimestamp < 700L) return
    if (now - lastHandledTriggerMs < 1300L) return

    val source = event.source
    val viewId = source?.viewIdResourceName?.lowercase().orEmpty()
    val contentDesc = (source?.contentDescription?.toString() ?: event.contentDescription?.toString()).orEmpty().lowercase()
    val eventText = event.text.joinToString(" ").lowercase()

    val isSendButton = viewId.endsWith(":id/send") ||
      viewId.contains("send_button") ||
      contentDesc == "invia" ||
      contentDesc == "send" ||
      contentDesc.startsWith("invia ") ||
      eventText == "invia" ||
      eventText == "send"

    if (!isSendButton) return

    lastHandledTriggerMs = now
    mainHandler.postDelayed({
      val latest = SendQueueCoordinator.state.value
      if (latest.isActive && latest.awaitingWhatsAppSend) {
        SendQueueCoordinator.markCurrentSentAndAdvance(
          context = this,
          repository = AuguriApp.instance.repository,
          autoLaunchNext = true,
        )
      }
    }, 950L)
  }

  override fun onInterrupt() {
    mainHandler.removeCallbacksAndMessages(null)
  }

  override fun onDestroy() {
    mainHandler.removeCallbacksAndMessages(null)
    super.onDestroy()
  }
}
