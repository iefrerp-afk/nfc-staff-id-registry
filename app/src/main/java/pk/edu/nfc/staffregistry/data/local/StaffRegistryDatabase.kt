package pk.edu.nfc.staffregistry.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        StaffMasterEntity::class,
        HistoricalIdEntity::class,
        NewEnrollmentEntity::class,
        BlockedConflictEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class StaffRegistryDatabase : RoomDatabase() {
    abstract fun staffMasterDao(): StaffMasterDao
    abstract fun historicalIdDao(): HistoricalIdDao
    abstract fun newEnrollmentDao(): NewEnrollmentDao
    abstract fun blockedConflictDao(): BlockedConflictDao

    companion object {
        const val DB_NAME = "nfc_staff_registry.db"

        /**
         * Non-destructive v1 -> v2 migration preserving all user edits, 525+ hires,
         * terminal ticks, and conflict resolutions.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. staff_master additions + index on employmentStatus
                db.execSQL("ALTER TABLE staff_master ADD COLUMN employmentStatus TEXT NOT NULL DEFAULT 'Active'")
                db.execSQL("ALTER TABLE staff_master ADD COLUMN exitDate TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE staff_master ADD COLUMN biometricsWipedAf4c INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE staff_master ADD COLUMN biometricsWipedCkpg INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE staff_master ADD COLUMN biometricsWipedJym INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE staff_master ADD COLUMN adminRevoked INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_staff_master_employmentStatus` ON `staff_master` (`employmentStatus`)")

                // 2. all_historical_ids additions
                db.execSQL("ALTER TABLE all_historical_ids ADD COLUMN employmentStatus TEXT NOT NULL DEFAULT 'Active'")
                db.execSQL("ALTER TABLE all_historical_ids ADD COLUMN exitDate TEXT NOT NULL DEFAULT ''")

                // 3. blocked_conflicts additions
                db.execSQL("ALTER TABLE blocked_conflicts ADD COLUMN priority TEXT NOT NULL DEFAULT 'P3 — Vacated Slot Reused'")
                db.execSQL("ALTER TABLE blocked_conflicts ADD COLUMN originalOwnerStatus TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile
        private var INSTANCE: StaffRegistryDatabase? = null

        fun getInstance(context: Context): StaffRegistryDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    StaffRegistryDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .setJournalMode(JournalMode.TRUNCATE)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
