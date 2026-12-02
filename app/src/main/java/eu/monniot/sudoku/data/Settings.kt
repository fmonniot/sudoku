package eu.monniot.sudoku.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode(val label: String) { System("Follow system"), Light("Light"), Dark("Dark") }

/** Every assist is on by default and can be switched off; haptics start off. */
data class Settings(
    val highlightPeers: Boolean = true,
    val highlightSameDigits: Boolean = true,
    val showMistakes: Boolean = true,
    val mistakeLimit: Boolean = true,
    val hints: Boolean = true,
    val autoRemoveNotes: Boolean = true,
    val showTimer: Boolean = true,
    val showDigitsLeft: Boolean = true,
    val haptics: Boolean = false,
    val theme: ThemeMode = ThemeMode.System,
) {
    /** The 3-mistake limit only applies while mistakes are shown. */
    val mistakeLimitActive: Boolean get() = showMistakes && mistakeLimit
}

/** The on/off settings, in the order the Settings list shows them. */
enum class Toggle(val label: String, val key: Preferences.Key<Boolean>, val default: Boolean) {
    HighlightPeers("Highlight row, column and box", booleanPreferencesKey("highlight_peers"), true),
    HighlightSameDigits("Highlight matching digits", booleanPreferencesKey("highlight_same"), true),
    ShowMistakes("Show mistakes as you play", booleanPreferencesKey("show_mistakes"), true),
    MistakeLimit("End game after 3 mistakes", booleanPreferencesKey("mistake_limit"), true),
    Hints("Allow hints (3 per game)", booleanPreferencesKey("hints"), true),
    AutoRemoveNotes("Remove notes automatically", booleanPreferencesKey("auto_notes"), true),
    ShowTimer("Show timer", booleanPreferencesKey("show_timer"), true),
    ShowDigitsLeft("Show digits left on keypad", booleanPreferencesKey("digits_left"), true),
    Haptics("Haptic feedback", booleanPreferencesKey("haptics"), false);

    fun valueIn(s: Settings): Boolean = when (this) {
        HighlightPeers -> s.highlightPeers
        HighlightSameDigits -> s.highlightSameDigits
        ShowMistakes -> s.showMistakes
        MistakeLimit -> s.mistakeLimit
        Hints -> s.hints
        AutoRemoveNotes -> s.autoRemoveNotes
        ShowTimer -> s.showTimer
        ShowDigitsLeft -> s.showDigitsLeft
        Haptics -> s.haptics
    }

    /** Whether the switch can be changed given the other settings. */
    fun enabledIn(s: Settings): Boolean = this != MistakeLimit || s.showMistakes
}

private val Context.settingsStore by preferencesDataStore(name = "settings")
private val THEME_KEY = stringPreferencesKey("theme")

class SettingsRepository(private val context: Context) {
    val settings: Flow<Settings> = context.settingsStore.data.map { p ->
        fun Toggle.get() = p[key] ?: default
        Settings(
            highlightPeers = Toggle.HighlightPeers.get(),
            highlightSameDigits = Toggle.HighlightSameDigits.get(),
            showMistakes = Toggle.ShowMistakes.get(),
            mistakeLimit = Toggle.MistakeLimit.get(),
            hints = Toggle.Hints.get(),
            autoRemoveNotes = Toggle.AutoRemoveNotes.get(),
            showTimer = Toggle.ShowTimer.get(),
            showDigitsLeft = Toggle.ShowDigitsLeft.get(),
            haptics = Toggle.Haptics.get(),
            theme = p[THEME_KEY]?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
                ?: ThemeMode.System,
        )
    }

    suspend fun set(toggle: Toggle, value: Boolean) {
        context.settingsStore.edit { it[toggle.key] = value }
    }

    suspend fun setTheme(mode: ThemeMode) {
        context.settingsStore.edit { it[THEME_KEY] = mode.name }
    }
}
