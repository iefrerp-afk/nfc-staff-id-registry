package pk.edu.nfc.staffregistry.data.seed

import android.content.Context
import kotlinx.serialization.json.Json
import pk.edu.nfc.staffregistry.data.local.BlockedConflictEntity
import pk.edu.nfc.staffregistry.data.local.HistoricalIdEntity
import pk.edu.nfc.staffregistry.data.local.NewEnrollmentEntity
import pk.edu.nfc.staffregistry.data.local.StaffMasterEntity

data class ParsedSeedData(
    val seedVersion: Int,
    val staffMaster: List<StaffMasterEntity>,
    val historicalIds: List<HistoricalIdEntity>,
    val newEnrollments: List<NewEnrollmentEntity>,
    val blockedConflicts: List<BlockedConflictEntity>
)

object SeedLoader {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun parseRawJson(raw: String, nowMs: Long = System.currentTimeMillis()): ParsedSeedData {
        val payload = json.decodeFromString<SeedRegistryPayload>(raw)
        return ParsedSeedData(
            seedVersion = payload.seedVersion,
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
                    updatedAt = nowMs,
                    employmentStatus = it.employmentStatus,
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
                    employmentStatus = it.employmentStatus,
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
                    updatedAt = nowMs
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
                    priority = it.priority,
                    originalOwnerStatus = it.originalOwnerStatus
                )
            }
        )
    }

    fun loadFromAssets(context: Context, nowMs: Long = System.currentTimeMillis()): ParsedSeedData {
        val raw = context.assets.open("seed_registry.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        return parseRawJson(raw, nowMs)
    }
}
