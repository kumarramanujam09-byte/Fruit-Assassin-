package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "fruit_assassin_settings")

enum class GraphicsQuality(val label: String) { LOW("Low"), HIGH("High"), ULTRA("Ultra") }
enum class DifficultyMode(val label: String, val multiplier: Float) {
    NORMAL("Normal", 0.95f),
    HARD("Hard", 1.15f),
    ASSASSIN("Assassin", 1.35f)
}

enum class AppLanguage(val code: String, val displayName: String) {
    EN("en", "English"),
    ES("es", "Español"),
    FR("fr", "Français"),
    HI("hi", "हिन्दी"),
    ZH("zh", "中文"),
    JA("ja", "日本語"),
    KO("ko", "한국어"),
    TA("ta", "தமிழ்"),
    PT("pt", "Português")
}

data class GameSettings(
    val sfxEnabled: Boolean = true,
    val bgmEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.ULTRA,
    val difficultyMode: DifficultyMode = DifficultyMode.NORMAL,
    val language: AppLanguage = AppLanguage.EN
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val SFX = booleanPreferencesKey("sfx_enabled")
        val BGM = booleanPreferencesKey("bgm_enabled")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val GRAPHICS = stringPreferencesKey("graphics_quality")
        val DIFFICULTY = stringPreferencesKey("difficulty_mode")
        val LANGUAGE = stringPreferencesKey("app_language")
    }

    val settingsFlow: Flow<GameSettings> = context.settingsDataStore.data.map { prefs ->
        GameSettings(
            sfxEnabled = prefs[Keys.SFX] ?: true,
            bgmEnabled = prefs[Keys.BGM] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            graphicsQuality = GraphicsQuality.entries.firstOrNull { it.name == prefs[Keys.GRAPHICS] } ?: GraphicsQuality.ULTRA,
            difficultyMode = DifficultyMode.entries.firstOrNull { it.name == prefs[Keys.DIFFICULTY] } ?: DifficultyMode.NORMAL,
            language = AppLanguage.entries.firstOrNull { it.code == prefs[Keys.LANGUAGE] } ?: AppLanguage.EN
        )
    }

    suspend fun setSfx(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SFX] = enabled }
    }

    suspend fun setBgm(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.BGM] = enabled }
    }

    suspend fun setHaptics(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setGraphics(quality: GraphicsQuality) {
        context.settingsDataStore.edit { it[Keys.GRAPHICS] = quality.name }
    }

    suspend fun setDifficulty(mode: DifficultyMode) {
        context.settingsDataStore.edit { it[Keys.DIFFICULTY] = mode.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.settingsDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }
}
