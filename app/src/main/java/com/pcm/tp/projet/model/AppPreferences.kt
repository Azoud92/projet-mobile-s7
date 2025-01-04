package com.pcm.tp.projet.model

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/**
 * Gestion des préférences de l'application
 * @param context Contexte de l'application
 * @property primaryColor Couleur principale de l'application
 * @property secondaryColor Couleur secondaire de l'application
 * @property notificationsEnabled Etat des notifications
 * @constructor Crée un objet de gestion des préférences de l'application
 */
class AppPreferences(context: Context) {

    private val preferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var primaryColor by mutableStateOf(Color(preferences.getInt("primaryColor", Color.LightGray.toArgb())))
    var secondaryColor by mutableStateOf(Color(preferences.getInt("secondaryColor", Color.Black.toArgb())))
    var notificationsEnabled by mutableStateOf(preferences.getBoolean("notificationsEnabled", true))

    /**
     * Met à jour la couleur principale de l'application
     * @param color Nouvelle couleur principale
     */
    fun updatePrimaryColor(color: Color) {
        primaryColor = color
        preferences.edit().putInt("primaryColor", color.toArgb()).apply()
    }

    /**
     * Met à jour la couleur secondaire de l'application
     * @param color Nouvelle couleur secondaire
     */
    fun updateSecondaryColor(color: Color) {
        secondaryColor = color
        preferences.edit().putInt("secondaryColor", color.toArgb()).apply()
    }

    /**
     * Met à jour l'état des notifications
     * @param enabled Nouvel état des notifications
     */
    fun updateNotificationsEnabled(enabled: Boolean) {
        notificationsEnabled = enabled
        preferences.edit().putBoolean("notificationsEnabled", enabled).apply()
    }

}

