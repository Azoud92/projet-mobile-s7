import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

class AppPreferences(context: Context) {

    private val preferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var primaryColor by mutableStateOf(Color(preferences.getInt("primaryColor", Color.Blue.toArgb())))
    var secondaryColor by mutableStateOf(Color(preferences.getInt("secondaryColor", Color.Gray.toArgb())))
    var notificationsEnabled by mutableStateOf(preferences.getBoolean("notificationsEnabled", true))

    fun updatePrimaryColor(color: Color) {
        primaryColor = color
        preferences.edit().putInt("primaryColor", color.toArgb()).apply()
    }

    fun updateSecondaryColor(color: Color) {
        secondaryColor = color
        preferences.edit().putInt("secondaryColor", color.toArgb()).apply()
    }

    fun updateNotificationsEnabled(enabled: Boolean) {
        notificationsEnabled = enabled
        preferences.edit().putBoolean("notificationsEnabled", enabled).apply()
    }

}

