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
    var fontSize by mutableStateOf(preferences.getFloat("fontSize", 16f))

    fun updatePrimaryColor(color: Color) {
        primaryColor = color
        preferences.edit().putInt("primaryColor", color.toArgb()).apply()
    }

    fun updateSecondaryColor(color: Color) {
        secondaryColor = color
        preferences.edit().putInt("secondaryColor", color.toArgb()).apply()
    }

    fun updateFontSize(size: Float) {
        fontSize = size
        preferences.edit().putFloat("fontSize", size).apply()
    }
}

