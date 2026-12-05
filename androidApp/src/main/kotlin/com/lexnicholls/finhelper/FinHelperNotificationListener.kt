package com.lexnicholls.finhelper

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.lexnicholls.finhelper.util.formatCop
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FinHelperNotificationListener : NotificationListenerService() {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        val sbnNotNull = sbn ?: return
        val packageName = sbnNotNull.packageName ?: return

        val extras = sbnNotNull.notification?.extras ?: return
        val title = extras.getString("android.title") ?: ""
        val text = extras.getCharSequence("android.text")?.toString() ?: ""

        val combinedText = "$title $text"

        val account = when {
            packageName.contains("nu.production") || packageName.contains("nu") -> "Nu"
            packageName.contains("nequi") -> "Nequi"
            packageName.contains("todo1") || packageName.contains("bancolombia") -> "Bancolombia"
            packageName.contains("lulobank") -> "Lulo"
            packageName.contains("daviplata") -> "Daviplata"
            packageName.contains("wallet") -> "Tarjeta de Crédito"
            else -> return
        }

        val lowerText = combinedText.lowercase()
        if (!lowerText.contains("compra") && !lowerText.contains("pago") &&
            !lowerText.contains("transacción") && !lowerText.contains("descuento") &&
            !lowerText.contains("salida") && !lowerText.contains("$")
        ) {
            return
        }

        val amount = extractAmount(combinedText) ?: return
        val description = extractDescription(title, text, account)

        scope.launch {
            try {
                Backend.addTransaction(
                    Transaction(
                        description = description,
                        amount = amount,
                        category = "Compras y Tech",
                        type = "EXPENSE",
                        account = account,
                        date = todayDateString()
                    )
                )
                showLocalNotification(amount, account, description)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun extractAmount(text: String): Double? {
        val regex = Regex("""(?:\$|COP)?\s*([0-9]{1,3}(?:\.[0-9]{3})+|[0-9]{4,})""")
        val match = regex.find(text) ?: return null
        val rawNum = match.groupValues[1].replace(".", "")
        return rawNum.toDoubleOrNull()
    }

    private fun extractDescription(title: String, text: String, account: String): String {
        val fullStr = if (text.isNotBlank()) text else title
        return when {
            fullStr.contains(" en ", ignoreCase = true) -> {
                val afterEn = fullStr.substringAfter(" en ").trim()
                afterEn.take(30)
            }
            title.isNotBlank() -> title.take(30)
            else -> "Gasto automático $account"
        }
    }

    @SuppressLint("MissingPermission")
    private fun showLocalNotification(amount: Double, account: String, description: String) {
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "finhelper_auto_tx"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Registros Automáticos",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            notificationManager.createNotificationChannel(channel)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return
            }
        }

        val amountFormatted = amount.formatCop()
        val notif = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("Movimiento registrado")
            .setContentText("Gasto de $amountFormatted en $account ($description)")
            .setAutoCancel(true)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notif)
    }
}
