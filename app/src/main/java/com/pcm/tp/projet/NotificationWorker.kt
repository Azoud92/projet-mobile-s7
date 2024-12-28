package com.pcm.tp.projet

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters

class NotificationWorker(private val context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {

        val activityType = inputData.getString("activityType") ?: "Activité"
        val animalName = inputData.getString("animalName") ?: "Animal"
        val activityName = inputData.getString("activityName") ?: "Activité"
        val duration = inputData.getLong("duration", 0)
        val globalsNotifsEnabled = inputData.getBoolean("globalsNotifsEnabled", false)

        if (!globalsNotifsEnabled) {
            return Result.success()
        }

        val title = "$activityType - $animalName"
        val message =
            "Votre activité \"$activityName\" de type $activityType concernant $animalName durant $duration minutes est imminente !"

        showNotification(title, message)

        return Result.success()
    }

    private fun showNotification(title: String, message: String) {
        val channelId = "activity_reminder"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channel = NotificationChannel(
            channelId,
            "Rappels d'activité",
            NotificationManager.IMPORTANCE_DEFAULT
        )
        notificationManager.createNotificationChannel(channel)

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(R.drawable.icon)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        notificationManager.notify((System.nanoTime() % Int.MAX_VALUE).toInt(), notification)
    }
}