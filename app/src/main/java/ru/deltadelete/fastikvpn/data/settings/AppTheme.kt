package ru.deltadelete.fastikvpn.data.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable
import ru.deltadelete.fastikvpn.R

@Serializable
enum class AppTheme(
    val translationKey: Int,
    val icon: ImageVector,
) {
    LIGHT(R.string.light_theme, Icons.Filled.LightMode),
    DYNAMIC_LIGHT(R.string.light_dynamic_theme, Icons.Filled.LightMode),
    DARK(R.string.dark_theme, Icons.Filled.DarkMode),
    DYNAMIC_DARK(R.string.dark_dynamic_theme, Icons.Filled.DarkMode),
    SYSTEM(R.string.system_theme, Icons.Filled.Contrast),
    DYNAMIC_SYSTEM(R.string.system_dynamic_theme, Icons.Filled.Contrast);

    fun toPlain(): AppTheme {
        return when (this) {
            DYNAMIC_LIGHT -> LIGHT
            DYNAMIC_DARK -> DARK
            DYNAMIC_SYSTEM -> SYSTEM
            else -> this
        }
    }

    fun toDynamic(): AppTheme {
        return when (this) {
            LIGHT -> DYNAMIC_LIGHT
            DARK -> DYNAMIC_DARK
            SYSTEM -> DYNAMIC_SYSTEM
            else -> this
        }
    }

    val isDynamic: Boolean
        get() {
            return when (this) {
                DYNAMIC_LIGHT -> true
                DYNAMIC_SYSTEM -> true
                DYNAMIC_DARK -> true
                else -> false
            }
        }
}