package com.pcm.tp.projet.model

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.pcm.tp.projet.R
import java.util.UUID

/**
 * Worker pour les notifications.
 * @param context Contexte de l'application.
 * @param params Paramètres du worker.
 * @constructor Crée le worker.
 */
class NotificationWorker(private val context: Context, params: WorkerParameters) : Worker(context, params) {

    /**
     * Exécute le worker pour afficher une notification.
     * Si la date de fin est dépassée / les notifications globales désactivées, annule le worker.
     */
    override fun doWork(): Result {

        val activityType = inputData.getString("activityType") ?: "Activité"
        val animalName = inputData.getString("animalName") ?: "Animal"
        val activityName = inputData.getString("activityName") ?: "Activité"
        val duration = inputData.getLong("duration", 0)
        val stopDate = inputData.getLong("stopDate", 0)
        val globalsNotifsEnabled = inputData.getBoolean("globalsNotifsEnabled", false)

        if (stopDate != 0L && System.currentTimeMillis() > stopDate) {
            WorkManager.getInstance(context).cancelWorkById(id)
            return Result.success()
        }

        if (!globalsNotifsEnabled) {
            return Result.success()
        }

        val title = "$activityType - $animalName"
        val message =
            "Votre activité \"$activityName\" de type $activityType concernant $animalName durant $duration minutes est imminente !"

        showNotification(title, message)

        return Result.success()
    }

    /**
     * Affiche une notification.
     * @param title Titre de la notification.
     * @param message Message de la notification.
     */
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

/**
 * Annule une tâche WorkManager.
 * @param context Contexte de l'application.
 * @param workManagerId Identifiant de la tâche WorkManager.
 */
fun cancelWorkManagerTask(context: Context, workManagerId: String) {
    val workManager = WorkManager.getInstance(context)
    workManager.cancelWorkById(UUID.fromString(workManagerId))
}