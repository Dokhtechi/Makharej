package com.example.utils

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.ui.components.InstallmentItem
import org.json.JSONArray
import java.util.Calendar
import java.util.UUID

class LoanReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runCatching {
            val loanId = intent.getStringExtra("loan_id").orEmpty()
            val title = intent.getStringExtra("loan_title") ?: "یادآوری قسط وام"
            val bank = intent.getStringExtra("loan_bank") ?: ""
            val amount = intent.getLongExtra("loan_amount", 0L)

            val savedLoan = if (loanId.isNotBlank()) {
                LoanNotificationHelper.findSavedLoanById(context, loanId)
            } else null

            // If loan was deleted or already fully paid, cancel future reminders and skip notifying
            if (loanId.isNotBlank() && savedLoan == null) {
                LoanNotificationHelper.cancelLoanReminder(context, loanId)
                return
            }
            if (savedLoan != null && (!savedLoan.isNotificationEnabled || savedLoan.paidInstallments >= savedLoan.totalInstallments)) {
                LoanNotificationHelper.cancelLoanReminder(context, savedLoan.id)
                return
            }

            val effectiveTitle = savedLoan?.title ?: title
            val effectiveBank = savedLoan?.bankOrLender ?: bank
            val effectiveAmount = savedLoan?.monthlyAmount ?: amount
            val formattedAmount = if (effectiveAmount > 0L) {
                " به مبلغ ${PersianDateHelper.toPersianDigits(PersianDateHelper.formatCurrency(effectiveAmount))}"
            } else ""
            val bankText = if (effectiveBank.isNotBlank()) " ($effectiveBank)" else ""

            val content = "سررسید قسط «$effectiveTitle»$bankText$formattedAmount فرارسیده است. جهت ثبت یا پیگیری وارد برنامه شوید."
            LoanNotificationHelper.showLoanNotification(
                context = context,
                title = "سررسید قسط: $effectiveTitle",
                message = content,
                notificationId = LoanNotificationHelper.notificationIdForLoan(loanId.ifBlank { effectiveTitle })
            )

            // Automatically schedule next Shamsi month's reminder
            if (savedLoan != null) {
                LoanNotificationHelper.scheduleLoanReminder(
                    context = context,
                    item = savedLoan,
                    nowMs = System.currentTimeMillis() + 60_000L
                )
            }
        }
    }
}

object LoanNotificationHelper {

    const val CHANNEL_ID = "loan_installments_reminders"
    const val CHANNEL_NAME = "یادآوری اقساط و وام‌ها"
    private const val PREFS_NAME = "installment_reminders_prefs"
    private const val KEY_LIST = "saved_installments_list"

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

    internal fun requestCodeForLoan(itemId: String): Int =
        91000 + (itemId.hashCode() and 0x1FFF)

    internal fun notificationIdForLoan(itemId: String): Int =
        93000 + (itemId.hashCode() and 0x1FFF)

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "اعلان‌ها و یادآوری سررسید پرداخت اقساط و وام‌های بانکی"
                    enableVibration(true)
                }
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                manager?.createNotificationChannel(channel)
            }
        }
    }

    fun showLoanNotification(
        context: Context,
        title: String,
        message: String,
        notificationId: Int = (93000 + (System.currentTimeMillis() % 1000L).toInt())
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        createNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return false
            manager.notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun showTestNotification(context: Context, loanTitle: String, amount: Long): Boolean {
        val amountText = if (amount > 0L) {
            PersianDateHelper.toPersianDigits(PersianDateHelper.formatCurrency(amount))
        } else {
            "مبلغ تعیین‌شده"
        }
        return showLoanNotification(
            context = context,
            title = "تست اعلان: سررسید قسط $loanTitle",
            message = "اعلان یادآوری فعال است. قسط بعدی به مبلغ $amountText در موعد مقرر به شما یادآوری خواهد شد.",
            notificationId = notificationIdForLoan("test_$loanTitle")
        )
    }

    /**
     * Computes the exact next trigger timestamp (in epoch millis) using the Shamsi (Jalali)
     * calendar so due days (1..31) always align with Iranian months and clamp safely on
     * 29/30-day months (e.g., Esfand or Mehr..Bahman) without Gregorian rollover bugs.
     */
    fun computeNextShamsiReminderTriggerMillis(
        dueDayOfMonth: Int,
        reminderOffsetHours: Int,
        nowMs: Long = System.currentTimeMillis()
    ): Long {
        val safeDueDay = dueDayOfMonth.coerceIn(1, 31)
        val safeOffsetHours = reminderOffsetHours.coerceIn(0, 720)
        val today = PersianDateHelper.getShamsiDate(nowMs)

        var targetYear = today.year
        var targetMonth = today.month

        // Check current Shamsi month and up to next 2 Shamsi months until trigger > nowMs
        repeat(3) {
            val daysInMonth = PersianDateHelper.getDaysInMonth(targetYear, targetMonth)
            val clampedDay = safeDueDay.coerceAtMost(daysInMonth)
            val (gy, gm, gd) = PersianDateHelper.jalaliToGregorian(targetYear, targetMonth, clampedDay)

            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, gy)
                set(Calendar.MONTH, gm - 1)
                set(Calendar.DAY_OF_MONTH, gd)
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.HOUR_OF_DAY, -safeOffsetHours)
            }

            if (cal.timeInMillis > nowMs) {
                return cal.timeInMillis
            }

            if (targetMonth < 12) {
                targetMonth++
            } else {
                targetMonth = 1
                targetYear++
            }
        }

        // Fallback safety (should never be reached)
        return nowMs + 24L * 60L * 60L * 1000L
    }

    fun scheduleLoanReminder(
        context: Context,
        item: InstallmentItem,
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (!item.isNotificationEnabled || item.paidInstallments >= item.totalInstallments) {
            cancelLoanReminder(context, item.id)
            return
        }

        createNotificationChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val intent = Intent(context, LoanReminderReceiver::class.java).apply {
            putExtra("loan_title", item.title)
            putExtra("loan_bank", item.bankOrLender)
            putExtra("loan_amount", item.monthlyAmount)
            putExtra("loan_id", item.id)
        }

        val requestCode = requestCodeForLoan(item.id)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val offsetHours = if (item.reminderOffsetHours > 0 || item.reminderDaysBefore == 0) {
            item.reminderOffsetHours
        } else {
            item.reminderDaysBefore * 24
        }

        val triggerAtMillis = computeNextShamsiReminderTriggerMillis(
            dueDayOfMonth = item.dueDayOfMonth,
            reminderOffsetHours = offsetHours,
            nowMs = nowMs
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            // Graceful fallback on restricted alarm states
        } catch (_: Exception) {
            // Graceful fallback
        }
    }

    fun cancelLoanReminder(context: Context, itemId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, LoanReminderReceiver::class.java)
        val requestCode = requestCodeForLoan(itemId)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            runCatching { alarmManager.cancel(pendingIntent) }
            runCatching { pendingIntent.cancel() }
        }
    }

    internal fun findSavedLoanById(context: Context, loanId: String): InstallmentItem? {
        return loadSavedLoans(context).firstOrNull { it.id == loanId }
    }

    fun rescheduleAllActiveLoans(context: Context) {
        val loans = loadSavedLoans(context)
        loans.forEach { loan ->
            if (loan.isNotificationEnabled && loan.paidInstallments < loan.totalInstallments) {
                scheduleLoanReminder(context, loan)
            } else {
                cancelLoanReminder(context, loan.id)
            }
        }
    }

    private fun loadSavedLoans(context: Context): List<InstallmentItem> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_LIST, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            val list = mutableListOf<InstallmentItem>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val legacyDays = obj.optInt("reminderDays", 1)
                val offsetHours = if (obj.has("reminderOffsetHours")) {
                    obj.optInt("reminderOffsetHours", legacyDays * 24)
                } else {
                    legacyDays * 24
                }
                val total = obj.optInt("total", 12).coerceAtLeast(1)
                val paid = obj.optInt("paid", 0).coerceIn(0, total)
                list.add(
                    InstallmentItem(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        title = obj.optString("title", "وام"),
                        bankOrLender = obj.optString("bank", ""),
                        totalLoanAmount = obj.optLong("totalLoan", 0L).coerceAtLeast(0L),
                        monthlyAmount = obj.optLong("amount", 0L).coerceAtLeast(0L),
                        dueDayOfMonth = obj.optInt("dueDay", 25).coerceIn(1, 31),
                        reminderOffsetHours = offsetHours.coerceIn(0, 720),
                        reminderDaysBefore = legacyDays.coerceAtLeast(0),
                        isNotificationEnabled = obj.optBoolean("notifEnabled", true),
                        totalInstallments = total,
                        paidInstallments = paid,
                        note = obj.optString("note", ""),
                        lastRegisteredShamsiMonth = obj.optString("lastRegisteredMonth", "")
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }
}
