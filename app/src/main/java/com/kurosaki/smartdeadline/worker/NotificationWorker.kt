package com.kurosaki.smartdeadline.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.kurosaki.smartdeadline.DeadlineApplication
import com.kurosaki.smartdeadline.data.Deadline
import java.text.SimpleDateFormat
import java.util.Locale

class NotificationWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val database = (applicationContext as DeadlineApplication).database
            val pendingDeadlines = database.deadlineDao().getPendingDeadlinesList()
            
            checkDeadlinesAndNotify(pendingDeadlines)
            
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun checkDeadlinesAndNotify(deadlines: List<Deadline>) {
        val dateFormat = SimpleDateFormat("MM/dd/yyyy", Locale.getDefault())
        val now = System.currentTimeMillis()
        val oneDayMillis = 24 * 60 * 60 * 1000L

        deadlines.forEach { deadline ->
            if (deadline.dueDate.isNotBlank()) {
                try {
                    val date = dateFormat.parse(deadline.dueDate)
                    if (date != null) {
                        val diff = date.time - now
                        
                        // If it's due within the next 24 hours
                        if (diff in 0..oneDayMillis) {
                            sendNotification(deadline.id, "Deadline Approaching!", "Your task '${deadline.title}' is due soon.")
                        } else if (diff < 0 && diff > -oneDayMillis) {
                            // Up to 1 day late, still remind them
                            sendNotification(deadline.id, "Past Due!", "Your task '${deadline.title}' was due recently. Have you finished it?")
                        }
                    }
                } catch (e: Exception) {
                    // Fallback for non-standard dates e.g. "Tomorrow" - we just remind if not completed
                    // But in our parser, "Tomorrow" generates a real date string.
                    // If it's some other unparseable string, we could send a generic reminder,
                    // but it's safer to not spam unless requested.
                }
            }
        }
    }

    private fun sendNotification(id: Int, title: String, message: String) {
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Create channel for Android O and above
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "SmartDeadline Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminders for approaching deadlines"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val builder = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        notificationManager.notify(id, builder.build())
    }

    companion object {
        const val CHANNEL_ID = "deadline_reminders"
    }
}
