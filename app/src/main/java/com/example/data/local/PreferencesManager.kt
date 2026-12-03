package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.HomeSection
import com.example.domain.model.LibraryViewMode
import com.example.domain.model.QuickSaveMode
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mono_save_prefs")

data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val quickSaveMode: QuickSaveMode = QuickSaveMode.COLLECTION_PICKER,
    val defaultViewMode: LibraryViewMode = LibraryViewMode.GRID,
    val ocrEnabled: Boolean = true,
    val autoCategorizeEnabled: Boolean = true,
    val viewingHistoryEnabled: Boolean = true,
    val scheduledScanEnabled: Boolean = false,
    val linkedFolderUris: Set<String> = emptySet(),
    val visibleHomeSections: Set<String> = HomeSection.entries.map { it.key }.toSet(),
    val appLockEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val autoLockSeconds: Int = 60,
    val pinHash: String? = null,
    val pinSalt: String? = null,
    val hasCompletedOnboarding: Boolean = false,
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val QUICK_SAVE_MODE = stringPreferencesKey("quick_save_mode")
        val DEFAULT_VIEW_MODE = stringPreferencesKey("default_view_mode")
        val OCR_ENABLED = booleanPreferencesKey("ocr_enabled")
        val AUTO_CATEGORIZE_ENABLED = booleanPreferencesKey("auto_categorize_enabled")
        val VIEWING_HISTORY_ENABLED = booleanPreferencesKey("viewing_history_enabled")
        val SCHEDULED_SCAN_ENABLED = booleanPreferencesKey("scheduled_scan_enabled")
        val LINKED_FOLDER_URIS = stringSetPreferencesKey("linked_folder_uris")
        val VISIBLE_HOME_SECTIONS = stringSetPreferencesKey("visible_home_sections")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val AUTO_LOCK_SECONDS = intPreferencesKey("auto_lock_seconds")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val LAST_BACKGROUNDED_AT = longPreferencesKey("last_backgrounded_at")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val defaultSections = HomeSection.entries.map { it.key }.toSet()
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { AppThemeMode.valueOf(it) }.getOrNull()
            } ?: AppThemeMode.DARK,
            quickSaveMode = prefs[Keys.QUICK_SAVE_MODE]?.let {
                runCatching { QuickSaveMode.valueOf(it) }.getOrNull()
            } ?: QuickSaveMode.COLLECTION_PICKER,
            defaultViewMode = prefs[Keys.DEFAULT_VIEW_MODE]?.let {
                runCatching { LibraryViewMode.valueOf(it) }.getOrNull()
            } ?: LibraryViewMode.GRID,
            ocrEnabled = prefs[Keys.OCR_ENABLED] ?: true,
            autoCategorizeEnabled = prefs[Keys.AUTO_CATEGORIZE_ENABLED] ?: true,
            viewingHistoryEnabled = prefs[Keys.VIEWING_HISTORY_ENABLED] ?: true,
            scheduledScanEnabled = prefs[Keys.SCHEDULED_SCAN_ENABLED] ?: false,
            linkedFolderUris = prefs[Keys.LINKED_FOLDER_URIS] ?: emptySet(),
            visibleHomeSections = prefs[Keys.VISIBLE_HOME_SECTIONS] ?: defaultSections,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            autoLockSeconds = prefs[Keys.AUTO_LOCK_SECONDS] ?: 60,
            pinHash = prefs[Keys.PIN_HASH],
            pinSalt = prefs[Keys.PIN_SALT],
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setQuickSaveMode(mode: QuickSaveMode) {
        context.dataStore.edit { it[Keys.QUICK_SAVE_MODE] = mode.name }
    }

    suspend fun setDefaultViewMode(mode: LibraryViewMode) {
        context.dataStore.edit { it[Keys.DEFAULT_VIEW_MODE] = mode.name }
    }

    suspend fun setOcrEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.OCR_ENABLED] = enabled }
    }

    suspend fun setAutoCategorizeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_CATEGORIZE_ENABLED] = enabled }
    }

    suspend fun setViewingHistoryEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VIEWING_HISTORY_ENABLED] = enabled }
    }

    suspend fun setScheduledScanEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SCHEDULED_SCAN_ENABLED] = enabled }
    }

    suspend fun addLinkedFolderUri(uri: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.LINKED_FOLDER_URIS] ?: emptySet()
            prefs[Keys.LINKED_FOLDER_URIS] = current + uri
        }
    }

    suspend fun removeLinkedFolderUri(uri: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.LINKED_FOLDER_URIS] ?: emptySet()
            prefs[Keys.LINKED_FOLDER_URIS] = current - uri
        }
    }

    suspend fun toggleHomeSection(sectionKey: String) {
        context.dataStore.edit { prefs ->
            val defaultSections = HomeSection.entries.map { it.key }.toSet()
            val current = prefs[Keys.VISIBLE_HOME_SECTIONS] ?: defaultSections
            prefs[Keys.VISIBLE_HOME_SECTIONS] = if (sectionKey in current) {
                current - sectionKey
            } else {
                current + sectionKey
            }
        }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.APP_LOCK_ENABLED] = enabled }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setAutoLockSeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.AUTO_LOCK_SECONDS] = seconds }
    }

    suspend fun savePinCredentials(hash: String, salt: String) {
        context.dataStore.edit {
            it[Keys.PIN_HASH] = hash
            it[Keys.PIN_SALT] = salt
        }
    }

    suspend fun clearPinCredentials() {
        context.dataStore.edit {
            it.remove(Keys.PIN_HASH)
            it.remove(Keys.PIN_SALT)
            it[Keys.APP_LOCK_ENABLED] = false
        }
    }

    suspend fun setHasCompletedOnboarding(done: Boolean) {
        context.dataStore.edit { it[Keys.HAS_COMPLETED_ONBOARDING] = done }
    }
}
