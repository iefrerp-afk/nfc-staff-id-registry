package pk.edu.nfc.staffregistry.data.repository

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import pk.edu.nfc.staffregistry.data.RegistryConstants
import pk.edu.nfc.staffregistry.data.export.BackupJsonCodec
import pk.edu.nfc.staffregistry.data.export.BackupPreview
import pk.edu.nfc.staffregistry.data.export.ImportedStaffRow
import pk.edu.nfc.staffregistry.data.local.BlockedConflictEntity
import pk.edu.nfc.staffregistry.data.local.HistoricalIdEntity
import pk.edu.nfc.staffregistry.data.local.NewEnrollmentEntity
import pk.edu.nfc.staffregistry.data.local.StaffMasterEntity
import pk.edu.nfc.staffregistry.data.local.StaffRegistryDatabase
import pk.edu.nfc.staffregistry.data.prefs.AppPreferences
import pk.edu.nfc.staffregistry.data.prefs.ThemeMode
import pk.edu.nfc.staffregistry.data.seed.SeedLoader
import pk.edu.nfc.staffregistry.domain.RegistryBusinessRules
import pk.edu.nfc.staffregistry.sync.RemoteStaffItem

data class SeedSyncSummary(
    val updatedStaff: Int,
    val updatedHistorical: Int,
    val updatedConflicts: Int,
    val addedMissingSlots: Int
)

class StaffRegistryRepository(
    private val context: Context,
    private val db: StaffRegistryDatabase,
    private val prefs: AppPreferences
) {
    private val staffDao = db.staffMasterDao()
    private val histDao = db.historicalIdDao()
    private val newDao = db.newEnrollmentDao()
    private val conflictDao = db.blockedConflictDao()

    val staffMasterFlow: Flow<List<StaffMasterEntity>> = staffDao.observeAll()
    val historicalIdsFlow: Flow<List<HistoricalIdEntity>> = histDao.observeAll()
    val newEnrollmentsFlow: Flow<List<NewEnrollmentEntity>> = newDao.observeAll()
    val blockedConflictsFlow: Flow<List<BlockedConflictEntity>> = conflictDao.observeAll()
    val themeModeFlow: Flow<ThemeMode> = prefs.themeModeFlow
    val seedVersionFlow: Flow<Int> = prefs.seedVersionFlow

    fun observeStaffById(personalNo: Int): Flow<StaffMasterEntity?> = staffDao.observeById(personalNo)
    fun observeHistoricalById(personalNo: Int): Flow<HistoricalIdEntity?> = histDao.observeById(personalNo)
    fun observeRelatedConflicts(personalNo: Int): Flow<List<BlockedConflictEntity>> = conflictDao.observeRelatedTo(personalNo)

    /**
     * Runs once on startup:
     * - Empty DB -> fresh v2.2 seed inside a single transaction.
     * - Existing v1 DB (seedVersion < 2) -> non-destructive merge preserving all user edits & 525+ hires.
     */
    suspend fun ensureSeededOrUpgraded() = withContext(Dispatchers.IO) {
        val count = staffDao.count()
        val currentSeedVer = prefs.getSeedVersion()
        if (count == 0) {
            seedFromAssetsInternal()
        } else if (currentSeedVer < RegistryConstants.CURRENT_SEED_VERSION) {
            syncLatestV22SeedKeepingEdits()
        }
    }

    suspend fun resetToOriginalSeedData() = withContext(Dispatchers.IO) {
        seedFromAssetsInternal()
    }

    private suspend fun seedFromAssetsInternal() {
        val parsed = SeedLoader.loadFromAssets(context)
        db.withTransaction {
            staffDao.deleteAll()
            histDao.deleteAll()
            newDao.deleteAll()
            conflictDao.deleteAll()

            staffDao.insertAll(parsed.staffMaster)
            histDao.insertAll(parsed.historicalIds)
            newDao.insertAll(parsed.newEnrollments)
            conflictDao.insertAll(parsed.blockedConflicts)
        }
        prefs.markSeeded(RegistryConstants.CURRENT_SEED_VERSION)
    }

    /**
     * Non-Destructive Seed Sync (v2.2 Updater):
     * - Updates priority & originalOwnerStatus on blocked_conflicts while preserving user isResolved flags.
     * - Applies confirmed v2.2 updates (ID 179 & ID 316 -> Left, ID 146 -> Active, plus employmentStatus across all_historical_ids)
     *   WITHOUT deleting any 525+ new hires, custom notes, terminal toggles, or offboarding checklist ticks.
     */
    suspend fun syncLatestV22SeedKeepingEdits(): SeedSyncSummary = withContext(Dispatchers.IO) {
        val parsed = SeedLoader.loadFromAssets(context)
        val now = System.currentTimeMillis()
        var updStaff = 0
        var updHist = 0
        var updConflicts = 0
        var addedSlots = 0

        db.withTransaction {
            // 1. Merge blocked_conflicts (preserve isResolved & resolvedAt)
            val existingConflicts = conflictDao.getAllOnce().associateBy { it.id }
            parsed.blockedConflicts.forEach { seedConflict ->
                val prev = existingConflicts[seedConflict.id]
                val merged = if (prev != null) {
                    seedConflict.copy(
                        isResolved = prev.isResolved,
                        resolvedAt = prev.resolvedAt
                    )
                } else {
                    seedConflict
                }
                conflictDao.upsert(merged)
                updConflicts++
            }

            // 2. Merge staff_master (apply confirmed v2.2 Left/Active updates; keep user notes, ticks & 525+ hires)
            val existingStaff = staffDao.getAllOnce().associateBy { it.personalNo }
            parsed.staffMaster.forEach { seedRow ->
                val prev = existingStaff[seedRow.personalNo]
                if (prev == null) {
                    staffDao.upsert(seedRow)
                    updStaff++
                } else {
                    val resolvedEmpStatus = when (seedRow.personalNo) {
                        in RegistryConstants.CONFIRMED_V22_LEFT_IDS -> {
                            if (prev.employmentStatus == RegistryConstants.EMP_TERMINATED) prev.employmentStatus else RegistryConstants.EMP_LEFT
                        }
                        in RegistryConstants.CONFIRMED_V22_ACTIVE_IDS -> RegistryConstants.EMP_ACTIVE
                        else -> prev.employmentStatus.ifBlank { seedRow.employmentStatus }
                    }
                    val resolvedNotes = if (prev.notes.isBlank() && seedRow.notes.isNotBlank()) {
                        seedRow.notes
                    } else {
                        prev.notes
                    }
                    val merged = prev.copy(
                        employmentStatus = resolvedEmpStatus,
                        exitDate = prev.exitDate.ifBlank { seedRow.exitDate },
                        notes = resolvedNotes,
                        updatedAt = now
                    )
                    if (merged != prev) {
                        staffDao.upsert(merged)
                        updStaff++
                    }
                }
            }

            // 3. Merge all_historical_ids (apply v2.2 employmentStatus & guidance; preserve user machine states for active staff)
            val existingHist = histDao.getAllOnce().associateBy { it.personalNo }
            val latestMasterById = staffDao.getAllOnce().associateBy { it.personalNo }
            parsed.historicalIds.forEach { seedHist ->
                val prev = existingHist[seedHist.personalNo]
                val masterRow = latestMasterById[seedHist.personalNo]
                val merged = if (prev == null) {
                    seedHist
                } else {
                    val empStatus = when {
                        masterRow != null && RegistryConstants.isDepartedEmploymentStatus(masterRow.employmentStatus) -> "Left / Inactive"
                        seedHist.personalNo in RegistryConstants.CONFIRMED_V22_ACTIVE_IDS -> RegistryConstants.EMP_ACTIVE
                        else -> seedHist.employmentStatus
                    }
                    prev.copy(
                        employmentStatus = empStatus,
                        exitDate = prev.exitDate.ifBlank { masterRow?.exitDate ?: seedHist.exitDate },
                        registryStatus = if (seedHist.personalNo in RegistryConstants.CONFIRMED_V22_LEFT_IDS) {
                            seedHist.registryStatus
                        } else {
                            prev.registryStatus
                        },
                        guidance = if (seedHist.personalNo in RegistryConstants.CONFIRMED_V22_LEFT_IDS) {
                            seedHist.guidance
                        } else {
                            prev.guidance.ifBlank { seedHist.guidance }
                        }
                    )
                }
                histDao.upsert(merged)
                updHist++
            }

            // 4. Preserve ALL existing 525+ new hires; only insert missing reserved slots
            val existingSlotIds = newDao.getAllOnce().map { it.personalNo }.toSet()
            parsed.newEnrollments.forEach { slot ->
                if (slot.personalNo !in existingSlotIds) {
                    newDao.upsert(slot)
                    addedSlots++
                }
            }
        }

        prefs.markSeeded(RegistryConstants.CURRENT_SEED_VERSION)
        SeedSyncSummary(
            updatedStaff = updStaff,
            updatedHistorical = updHist,
            updatedConflicts = updConflicts,
            addedMissingSlots = addedSlots
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        prefs.setThemeMode(mode)
    }

    suspend fun updateStaffMember(
        updated: StaffMasterEntity,
        clearSpecialStatus: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val recomputed = RegistryBusinessRules.recomputeMachineSyncStatus(
            onAf4c = updated.onAf4c,
            onCkpg = updated.onCkpg,
            onJym = updated.onJym,
            currentStatus = updated.machineSyncStatus,
            clearSpecialStatus = clearSpecialStatus
        )
        val finalStaff = updated.copy(
            staffName = updated.staffName.trim(),
            designation = updated.designation.trim(),
            department = updated.department.trim(),
            employmentStatus = updated.employmentStatus.ifBlank { RegistryConstants.EMP_ACTIVE },
            exitDate = updated.exitDate.trim(),
            notes = updated.notes.trim(),
            machineSyncStatus = recomputed,
            updatedAt = System.currentTimeMillis()
        )
        db.withTransaction {
            staffDao.upsert(finalStaff)
            val existingHist = histDao.getById(finalStaff.personalNo)
            histDao.upsert(RegistryBusinessRules.syncHistoricalWithMaster(existingHist, finalStaff))
        }
    }

    suspend fun offboardStaffMember(
        personalNo: Int,
        newStatus: String,
        exitDate: String
    ) = withContext(Dispatchers.IO) {
        db.withTransaction {
            val current = staffDao.getById(personalNo) ?: return@withTransaction
            val updated = current.copy(
                employmentStatus = newStatus,
                exitDate = exitDate.trim(),
                updatedAt = System.currentTimeMillis()
            )
            staffDao.upsert(updated)
            val existingHist = histDao.getById(personalNo)
            histDao.upsert(RegistryBusinessRules.syncHistoricalWithMaster(existingHist, updated))
        }
    }

    suspend fun updateOffboardingChecklist(
        personalNo: Int,
        wipedAf4c: Boolean? = null,
        wipedCkpg: Boolean? = null,
        wipedJym: Boolean? = null,
        adminRevoked: Boolean? = null
    ) = withContext(Dispatchers.IO) {
        db.withTransaction {
            val current = staffDao.getById(personalNo) ?: return@withTransaction
            val updated = current.copy(
                biometricsWipedAf4c = wipedAf4c ?: current.biometricsWipedAf4c,
                biometricsWipedCkpg = wipedCkpg ?: current.biometricsWipedCkpg,
                biometricsWipedJym = wipedJym ?: current.biometricsWipedJym,
                adminRevoked = adminRevoked ?: current.adminRevoked,
                updatedAt = System.currentTimeMillis()
            )
            staffDao.upsert(updated)
        }
    }

    suspend fun toggleStaffMachine(
        personalNo: Int,
        machineCode: String,
        enrolled: Boolean
    ) = withContext(Dispatchers.IO) {
        val flag = if (enrolled) "Yes" else "Missing"
        db.withTransaction {
            val current = staffDao.getById(personalNo) ?: return@withTransaction
            val next = when (machineCode) {
                "AF4C" -> current.copy(onAf4c = flag)
                "CKPG" -> current.copy(onCkpg = flag)
                "JYM" -> current.copy(onJym = flag)
                else -> current
            }
            val recomputed = RegistryBusinessRules.recomputeMachineSyncStatus(
                onAf4c = next.onAf4c,
                onCkpg = next.onCkpg,
                onJym = next.onJym,
                currentStatus = next.machineSyncStatus,
                clearSpecialStatus = false
            )
            val saved = next.copy(machineSyncStatus = recomputed, updatedAt = System.currentTimeMillis())
            staffDao.upsert(saved)
            val existingHist = histDao.getById(saved.personalNo)
            histDao.upsert(RegistryBusinessRules.syncHistoricalWithMaster(existingHist, saved))
        }
    }

    suspend fun saveNewEnrollment(entry: NewEnrollmentEntity): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (RegistryBusinessRules.isLegacyBlockedId(entry.personalNo)) {
                error("IDs 1–${RegistryConstants.MAX_LEGACY_ID} are permanently frozen and cannot be assigned to new hires.")
            }
            val cleanName = entry.fullStaffName.trim()
            if (cleanName.isBlank()) {
                error("Full Staff Name is required.")
            }
            val cleanLabel = entry.machineDisplayName.trim()
                .ifBlank { RegistryBusinessRules.deriveMachineDisplayName(cleanName) }
                .take(RegistryConstants.MACHINE_LABEL_MAX_CHARS)

            val overall = RegistryBusinessRules.computeNewEnrollmentSyncStatus(
                fullStaffName = cleanName,
                onAf4c = entry.onAf4c,
                onCkpg = entry.onCkpg,
                onJym = entry.onJym,
                addedToMaster = entry.addedToMaster
            )

            newDao.upsert(
                entry.copy(
                    fullStaffName = cleanName,
                    designation = entry.designation.trim(),
                    department = entry.department.trim().ifBlank { "Other / Verify" },
                    machineDisplayName = cleanLabel,
                    overallSyncStatus = overall,
                    remarks = entry.remarks.trim(),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun clearOrDeleteNewEnrollment(personalNo: Int) = withContext(Dispatchers.IO) {
        db.withTransaction {
            if (personalNo in 525..600) {
                newDao.upsert(
                    NewEnrollmentEntity(
                        personalNo = personalNo,
                        fullStaffName = "",
                        designation = "",
                        department = "",
                        joiningDate = "",
                        onAf4c = "Pending",
                        onCkpg = "Pending",
                        onJym = "Pending",
                        addedToMaster = false,
                        machineDisplayName = "",
                        overallSyncStatus = RegistryConstants.ENROLL_STATUS_RESERVED,
                        remarks = "",
                        updatedAt = System.currentTimeMillis()
                    )
                )
            } else {
                newDao.deleteById(personalNo)
            }
        }
    }

    suspend fun promoteNewHireToStaffMaster(personalNo: Int): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            db.withTransaction {
                val hire = newDao.getById(personalNo) ?: error("Enrollment slot $personalNo not found.")
                if (hire.fullStaffName.isBlank()) error("Cannot promote an empty slot.")

                val af4c = if (hire.onAf4c == "Yes") "Yes" else "Missing"
                val ckpg = if (hire.onCkpg == "Yes") "Yes" else "Missing"
                val jym = if (hire.onJym == "Yes") "Yes" else "Missing"
                val existingMaster = staffDao.getById(personalNo)
                val srNo = existingMaster?.srNo ?: (staffDao.maxSrNo() + 1)
                val syncStatus = RegistryBusinessRules.recomputeMachineSyncStatus(af4c, ckpg, jym, "", clearSpecialStatus = true)
                val now = System.currentTimeMillis()

                val masterEntity = StaffMasterEntity(
                    personalNo = hire.personalNo,
                    srNo = srNo,
                    staffName = hire.fullStaffName,
                    designation = hire.designation.ifBlank { "Staff" },
                    department = hire.department.ifBlank { "Other / Verify" },
                    rosterTier = "Official Master",
                    onAf4c = af4c,
                    onCkpg = ckpg,
                    onJym = jym,
                    machineSyncStatus = syncStatus,
                    notes = hire.remarks.ifBlank { "Enrolled via 525+ registry (${hire.joiningDate})" },
                    updatedAt = now,
                    employmentStatus = RegistryConstants.EMP_ACTIVE,
                    exitDate = ""
                )
                staffDao.upsert(masterEntity)

                val existingHist = histDao.getById(hire.personalNo)
                val histEntity = HistoricalIdEntity(
                    personalNo = hire.personalNo,
                    recommendedCleanName = hire.fullStaffName,
                    department = masterEntity.department,
                    designation = masterEntity.designation,
                    registryStatus = if (syncStatus == RegistryConstants.SYNC_ALL_3) {
                        "Official Active (Synced All 3)"
                    } else {
                        "Official — Missing on Machine(s)"
                    },
                    af4cName = if (af4c == "Yes") hire.machineDisplayName.ifBlank { hire.fullStaffName.take(22) } else "MISSING",
                    ckpgName = if (ckpg == "Yes") hire.machineDisplayName.ifBlank { hire.fullStaffName.take(22) } else "MISSING",
                    jymName = if (jym == "Yes") hire.machineDisplayName.ifBlank { hire.fullStaffName.take(22) } else "MISSING",
                    octNovPdfName = existingHist?.octNovPdfName ?: "",
                    octNovDays = existingHist?.octNovDays ?: 0,
                    adminRole = existingHist?.adminRole ?: "User",
                    guidance = if (syncStatus == RegistryConstants.SYNC_ALL_3) {
                        "Keep ID synced across all 3 machines"
                    } else {
                        "Complete biometric enrollment on pending terminal(s)"
                    },
                    employmentStatus = RegistryConstants.EMP_ACTIVE,
                    exitDate = ""
                )
                histDao.upsert(histEntity)

                val allYes = af4c == "Yes" && ckpg == "Yes" && jym == "Yes"
                newDao.upsert(
                    hire.copy(
                        addedToMaster = true,
                        overallSyncStatus = if (allYes) RegistryConstants.ENROLL_STATUS_READY else RegistryConstants.ENROLL_STATUS_PENDING,
                        updatedAt = now
                    )
                )
            }
        }
    }

    suspend fun setConflictResolved(conflictId: Int, resolved: Boolean) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            conflictDao.setResolved(conflictId, resolved, if (resolved) now else null)
            val master = staffDao.getById(conflictId)
            if (master != null && resolved) {
                val recomputed = RegistryBusinessRules.recomputeMachineSyncStatus(
                    onAf4c = master.onAf4c,
                    onCkpg = master.onCkpg,
                    onJym = master.onJym,
                    currentStatus = master.machineSyncStatus,
                    clearSpecialStatus = true
                )
                val updated = master.copy(machineSyncStatus = recomputed, updatedAt = now)
                staffDao.upsert(updated)
                val hist = histDao.getById(conflictId)
                histDao.upsert(RegistryBusinessRules.syncHistoricalWithMaster(hist, updated))
            }
        }
    }

    suspend fun restoreFromBackup(preview: BackupPreview, replaceAll: Boolean) = withContext(Dispatchers.IO) {
        val entities = BackupJsonCodec.toEntities(preview.payload)
        db.withTransaction {
            if (replaceAll) {
                staffDao.deleteAll()
                histDao.deleteAll()
                newDao.deleteAll()
                conflictDao.deleteAll()
            }
            staffDao.insertAll(entities.staffMaster)
            histDao.insertAll(entities.historicalIds)
            newDao.insertAll(entities.newEnrollments)
            conflictDao.insertAll(entities.blockedConflicts)
        }
        prefs.markSeeded(RegistryConstants.CURRENT_SEED_VERSION)
    }

    suspend fun applyStaffImport(rows: List<ImportedStaffRow>): Pair<Int, Int> = withContext(Dispatchers.IO) {
        var added = 0
        var updated = 0
        val now = System.currentTimeMillis()
        db.withTransaction {
            var nextSr = staffDao.maxSrNo() + 1
            rows.forEach { r ->
                val existing = staffDao.getById(r.personalNo)
                val entity = StaffMasterEntity(
                    personalNo = r.personalNo,
                    srNo = existing?.srNo ?: nextSr++,
                    staffName = r.staffName,
                    designation = r.designation,
                    department = r.department,
                    rosterTier = r.rosterTier,
                    onAf4c = r.onAf4c,
                    onCkpg = r.onCkpg,
                    onJym = r.onJym,
                    machineSyncStatus = r.machineSyncStatus,
                    notes = r.notes,
                    updatedAt = now,
                    employmentStatus = r.employmentStatus,
                    exitDate = r.exitDate,
                    biometricsWipedAf4c = existing?.biometricsWipedAf4c ?: false,
                    biometricsWipedCkpg = existing?.biometricsWipedCkpg ?: false,
                    biometricsWipedJym = existing?.biometricsWipedJym ?: false,
                    adminRevoked = existing?.adminRevoked ?: false
                )
                staffDao.upsert(entity)
                val existingHist = histDao.getById(r.personalNo)
                histDao.upsert(RegistryBusinessRules.syncHistoricalWithMaster(existingHist, entity))
                if (existing == null) added++ else updated++
            }
        }
        added to updated
    }


    /**
     * 1-Way Web Portal -> Room DB sync.
     * Updates HR fields (name, designation, department, employmentStatus, exitDate, notes)
     * while preserving local biometric enrollment flags (AF4C/CKPG/JYM), rosterTier,
     * and offboarding wipe checklists on existing records.
     */
    suspend fun mergeRemoteStaffFromPortal(remoteItems: List<RemoteStaffItem>): Pair<Int, Int> = withContext(Dispatchers.IO) {
        var updated = 0
        var inserted = 0
        val now = System.currentTimeMillis()

        db.withTransaction {
            var nextSr = staffDao.maxSrNo() + 1
            for (r in remoteItems) {
                val pin = r.personalNo.trim().toIntOrNull() ?: continue
                val existing = staffDao.getById(pin)
                val cleanStatus = r.employmentStatus.trim().ifBlank { RegistryConstants.EMP_ACTIVE }
                val cleanDept = r.department.trim().ifBlank { existing?.department ?: "Other / Verify" }

                val entity = if (existing != null) {
                    existing.copy(
                        staffName = r.staffName.trim().ifBlank { existing.staffName },
                        designation = r.designation.trim(),
                        department = cleanDept,
                        employmentStatus = cleanStatus,
                        exitDate = r.exitDate.trim(),
                        notes = r.notes.trim().ifBlank { existing.notes },
                        updatedAt = now
                    )
                } else {
                    StaffMasterEntity(
                        personalNo = pin,
                        srNo = nextSr++,
                        staffName = r.staffName.trim(),
                        designation = r.designation.trim(),
                        department = cleanDept,
                        rosterTier = "Official Master",
                        onAf4c = "No",
                        onCkpg = "No",
                        onJym = "No",
                        machineSyncStatus = RegistryConstants.SYNC_MISSING,
                        notes = r.notes.trim(),
                        updatedAt = now,
                        employmentStatus = cleanStatus,
                        exitDate = r.exitDate.trim()
                    )
                }

                staffDao.upsert(entity)
                val existingHist = histDao.getById(pin)
                histDao.upsert(RegistryBusinessRules.syncHistoricalWithMaster(existingHist, entity))

                if (existing != null) updated++ else inserted++
            }
        }
        updated to inserted
    }

    suspend fun snapshotAll() = withContext(Dispatchers.IO) {
        QuadSnapshot(
            staffMaster = staffDao.getAllOnce(),
            historicalIds = histDao.getAllOnce(),
            newEnrollments = newDao.getAllOnce(),
            blockedConflicts = conflictDao.getAllOnce()
        )
    }
}

data class QuadSnapshot(
    val staffMaster: List<StaffMasterEntity>,
    val historicalIds: List<HistoricalIdEntity>,
    val newEnrollments: List<NewEnrollmentEntity>,
    val blockedConflicts: List<BlockedConflictEntity>
)
