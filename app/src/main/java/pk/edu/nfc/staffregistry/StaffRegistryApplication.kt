package pk.edu.nfc.staffregistry

import android.app.Application
import pk.edu.nfc.staffregistry.data.local.StaffRegistryDatabase
import pk.edu.nfc.staffregistry.data.prefs.AppPreferences
import pk.edu.nfc.staffregistry.data.repository.StaffRegistryRepository

class StaffRegistryApplication : Application() {
    val database: StaffRegistryDatabase by lazy { StaffRegistryDatabase.getInstance(this) }
    val preferences: AppPreferences by lazy { AppPreferences(this) }
    val repository: StaffRegistryRepository by lazy {
        StaffRegistryRepository(this, database, preferences)
    }
}
