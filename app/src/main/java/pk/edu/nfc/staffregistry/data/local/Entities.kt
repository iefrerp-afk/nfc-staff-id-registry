package pk.edu.nfc.staffregistry.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import pk.edu.nfc.staffregistry.data.RegistryConstants

@Entity(
    tableName = "staff_master",
    indices = [
        Index(value = ["department"]),
        Index(value = ["staffName"]),
        Index(value = ["rosterTier"]),
        Index(value = ["machineSyncStatus"]),
        Index(value = ["employmentStatus"])
    ]
)
data class StaffMasterEntity(
    @PrimaryKey val personalNo: Int,
    val srNo: Int,
    val staffName: String,
    val designation: String,
    val department: String,
    val rosterTier: String,
    val onAf4c: String,
    val onCkpg: String,
    val onJym: String,
    val machineSyncStatus: String,
    val notes: String,
    val updatedAt: Long,
    val employmentStatus: String = RegistryConstants.EMP_ACTIVE,
    val exitDate: String = "",
    val biometricsWipedAf4c: Boolean = false,
    val biometricsWipedCkpg: Boolean = false,
    val biometricsWipedJym: Boolean = false,
    val adminRevoked: Boolean = false
)

@Entity(
    tableName = "all_historical_ids",
    indices = [
        Index(value = ["department"]),
        Index(value = ["registryStatus"]),
        Index(value = ["recommendedCleanName"])
    ]
)
data class HistoricalIdEntity(
    @PrimaryKey val personalNo: Int,
    val recommendedCleanName: String,
    val department: String,
    val designation: String,
    val registryStatus: String,
    val af4cName: String,
    val ckpgName: String,
    val jymName: String,
    val octNovPdfName: String,
    val octNovDays: Int,
    val adminRole: String,
    val guidance: String,
    val employmentStatus: String = RegistryConstants.EMP_ACTIVE,
    val exitDate: String = ""
)

@Entity(
    tableName = "new_enrollments",
    indices = [
        Index(value = ["department"]),
        Index(value = ["overallSyncStatus"])
    ]
)
data class NewEnrollmentEntity(
    @PrimaryKey val personalNo: Int,
    val fullStaffName: String,
    val designation: String,
    val department: String,
    val joiningDate: String,
    val onAf4c: String,
    val onCkpg: String,
    val onJym: String,
    val addedToMaster: Boolean,
    val machineDisplayName: String,
    val overallSyncStatus: String,
    val remarks: String,
    val updatedAt: Long
)

@Entity(
    tableName = "blocked_conflicts",
    indices = [
        Index(value = ["category"]),
        Index(value = ["isResolved"]),
        Index(value = ["correctOfficialId"])
    ]
)
data class BlockedConflictEntity(
    @PrimaryKey val id: Int,
    val category: String,
    val currentNameOnAf4c: String,
    val correctOfficialId: Int?,
    val officialStaffName: String,
    val department: String,
    val ruleAction: String,
    val isResolved: Boolean = false,
    val resolvedAt: Long? = null,
    val priority: String = RegistryConstants.PRIORITY_P3,
    val originalOwnerStatus: String = ""
)
