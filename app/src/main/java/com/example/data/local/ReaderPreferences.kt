package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ReaderMode {
    DAY,
    SEPIA,
    NIGHT,
}

enum class ReadingLayout {
    VERTICAL,
    HORIZONTAL,
}

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class AppThemePreset(val labelBn: String, val isDark: Boolean) {
    CLASSIC("ক্লাসিক", false),
    SEPIA("সেপিয়া", false),
    NIGHT("রাত", true),
    WHITE("সাদা", false),
    GREEN("সবুজ", false),
    AMOLED("অ্যামোলেড", true),
    BLUE_NIGHT("নীল রাত", true),
}

enum class AppFontOption(val labelBn: String, val descriptionBn: String) {
    HIND_SILIGURI("হিন্দ সিলিগুড়ি", "হালকা ও সুপাঠ্য"),
    NOTO_SERIF_BENGALI("নোটো সেরিফ বাংলা", "চেনা বইয়ের ধাঁচ"),
    TIRO_BANGLA("তিরো বাংলা", "সাহিত্যের পাতার মতো"),
}

private val Context.readerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "adhyay_reader_prefs"
)

class ReaderPreferences(private val context: Context) {
    private val readerModeKey = stringPreferencesKey("reader_mode")
    private val readingLayoutKey = stringPreferencesKey("reading_layout")
    private val keepScreenOnKey = booleanPreferencesKey("keep_screen_on")
    private val pageTurnSoundKey = booleanPreferencesKey("page_turn_sound_enabled")
    private val appThemeModeKey = stringPreferencesKey("app_theme_mode")
    private val appThemePresetKey = stringPreferencesKey("app_theme_preset")
    private val appFontOptionKey = stringPreferencesKey("app_font_option")
    private val fontSizeSpKey = intPreferencesKey("app_font_size_sp")
    private val dailyGoalMinutesKey = intPreferencesKey("daily_goal_minutes")
    private val reminderEnabledKey = booleanPreferencesKey("reading_reminder_enabled")

    val readerMode: Flow<ReaderMode> = context.readerDataStore.data.map { prefs ->
        when (prefs[readerModeKey]) {
            ReaderMode.SEPIA.name -> ReaderMode.SEPIA
            ReaderMode.NIGHT.name -> ReaderMode.NIGHT
            else -> ReaderMode.DAY
        }
    }

    val readingLayout: Flow<ReadingLayout> = context.readerDataStore.data.map { prefs ->
        when (prefs[readingLayoutKey]) {
            ReadingLayout.HORIZONTAL.name -> ReadingLayout.HORIZONTAL
            else -> ReadingLayout.VERTICAL
        }
    }

    val keepScreenOn: Flow<Boolean> = context.readerDataStore.data.map { prefs ->
        prefs[keepScreenOnKey] ?: true
    }

    val pageTurnSoundEnabled: Flow<Boolean> = context.readerDataStore.data.map { prefs ->
        prefs[pageTurnSoundKey] ?: true
    }

    val appThemeMode: Flow<AppThemeMode> = context.readerDataStore.data.map { prefs ->
        when (prefs[appThemeModeKey]) {
            AppThemeMode.LIGHT.name -> AppThemeMode.LIGHT
            AppThemeMode.DARK.name -> AppThemeMode.DARK
            else -> AppThemeMode.SYSTEM
        }
    }

    val appThemePreset: Flow<AppThemePreset> = context.readerDataStore.data.map { prefs ->
        val stored = prefs[appThemePresetKey]
        AppThemePreset.entries.find { it.name == stored } ?: AppThemePreset.CLASSIC
    }

    val appFontOption: Flow<AppFontOption> = context.readerDataStore.data.map { prefs ->
        val stored = prefs[appFontOptionKey]
        AppFontOption.entries.find { it.name == stored } ?: AppFontOption.HIND_SILIGURI
    }

    val fontSizeSp: Flow<Int> = context.readerDataStore.data.map { prefs ->
        (prefs[fontSizeSpKey] ?: 18).coerceIn(13, 24)
    }

    val dailyGoalMinutes: Flow<Int> = context.readerDataStore.data.map { prefs ->
        (prefs[dailyGoalMinutesKey] ?: 10).coerceIn(1, 240)
    }

    val reminderEnabled: Flow<Boolean> = context.readerDataStore.data.map { prefs ->
        prefs[reminderEnabledKey] ?: false
    }

    suspend fun setReaderMode(mode: ReaderMode) {
        context.readerDataStore.edit { it[readerModeKey] = mode.name }
    }

    suspend fun setReadingLayout(layout: ReadingLayout) {
        context.readerDataStore.edit { it[readingLayoutKey] = layout.name }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.readerDataStore.edit { it[keepScreenOnKey] = enabled }
    }

    suspend fun setPageTurnSoundEnabled(enabled: Boolean) {
        context.readerDataStore.edit { it[pageTurnSoundKey] = enabled }
    }

    suspend fun setAppThemeMode(mode: AppThemeMode) {
        context.readerDataStore.edit { it[appThemeModeKey] = mode.name }
    }

    suspend fun applyAppearance(
        preset: AppThemePreset,
        font: AppFontOption,
        fontSizeSp: Int,
    ) {
        context.readerDataStore.edit { prefs ->
            prefs[appThemePresetKey] = preset.name
            prefs[appFontOptionKey] = font.name
            prefs[fontSizeSpKey] = fontSizeSp.coerceIn(13, 24)
            prefs[appThemeModeKey] = if (preset.isDark) AppThemeMode.DARK.name else AppThemeMode.LIGHT.name
        }
    }

    suspend fun setDailyGoalMinutes(minutes: Int) {
        context.readerDataStore.edit { it[dailyGoalMinutesKey] = minutes.coerceIn(1, 240) }
    }

    suspend fun setReminderEnabled(enabled: Boolean) {
        context.readerDataStore.edit { it[reminderEnabledKey] = enabled }
    }
}
