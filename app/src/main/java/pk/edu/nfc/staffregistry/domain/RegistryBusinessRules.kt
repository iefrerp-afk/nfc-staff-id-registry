package pk.edu.nfc.staffregistry.domain

import pk.edu.nfc.staffregistry.data.RegistryConstants
import pk.edu.nfc.staffregistry.data.local.HistoricalIdEntity
import pk.edu.nfc.staffregistry.data.local.NewEnrollmentEntity
import pk.edu.nfc.staffregistry.data.local.StaffMasterEntity

object RegistryBusinessRules {

    /**
     * Rule 1: Sequential ID Protection (Never Reuse 1..524).
     * Next Available New Staff ID = max(524, highest personalNo in filled new_enrollments, highest personalNo in staff_master) + 1.
     */
    fun computeNextAvailableId(
        staffMaster: List<StaffMasterEntity>,
        newEnrollments: List<NewEnrollmentEntity>
    ): Int {
        val maxMaster = staffMaster.maxOfOrNull { it.personalNo } ?: 0
        val maxFilledNew = newEnrollments
            .filter { it.fullStaffName.isNotBlank() }
            .maxOfOrNull { it.personalNo } ?: 0
        return maxOf(RegistryConstants.MAX_LEGACY_ID, maxMaster, maxFilledNew) + 1
    }

    fun isLegacyBlockedId(personalNo: Int): Boolean {
        return personalNo <= RegistryConstants.MAX_LEGACY_ID
    }

    /**
     * Rule 3: Machine Display Name Helper (<=22 chars), with optional department tag for disambiguation.
     */
    fun deriveMachineDisplayName(fullName: String): String {
        return fullName.trim().take(RegistryConstants.MACHINE_LABEL_MAX_CHARS)
    }

    fun suggestDisambiguatedMachineLabel(fullName: String, department: String): String {
        val cleanName = fullName.trim()
        val shortTag = RegistryConstants.DEPARTMENT_SHORT_TAGS[department] ?: department.take(4)
        val suffix = " ($shortTag)"
        val maxBase = (RegistryConstants.MACHINE_LABEL_MAX_CHARS - suffix.length).coerceAtLeast(4)
        return (cleanName.take(maxBase).trimEnd() + suffix).take(RegistryConstants.MACHINE_LABEL_MAX_CHARS)
    }

    /**
     * Rule 4: Automatic Sync Status Recomputation on StaffMasterEntity.
     * Preserves "Fix Overwrite on AF4C" and "Verify Owner" unless clearSpecialStatus is true.
     */
    fun recomputeMachineSyncStatus(
        onAf4c: String,
        onCkpg: String,
        onJym: String,
        currentStatus: String,
        clearSpecialStatus: Boolean = false
    ): String {
        if (!clearSpecialStatus && (currentStatus == RegistryConstants.SYNC_FIX_OVERWRITE || currentStatus == RegistryConstants.SYNC_VERIFY_OWNER)) {
            return currentStatus
        }
        return if (onAf4c == "Yes" && onCkpg == "Yes" && onJym == "Yes") {
            RegistryConstants.SYNC_ALL_3
        } else {
            RegistryConstants.SYNC_MISSING
        }
    }

    fun computeNewEnrollmentSyncStatus(
        fullStaffName: String,
        onAf4c: String,
        onCkpg: String,
        onJym: String,
        addedToMaster: Boolean
    ): String {
        if (fullStaffName.isBlank()) return RegistryConstants.ENROLL_STATUS_RESERVED
        return if (onAf4c == "Yes" && onCkpg == "Yes" && onJym == "Yes" && addedToMaster) {
            RegistryConstants.ENROLL_STATUS_READY
        } else {
            RegistryConstants.ENROLL_STATUS_PENDING
        }
    }

    /**
     * Syncs a HistoricalIdEntity's machine name markers and registryStatus to stay consistent
     * with StaffMasterEntity terminal toggles.
     */
    fun syncHistoricalWithMaster(
        existing: HistoricalIdEntity?,
        master: StaffMasterEntity
    ): HistoricalIdEntity {
        val label = deriveMachineDisplayName(master.staffName)
        fun updatedMachineName(flag: String, prevName: String?): String {
            return if (flag == "Yes") {
                if (!prevName.isNullOrBlank() && !prevName.equals("MISSING", ignoreCase = true)) prevName else label
            } else {
                "MISSING"
            }
        }

        val resolvedStatus = when {
            existing != null && (existing.registryStatus.startsWith("OVERWRITTEN") || existing.registryStatus.startsWith("DUPLICATE")) -> {
                if (master.machineSyncStatus == RegistryConstants.SYNC_ALL_3) {
                    "Official Active (Synced All 3)"
                } else {
                    existing.registryStatus
                }
            }
            master.machineSyncStatus == RegistryConstants.SYNC_VERIFY_OWNER -> "Verify Owner"
            master.machineSyncStatus == RegistryConstants.SYNC_FIX_OVERWRITE -> "OVERWRITTEN Conflict — Fix First"
            master.rosterTier == "Other Active Staff" && master.machineSyncStatus == RegistryConstants.SYNC_ALL_3 -> "Other Active Staff"
            master.machineSyncStatus == RegistryConstants.SYNC_ALL_3 -> "Official Active (Synced All 3)"
            else -> "Official — Missing on Machine(s)"
        }

        val missingList = buildList {
            if (master.onAf4c != "Yes") add("AF4C")
            if (master.onCkpg != "Yes") add("CKPG")
            if (master.onJym != "Yes") add("JYM")
        }
        val updatedGuidance = when {
            missingList.isNotEmpty() -> "Create & enroll ID ${master.personalNo} (${master.staffName}) on: ${missingList.joinToString(", ")}"
            existing != null && existing.guidance.isNotBlank() && resolvedStatus == existing.registryStatus -> existing.guidance
            else -> "Keep ID synced across all 3 machines"
        }

        return HistoricalIdEntity(
            personalNo = master.personalNo,
            recommendedCleanName = master.staffName,
            department = master.department,
            designation = master.designation,
            registryStatus = resolvedStatus,
            af4cName = updatedMachineName(master.onAf4c, existing?.af4cName),
            ckpgName = updatedMachineName(master.onCkpg, existing?.ckpgName),
            jymName = updatedMachineName(master.onJym, existing?.jymName),
            octNovPdfName = existing?.octNovPdfName ?: "",
            octNovDays = existing?.octNovDays ?: 0,
            adminRole = existing?.adminRole ?: (RegistryConstants.NOTABLE_ADMINS[master.personalNo]?.roleLabel ?: "User"),
            guidance = updatedGuidance
        )
    }

    fun formatShareText(
        staff: StaffMasterEntity,
        adminRole: String?
    ): String {
        val label = RegistryConstants.MACHINE_LABEL_SUGGESTIONS[staff.personalNo] ?: deriveMachineDisplayName(staff.staffName)
        return buildString {
            appendLine("NFC Staff ID Registry")
            appendLine("Personal No.: ${staff.personalNo}")
            appendLine("Name: ${staff.staffName}")
            appendLine("Machine Label (<=22): $label")
            appendLine("Designation: ${staff.designation}")
            appendLine("Department: ${staff.department}")
            appendLine("Tier: ${staff.rosterTier}")
            appendLine("Terminals: AF4C=${staff.onAf4c} | CKPG=${staff.onCkpg} | JYM=${staff.onJym}")
            appendLine("Sync Status: ${staff.machineSyncStatus}")
            if (!adminRole.isNullOrBlank() && adminRole != "User") {
                appendLine("Admin Role: $adminRole")
            }
            if (staff.notes.isNotBlank()) {
                appendLine("Notes: ${staff.notes}")
            }
        }.trim()
    }
}
