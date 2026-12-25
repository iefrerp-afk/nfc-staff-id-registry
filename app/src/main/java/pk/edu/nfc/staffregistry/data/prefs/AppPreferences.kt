package pk.edu.nfc.staffregistry.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromStored(value: String?): ThemeMode {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SYSTEM
        }
    }
}

private val Context.registryDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nfc_staff_registry_prefs"
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val IS_SEEDED = booleanPreferencesKey("is_seeded")
        val SEED_VERSION = intPreferencesKey("seed_version")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val themeModeFlow: Flow<ThemeMode> = context.registryDataStore.data.map { prefs ->
        ThemeMode.fromStored(prefs[Keys.THEME_MODE])
    }

    val seedVersionFlow: Flow<Int> = context.registryDataStore.data.map { prefs ->
        prefs[Keys.SEED_VERSION] ?: if (prefs[Keys.IS_SEEDED] == true) 1 else 0
    }

    suspend fun isSeeded(): Boolean {
        return context.registryDataStore.data.first()[Keys.IS_SEEDED] ?: false
    }

    suspend fun getSeedVersion(): Int {
        val prefs = context.registryDataStore.data.first()
        return prefs[Keys.SEED_VERSION] ?: if (prefs[Keys.IS_SEEDED] == true) 1 else 0
    }

    suspend fun markSeeded(version: Int) {
        context.registryDataStore.edit { prefs ->
            prefs[Keys.IS_SEEDED] = true
            prefs[Keys.SEED_VERSION] = version
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.registryDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }
}
