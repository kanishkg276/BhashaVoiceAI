package com.bhashavoiceai.viewmodel

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bhashavoiceai.domain.model.Language
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore("settings")

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val dataStore = context.dataStore

    private val LANGUAGE_KEY = stringPreferencesKey("selected_language")
    private val AUTO_DETECT_KEY = stringPreferencesKey("auto_detect")

    val selectedLanguage: Flow<Language> = dataStore.data.map { prefs ->
        val code = prefs[LANGUAGE_KEY] ?: Language.ENGLISH.code
        Language.values().firstOrNull { it.code == code } ?: Language.ENGLISH
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Language.ENGLISH)

    val autoDetect: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[AUTO_DETECT_KEY]?.toBoolean() ?: false
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun saveLanguage(language: Language) = viewModelScope.launch {
        dataStore.edit { prefs -> prefs[LANGUAGE_KEY] = language.code }
    }

    fun saveAutoDetect(enabled: Boolean) = viewModelScope.launch {
        dataStore.edit { prefs -> prefs[AUTO_DETECT_KEY] = enabled.toString() }
    }

    suspend fun saveModelDownloaded(language: String, downloaded: Boolean) =
        dataStore.edit { prefs -> prefs["model_${language}_downloaded"] = downloaded.toString() }

    suspend fun isModelDownloaded(language: String): Boolean =
        dataStore.data.map { prefs -> prefs["model_${language}_downloaded"] ?: "false" }
            .first().toBoolean()
}
