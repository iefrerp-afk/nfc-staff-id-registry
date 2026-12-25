package pk.edu.nfc.staffregistry.data.export

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import pk.edu.nfc.staffregistry.data.RegistryConstants
import pk.edu.nfc.staffregistry.data.local.BlockedConflictEntity
import pk.edu.nfc.staffregistry.data.local.HistoricalIdEntity
import pk.edu.nfc.staffregistry.data.local.NewEnrollmentEntity
import pk.edu.nfc.staffregistry.data.local.StaffMasterEntity
import pk.edu.nfc.staffregistry.domain.RegistryBusinessRules

@Serializable
data class FullBackupPayload(
    val app: String = "NfcStaffIdRegistry",
    val schemaVersion: Int = 2,
    val exportedAt: Long,
    val staffMaster: List<BackupStaffMaster>,
    val historicalIds: List<BackupHistoricalId>,
    val newEnrollments: List<BackupNewEnrollment>,
    val blockedConflicts: List<BackupBlockedConflict>
)

@Serializable
data class BackupStaffMaster(
    val personalNo: Int,
    val srNo: Int,
    val staffName: String,
    val designation: String,
    val department: String,
    val rosterTier: String,
    val onAf4c: String,
    val onCkpg: String,
    val onJym: String,
    val machineSyncStatus: String,
    val notes: String = "",
    val updatedAt: Long = 0L,
    // v2 fields with safe defaults so v1 JSON backups deserialize seamlessly
    val employmentStatus: String = RegistryConstants.EMP_ACTIVE,
    val exitDate: String = "",
    val biometricsWipedAf4c: Boolean = false,
    val biometricsWipedCkpg: Boolean = false,
    val biometricsWipedJym: Boolean = false,
    val adminRevoked: Boolean = false
)

@Serializable
data class BackupHistoricalId(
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
    val guidance: String = "",
    // v2 fields with safe defaults for v1 JSON backups
    val employmentStatus: String = RegistryConstants.EMP_ACTIVE,
    val exitDate: String = ""
)

@Serializable
data class BackupNewEnrollment(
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
    val remarks: String = "",
    val updatedAt: Long = 0L
)

@Serializable
data class BackupBlockedConflict(
    val id: Int,
    val category: String,
    val currentNameOnAf4c: String,
    val correctOfficialId: Int? = null,
    val officialStaffName: String,
    val department: String,
    val ruleAction: String,
    val isResolved: Boolean = false,
    val resolvedAt: Long? = null,
    // v2 fields with safe defaults for v1 JSON backups
    val priority: String = "",
    val originalOwnerStatus: String = ""
)

data class BackupPreview(
    val payload: FullBackupPayload,
    val sourceSchemaVersion: Int,
    val staffMasterCount: Int,
    val activeStaffCount: Int,
    val departedStaffCount: Int,
    val historicalCount: Int,
    val filledNewHiresCount: Int,
    val totalSlotsCount: Int,
    val conflictsCount: Int,
    val resolvedConflictsCount: Int
)

object BackupJsonCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(
        staffMaster: List<StaffMasterEntity>,
        historicalIds: List<HistoricalIdEntity>,
        newEnrollments: List<NewEnrollmentEntity>,
        blockedConflicts: List<BlockedConflictEntity>,
        exportedAt: Long = System.currentTimeMillis()
    ): String {
        val payload = FullBackupPayload(
            schemaVersion = 2,
            exportedAt = exportedAt,
            staffMaster = staffMaster.map {
                BackupStaffMaster(
                    personalNo = it.personalNo,
                    srNo = it.srNo,
                    staffName = it.staffName,
                    designation = it.designation,
                    department = it.department,
                    rosterTier = it.rosterTier,
                    onAf4c = it.onAf4c,
                    onCkpg = it.onCkpg,
                    onJym = it.onJym,
                    machineSyncStatus = it.machineSyncStatus,
                    notes = it.notes,
                    updatedAt = it.updatedAt,
                    employmentStatus = it.employmentStatus,
                    exitDate = it.exitDate,
                    biometricsWipedAf4c = it.biometricsWipedAf4c,
                    biometricsWipedCkpg = it.biometricsWipedCkpg,
                    biometricsWipedJym = it.biometricsWipedJym,
                    adminRevoked = it.adminRevoked
                )
            },
            historicalIds = historicalIds.map {
                BackupHistoricalId(
                    personalNo = it.personalNo,
                    recommendedCleanName = it.recommendedCleanName,
                    department = it.department,
                    designation = it.designation,
                    registryStatus = it.registryStatus,
                    af4cName = it.af4cName,
                    ckpgName = it.ckpgName,
                    jymName = it.jymName,
                    octNovPdfName = it.octNovPdfName,
                    octNovDays = it.octNovDays,
                    adminRole = it.adminRole,
                    guidance = it.guidance,
                    employmentStatus = it.employmentStatus,
                    exitDate = it.exitDate
                )
            },
            newEnrollments = newEnrollments.map {
                BackupNewEnrollment(
                    personalNo = it.personalNo,
                    fullStaffName = it.fullStaffName,
                    designation = it.designation,
                    department = it.department,
                    joiningDate = it.joiningDate,
                    onAf4c = it.onAf4c,
                    onCkpg = it.onCkpg,
                    onJym = it.onJym,
                    addedToMaster = it.addedToMaster,
                    machineDisplayName = it.machineDisplayName,
                    overallSyncStatus = it.overallSyncStatus,
                    remarks = it.remarks,
                    updatedAt = it.updatedAt
                )
            },
            blockedConflicts = blockedConflicts.map {
                BackupBlockedConflict(
                    id = it.id,
                    category = it.category,
                    currentNameOnAf4c = it.currentNameOnAf4c,
                    correctOfficialId = it.correctOfficialId,
                    officialStaffName = it.officialStaffName,
                    department = it.department,
                    ruleAction = it.ruleAction,
                    isResolved = it.isResolved,
                    resolvedAt = it.resolvedAt,
                    priority = it.priority,
                    originalOwnerStatus = it.originalOwnerStatus
                )
            }
        )
        return json.encodeToString(payload)
    }

    fun decodeAndPreview(rawJson: String): Result<BackupPreview> = runCatching {
        val payload = json.decodeFromString<FullBackupPayload>(rawJson.trim())
        if (payload.app != "NfcStaffIdRegistry") {
            error("Invalid backup file: not an NFC Staff ID Registry JSON backup.")
        }
        val activeCount = payload.staffMaster.count { it.employmentStatus == RegistryConstants.EMP_ACTIVE }
        val departedCount = payload.staffMaster.count { RegistryConstants.isDepartedEmploymentStatus(it.employmentStatus) }
        BackupPreview(
            payload = payload,
            sourceSchemaVersion = payload.schemaVersion,
            staffMasterCount = payload.staffMaster.size,
            activeStaffCount = activeCount,
            departedStaffCount = departedCount,
            historicalCount = payload.historicalIds.size,
            filledNewHiresCount = payload.newEnrollments.count { it.fullStaffName.isNotBlank() },
            totalSlotsCount = payload.newEnrollments.size,
            conflictsCount = payload.blockedConflicts.size,
            resolvedConflictsCount = payload.blockedConflicts.count { it.isResolved }
        )
    }

    fun toEntities(payload: FullBackupPayload, nowMs: Long = System.currentTimeMillis()): QuadEntities {
        return QuadEntities(
            staffMaster = payload.staffMaster.map {
                StaffMasterEntity(
                    personalNo = it.personalNo,
                    srNo = it.srNo,
                    staffName = it.staffName,
                    designation = it.designation,
                    department = it.department,
                    rosterTier = it.rosterTier,
                    onAf4c = it.onAf4c,
                    onCkpg = it.onCkpg,
                    onJym = it.onJym,
                    machineSyncStatus = it.machineSyncStatus,
                    notes = it.notes,
                    updatedAt = if (it.updatedAt > 0L) it.updatedAt else nowMs,
                    employmentStatus = it.employmentStatus.ifBlank { RegistryConstants.EMP_ACTIVE },
                    exitDate = it.exitDate,
                    biometricsWipedAf4c = it.biometricsWipedAf4c,
                    biometricsWipedCkpg = it.biometricsWipedCkpg,
                    biometricsWipedJym = it.biometricsWipedJym,
                    adminRevoked = it.adminRevoked
                )
            },
            historicalIds = payload.historicalIds.map {
                HistoricalIdEntity(
                    personalNo = it.personalNo,
                    recommendedCleanName = it.recommendedCleanName,
                    department = it.department,
                    designation = it.designation,
                    registryStatus = it.registryStatus,
                    af4cName = it.af4cName,
                    ckpgName = it.ckpgName,
                    jymName = it.jymName,
                    octNovPdfName = it.octNovPdfName,
                    octNovDays = it.octNovDays,
                    adminRole = it.adminRole,
                    guidance = it.guidance,
                    employmentStatus = it.employmentStatus.ifBlank { RegistryConstants.EMP_ACTIVE },
                    exitDate = it.exitDate
                )
            },
            newEnrollments = payload.newEnrollments.map {
                NewEnrollmentEntity(
                    personalNo = it.personalNo,
                    fullStaffName = it.fullStaffName,
                    designation = it.designation,
                    department = it.department,
                    joiningDate = it.joiningDate,
                    onAf4c = it.onAf4c,
                    onCkpg = it.onCkpg,
                    onJym = it.onJym,
                    addedToMaster = it.addedToMaster,
                    machineDisplayName = it.machineDisplayName,
                    overallSyncStatus = it.overallSyncStatus,
                    remarks = it.remarks,
                    updatedAt = if (it.updatedAt > 0L) it.updatedAt else nowMs
                )
            },
            blockedConflicts = payload.blockedConflicts.map {
                BlockedConflictEntity(
                    id = it.id,
                    category = it.category,
                    currentNameOnAf4c = it.currentNameOnAf4c,
                    correctOfficialId = it.correctOfficialId,
                    officialStaffName = it.officialStaffName,
                    department = it.department,
                    ruleAction = it.ruleAction,
                    isResolved = it.isResolved,
                    resolvedAt = it.resolvedAt,
                    priority = it.priority.ifBlank { RegistryBusinessRules.inferConflictPriority(it.id) },
                    originalOwnerStatus = it.originalOwnerStatus.ifBlank { RegistryBusinessRules.inferOriginalOwnerStatus(it.id) }
                )
            }
        )
    }
}

data class QuadEntities(
    val staffMaster: List<StaffMasterEntity>,
    val historicalIds: List<HistoricalIdEntity>,
    val newEnrollments: List<NewEnrollmentEntity>,
    val blockedConflicts: List<BlockedConflictEntity>
)
