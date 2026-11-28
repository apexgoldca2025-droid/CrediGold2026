package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.Loan

object NotificationHelper {
    const val EXTRA_OPEN_ADMIN_PANEL = "extra_open_admin_panel"

    private const val BORROWER_CHANNEL_ID = "apexgold_borrower_disbursement"
    private const val BORROWER_CHANNEL_NAME = "Desembolsos de Crédito"
    private const val BORROWER_CHANNEL_DESC = "Confirmación cuando el dinero de tu crédito es desembolsado"

    private const val ADMIN_CHANNEL_ID = "apexgold_admin_requests"
    private const val ADMIN_CHANNEL_NAME = "Solicitudes de Crédito (Administrador)"
    private const val ADMIN_CHANNEL_DESC = "Alertas exclusivas para la cuenta de administrador sobre nuevas solicitudes"

    fun ensureBorrowerChannel(context: Context) {
        createChannel(
            context = context,
            channelId = BORROWER_CHANNEL_ID,
            name = BORROWER_CHANNEL_NAME,
            description = BORROWER_CHANNEL_DESC
        )
    }

    fun ensureAdminChannel(context: Context) {
        createChannel(
            context = context,
            channelId = ADMIN_CHANNEL_ID,
            name = ADMIN_CHANNEL_NAME,
            description = ADMIN_CHANNEL_DESC
        )
    }

    private fun createChannel(
        context: Context,
        channelId: String,
        name: String,
        description: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(channelId) == null) {
                val channel = NotificationChannel(
                    channelId,
                    name,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    this.description = description
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notifyAdminNewLoanRequest(context: Context, loan: Loan) {
        if (!hasNotificationPermission(context)) return
        ensureAdminChannel(context)

        val amountFormatted = FormatUtils.formatBs(loan.principalBs)
        val title = "Nueva solicitud de crédito • $amountFormatted"
        val cuotaWord = if (loan.installmentCount == 1L) "cuota" else "cuotas"
        val body = "${loan.borrowerName} (${loan.borrowerCedula}) solicitó $amountFormatted en ${loan.installmentCount} $cuotaWord. Verifica y confirma el desembolso."

        postNotification(
            context = context,
            channelId = ADMIN_CHANNEL_ID,
            notificationId = ("req_${loan.id}").hashCode(),
            title = title,
            body = body,
            openAdminPanel = true
        )
    }

    fun notifyBorrowerDisbursed(context: Context, loan: Loan) {
        if (!hasNotificationPermission(context)) return
        ensureBorrowerChannel(context)

        val amountFormatted = FormatUtils.formatBs(loan.principalBs)
        val title = "¡Dinero desembolsado exitosamente!"
        val body = "El dinero ($amountFormatted) fue desembolsado a tu cuenta exitosamente. Ya puedes ver tus fechas de pago en CREDIGOLD."

        postNotification(
            context = context,
            channelId = BORROWER_CHANNEL_ID,
            notificationId = ("disb_${loan.id}").hashCode(),
            title = title,
            body = body,
            openAdminPanel = false
        )
    }

    private fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        openAdminPanel: Boolean
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (openAdminPanel) {
                putExtra(EXTRA_OPEN_ADMIN_PANEL, true)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (_: SecurityException) {
            // Permission may have been revoked between check and post
        }
    }
}
