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
import com.example.domain.DateUtils
import com.example.domain.EtbFormatter

data class CashStatusNotification(
    val id: Long,
    val branchName: String,
    val businessDate: String,
    val isBalanced: Boolean,
    val physicalCashMinor: Long,
    val endingBalanceMinor: Long,
    val differenceMinor: Long
)

object CashStatusNotifier {
    const val CHANNEL_ID = "valte_cash_status"
    private const val CHANNEL_NAME = "Daily Cash Status"
    private const val CHANNEL_DESCRIPTION = "Shows your cash balance status after saving to history."
    private const val NOTIFICATION_ID = 2001

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = CHANNEL_DESCRIPTION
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

    fun postCashStatusNotification(
        context: Context,
        payload: CashStatusNotification
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val displayDate = DateUtils.formatDisplayDate(payload.businessDate)
        val endingFormatted = EtbFormatter.format(payload.endingBalanceMinor)
        val physicalFormatted = EtbFormatter.format(payload.physicalCashMinor)
        val diffFormatted = EtbFormatter.formatSigned(payload.differenceMinor, includeCurrency = true)

        val title = if (payload.isBalanced) {
            "Cash Balanced · $displayDate"
        } else {
            "Cash Unbalanced · $displayDate"
        }

        val body = if (payload.isBalanced) {
            "Saved to history (${payload.branchName}). Ending $endingFormatted matches physical cash."
        } else {
            "Saved to history (${payload.branchName}). Ending $endingFormatted · Physical $physicalFormatted · Diff $diffFormatted"
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val accentColor = if (payload.isBalanced) 0xFF0F9F7C.toInt() else 0xFFD93843.toInt()

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_cash)
            .setColor(accentColor)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
