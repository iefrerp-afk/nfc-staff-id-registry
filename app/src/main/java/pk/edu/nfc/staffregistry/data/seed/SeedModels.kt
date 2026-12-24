package pk.edu.nfc.staffregistry.data.seed

import kotlinx.serialization.Serializable

@Serializable
data class SeedRegistryPayload(
    val schemaVersion: Int = 1,
    val sourceWorkbook: String = "Complete_Master_Staff_Enrollment_Registry.xlsx",
    val staffMaster: List<SeedStaffMaster> = emptyList(),
    val historicalIds: List<SeedHistoricalId> = emptyList(),
    val newEnrollments: List<SeedNewEnrollment> = emptyList(),
    val blockedConflicts: List<SeedBlockedConflict> = emptyList(),
    val missingIds: List<SeedMissingId> = emptyList()
)

@Serializable
data class SeedStaffMaster(
    val srNo: Int,
    val personalNo: Int,
    val staffName: String,
    val designation: String,
    val department: String,
    val rosterTier: String,
    val onAf4c: String,
    val onCkpg: String,
    val onJym: String,
    val machineSyncStatus: String,
    val notes: String = ""
)

@Serializable
data class SeedHistoricalId(
    val personalNo: Int,
    val recommendedCleanName: String,
    val department: String,
    val designation: String,
    val registryStatus: String,
    val af4cName: String,
    val ckpgName: String,
    val jymName: String,
    val octNovPdfName: String = "",
    val octNovDays: Int = 0,
    val adminRole: String = "User",
    val guidance: String = ""
)

@Serializable
data class SeedNewEnrollment(
    val personalNo: Int,
    val fullStaffName: String = "",
    val designation: String = "",
    val department: String = "",
    val joiningDate: String = "",
    val onAf4c: String = "Pending",
    val onCkpg: String = "Pending",
    val onJym: String = "Pending",
    val addedToMaster: Boolean = false,
    val machineDisplayName: String = "",
    val overallSyncStatus: String = "Reserved Slot",
    val remarks: String = ""
)

@Serializable
data class SeedBlockedConflict(
    val id: Int,
    val category: String,
    val currentNameOnAf4c: String,
    val correctOfficialId: Int? = null,
    val officialStaffName: String,
    val department: String,
    val ruleAction: String,
    val isResolved: Boolean = false,
    val resolvedAt: Long? = null
)

@Serializable
data class SeedMissingId(
    val officialId: Int,
    val staffName: String,
    val department: String,
    val designation: String,
    val onAf4c: String,
    val onCkpg: String,
    val onJym: String,
    val machineLabelSuggestion: String = ""
)
