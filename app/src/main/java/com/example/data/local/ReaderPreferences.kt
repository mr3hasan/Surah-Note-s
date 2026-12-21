package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ReaderMode {
    DAY,
    SEPIA,
    NIGHT,
}

private val Context.readerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "adhyay_reader_prefs"
)

class ReaderPreferences(private val context: Context) {
    private val readerModeKey = stringPreferencesKey("reader_mode")

    val readerMode: Flow<ReaderMode> = context.readerDataStore.data.map { prefs ->
        when (prefs[readerModeKey]) {
            ReaderMode.SEPIA.name -> ReaderMode.SEPIA
            ReaderMode.NIGHT.name -> ReaderMode.NIGHT
            else -> ReaderMode.DAY
        }
    }

    suspend fun setReaderMode(mode: ReaderMode) {
        context.readerDataStore.edit { prefs ->
            prefs[readerModeKey] = mode.name
        }
    }
}
