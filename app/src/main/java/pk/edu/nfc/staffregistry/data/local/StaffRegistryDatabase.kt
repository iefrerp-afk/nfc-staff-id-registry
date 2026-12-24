package pk.edu.nfc.staffregistry.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        StaffMasterEntity::class,
        HistoricalIdEntity::class,
        NewEnrollmentEntity::class,
        BlockedConflictEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class StaffRegistryDatabase : RoomDatabase() {
    abstract fun staffMasterDao(): StaffMasterDao
    abstract fun historicalIdDao(): HistoricalIdDao
    abstract fun newEnrollmentDao(): NewEnrollmentDao
    abstract fun blockedConflictDao(): BlockedConflictDao

    companion object {
        const val DB_NAME = "nfc_staff_registry.db"

        @Volatile
        private var INSTANCE: StaffRegistryDatabase? = null

        fun getInstance(context: Context): StaffRegistryDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    StaffRegistryDatabase::class.java,
                    DB_NAME
                )
                    .setJournalMode(JournalMode.TRUNCATE)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
