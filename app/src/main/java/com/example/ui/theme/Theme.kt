package com.example.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemePreference(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("Auto")
}

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(name = "quizly_settings")
private val KEY_THEME_PREFERENCE = stringPreferencesKey("theme_preference")

class ThemePreferencesRepository(private val context: Context) {
    val themePreference: Flow<ThemePreference> = context.themeDataStore.data.map { prefs ->
        when (prefs[KEY_THEME_PREFERENCE]) {
            ThemePreference.LIGHT.name -> ThemePreference.LIGHT
            ThemePreference.SYSTEM.name -> ThemePreference.SYSTEM
            else -> ThemePreference.DARK
        }
    }

    suspend fun setThemePreference(preference: ThemePreference) {
        context.themeDataStore.edit { prefs ->
            prefs[KEY_THEME_PREFERENCE] = preference.name
        }
    }
}

val LocalQuizlyPalette = staticCompositionLocalOf { NeutralDarkPalette }
val LocalQuizlyIsDark = staticCompositionLocalOf { true }

object QuizlyTheme {
    val palette: QuizlyPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalQuizlyPalette.current

    val isDark: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalQuizlyIsDark.current
}

private val QuizlyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun resolveIsDark(preference: ThemePreference): Boolean = when (preference) {
    ThemePreference.DARK -> true
    ThemePreference.LIGHT -> false
    ThemePreference.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun QuizlyTheme(
    role: UserRole? = null,
    isDark: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(role = role, isDark = isDark)
    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.accentInk,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.text,
            secondary = palette.ctaFrom,
            onSecondary = palette.ctaText,
            background = palette.bg,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.bgSecondary,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            outlineVariant = palette.borderStrong,
            error = palette.danger,
            errorContainer = palette.dangerSoft,
            onErrorContainer = palette.danger
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.accentInk,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.text,
            secondary = palette.ctaFrom,
            onSecondary = palette.ctaText,
            background = palette.bg,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.bgSecondary,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            outlineVariant = palette.borderStrong,
            error = palette.danger,
            errorContainer = palette.dangerSoft,
            onErrorContainer = palette.danger
        )
    }

    CompositionLocalProvider(
        LocalQuizlyPalette provides palette,
        LocalQuizlyIsDark provides isDark
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = QuizlyTypography,
            shapes = QuizlyShapes,
            content = content
        )
    }
}
