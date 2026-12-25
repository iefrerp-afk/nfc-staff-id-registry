package pk.edu.nfc.staffregistry.domain

import pk.edu.nfc.staffregistry.data.RegistryConstants
import pk.edu.nfc.staffregistry.data.local.BlockedConflictEntity
import pk.edu.nfc.staffregistry.data.local.HistoricalIdEntity
import pk.edu.nfc.staffregistry.data.local.NewEnrollmentEntity
import pk.edu.nfc.staffregistry.data.local.StaffMasterEntity

enum class LookupVerdictTone {
    GREEN_ACTIVE,
    RED_BLOCKED,
    AMBER_DO_NOT_REUSE,
    BLUE_AVAILABLE_FUTURE
}

enum class LookupVerdictCode {
    ACTIVE_OFFICIAL,
    ACTIVE_MISSING_MACHINES,
    BLOCKED_CONFLICT,
    LOCKED_DEPARTED_DO_NOT_REUSE,
    RESERVED_LEGACY_DO_NOT_REUSE,
    AVAILABLE_FUTURE_525_PLUS
}

data class QuickLookupVerdict(
    val personalNo: Int?,
    val code: LookupVerdictCode,
    val tone: LookupVerdictTone,
    val headline: String,
    val subtitle: String,
    val detail: String,
    val redirectOfficialId: Int? = null,
    val suggestedNextId: Int? = null,
    val staffInMaster: Boolean = false,
    val showEnrollNextButton: Boolean = false
)

object QuickLookupEngine {

    fun lookupById(
        id: Int,
        staffMaster: List<StaffMasterEntity>,
        historicalIds: List<HistoricalIdEntity>,
        newEnrollments: List<NewEnrollmentEntity>,
        blockedConflicts: List<BlockedConflictEntity>,
        nextAvailableId: Int
    ): QuickLookupVerdict {
        val conflict = blockedConflicts.firstOrNull { it.id == id }
        val master = staffMaster.firstOrNull { it.personalNo == id }
        val hist = historicalIds.firstOrNull { it.personalNo == id }
        val newHire = newEnrollments.firstOrNull { it.personalNo == id }

        // 1. Departed Staff in Staff Master (e.g., ID 179 Mr. Abo-Ul-Aala, ID 316 Mr. Fiaz Waheed)
        if (master != null && RegistryConstants.isDepartedEmploymentStatus(master.employmentStatus)) {
            val adminNote = RegistryConstants.NOTABLE_ADMINS[id]?.reviewWarning
                ?.let { " $it" }.orEmpty()
            return QuickLookupVerdict(
                personalNo = id,
                code = LookupVerdictCode.LOCKED_DEPARTED_DO_NOT_REUSE,
                tone = if (adminNote.isNotEmpty()) LookupVerdictTone.RED_BLOCKED else LookupVerdictTone.AMBER_DO_NOT_REUSE,
                headline = "DEPARTED / LOCKED ID — DO NOT REUSE",
                subtitle = "${master.staffName} (${master.department}) • Status: ${master.employmentStatus}" +
                    if (master.exitDate.isNotBlank()) " (${master.exitDate})" else "",
                detail = "Reusing exited IDs corrupts historical attlog.dat payroll audits. Assign Next Available ID ($nextAvailableId+) instead.$adminNote",
                suggestedNextId = nextAvailableId,
                staffInMaster = true,
                showEnrollNextButton = true
            )
        }

        // 2. Former Owner Left on Overwritten IDs (e.g. IDs 17, 18, 25, 52)
        if (conflict != null && !conflict.isResolved && id in RegistryConstants.FORMER_OWNER_LEFT_IDS) {
            val adminNote = RegistryConstants.NOTABLE_ADMINS[id]?.reviewWarning?.let { " $it" }.orEmpty()
            return QuickLookupVerdict(
                personalNo = id,
                code = LookupVerdictCode.LOCKED_DEPARTED_DO_NOT_REUSE,
                tone = LookupVerdictTone.RED_BLOCKED,
                headline = "DEPARTED / LOCKED ID — DO NOT REUSE",
                subtitle = "${conflict.priority}: Former owner left (AF4C overwritten by ${conflict.currentNameOnAf4c} → ID #${conflict.correctOfficialId})",
                detail = "Reusing exited IDs corrupts historical attlog.dat payroll audits. ${conflict.ruleAction}. Assign Next Available ID ($nextAvailableId+) for any new hire.$adminNote",
                redirectOfficialId = conflict.correctOfficialId,
                suggestedNextId = nextAvailableId,
                staffInMaster = master != null,
                showEnrollNextButton = true
            )
        }

        // 3. Other Unresolved Conflicts (P1 Active Overwrites 11/155, P2 Verify 20/63, P3 Duplicates)
        if (conflict != null && !conflict.isResolved) {
            val isVerify = conflict.category.contains("Verify", ignoreCase = true)
            if (isVerify) {
                return QuickLookupVerdict(
                    personalNo = id,
                    code = LookupVerdictCode.BLOCKED_CONFLICT,
                    tone = LookupVerdictTone.AMBER_DO_NOT_REUSE,
                    headline = "VERIFY OWNER — ID $id (${conflict.priority})",
                    subtitle = "${conflict.currentNameOnAf4c} vs ${conflict.officialStaffName}",
                    detail = conflict.ruleAction,
                    suggestedNextId = nextAvailableId,
                    staffInMaster = master != null,
                    showEnrollNextButton = true
                )
            }
            val officialTarget = conflict.correctOfficialId
            return QuickLookupVerdict(
                personalNo = id,
                code = LookupVerdictCode.BLOCKED_CONFLICT,
                tone = LookupVerdictTone.RED_BLOCKED,
                headline = if (officialTarget != null) "BLOCKED (${conflict.priority}) — Use Official ID $officialTarget" else "BLOCKED — Do Not Use ID $id",
                subtitle = "${conflict.category}: ${conflict.officialStaffName} (${conflict.department})",
                detail = conflict.ruleAction,
                redirectOfficialId = officialTarget,
                suggestedNextId = nextAvailableId,
                staffInMaster = master != null
            )
        }

        // 4. Active Staff in Staff Master
        if (master != null) {
            val missing = buildList {
                if (master.onAf4c != "Yes") add("AF4C")
                if (master.onCkpg != "Yes") add("CKPG")
                if (master.onJym != "Yes") add("JYM")
            }
            return QuickLookupVerdict(
                personalNo = id,
                code = if (missing.isEmpty()) LookupVerdictCode.ACTIVE_OFFICIAL else LookupVerdictCode.ACTIVE_MISSING_MACHINES,
                tone = if (missing.isEmpty()) LookupVerdictTone.GREEN_ACTIVE else LookupVerdictTone.AMBER_DO_NOT_REUSE,
                headline = if (missing.isEmpty()) "Active Official ID — Keep Synced" else "Active Official ID — Missing on ${missing.joinToString(", ")}",
                subtitle = "${master.staffName} • ${master.department} (${master.designation}) [${master.employmentStatus}]",
                detail = if (missing.isEmpty()) {
                    "Enrolled across AF4C, CKPG & JYM (${master.rosterTier}). Do NOT assign this ID to anyone else."
                } else {
                    "Enroll exact ID $id on ${missing.joinToString(", ")}. ${master.notes}".trim()
                },
                staffInMaster = true
            )
        }

        // 5. Historical Ledger Entries (Inactive/Former Departed vs Unused Reserved vs Blocked)
        if (hist != null) {
            return when {
                RegistryConstants.isDepartedEmploymentStatus(hist.employmentStatus) ||
                    hist.registryStatus.startsWith("Inactive / Former") -> QuickLookupVerdict(
                    personalNo = id,
                    code = LookupVerdictCode.LOCKED_DEPARTED_DO_NOT_REUSE,
                    tone = LookupVerdictTone.AMBER_DO_NOT_REUSE,
                    headline = "DEPARTED / LOCKED ID — DO NOT REUSE",
                    subtitle = "${hist.recommendedCleanName} • ${hist.employmentStatus}",
                    detail = "Reusing exited IDs corrupts historical attlog.dat payroll audits. Assign Next Available ID ($nextAvailableId+) instead.",
                    suggestedNextId = nextAvailableId,
                    showEnrollNextButton = true
                )
                hist.registryStatus.startsWith("DUPLICATE") || hist.registryStatus.startsWith("OVERWRITTEN") -> QuickLookupVerdict(
                    personalNo = id,
                    code = LookupVerdictCode.BLOCKED_CONFLICT,
                    tone = LookupVerdictTone.RED_BLOCKED,
                    headline = "BLOCKED — ${hist.registryStatus}",
                    subtitle = "${hist.recommendedCleanName} (${hist.department})",
                    detail = hist.guidance,
                    suggestedNextId = nextAvailableId
                )
                else -> QuickLookupVerdict(
                    personalNo = id,
                    code = LookupVerdictCode.RESERVED_LEGACY_DO_NOT_REUSE,
                    tone = LookupVerdictTone.AMBER_DO_NOT_REUSE,
                    headline = "Reserved Legacy Slot — Do Not Reuse",
                    subtitle = "${hist.recommendedCleanName} • ${hist.employmentStatus}",
                    detail = "${hist.guidance}. Assign ID $nextAvailableId+ for any new hire.",
                    suggestedNextId = nextAvailableId,
                    showEnrollNextButton = true
                )
            }
        }

        if (id <= RegistryConstants.MAX_LEGACY_ID) {
            return QuickLookupVerdict(
                personalNo = id,
                code = LookupVerdictCode.RESERVED_LEGACY_DO_NOT_REUSE,
                tone = LookupVerdictTone.AMBER_DO_NOT_REUSE,
                headline = "Legacy Range (1–524) — Do Not Reuse",
                subtitle = "Unassigned legacy slot $id",
                detail = "IDs 1–524 are permanently frozen to prevent historical biometric & payroll collisions. Assign ID $nextAvailableId+ instead.",
                suggestedNextId = nextAvailableId,
                showEnrollNextButton = true
            )
        }

        if (newHire != null && newHire.fullStaffName.isNotBlank()) {
            return QuickLookupVerdict(
                personalNo = id,
                code = LookupVerdictCode.ACTIVE_OFFICIAL,
                tone = LookupVerdictTone.GREEN_ACTIVE,
                headline = "Assigned New Hire (525+)",
                subtitle = "${newHire.fullStaffName} • ${newHire.department} (${newHire.overallSyncStatus})",
                detail = "AF4C=${newHire.onAf4c}, CKPG=${newHire.onCkpg}, JYM=${newHire.onJym}. Machine label: ${newHire.machineDisplayName}"
            )
        }

        return QuickLookupVerdict(
            personalNo = id,
            code = LookupVerdictCode.AVAILABLE_FUTURE_525_PLUS,
            tone = LookupVerdictTone.BLUE_AVAILABLE_FUTURE,
            headline = "Available Future Slot ($id)",
            subtitle = if (id == nextAvailableId) "Recommended next sequential ID" else "Open 525+ slot (Next sequential is $nextAvailableId)",
            detail = "Safe to assign to a new hire once you verify their name is not already in the 451 Historical Ledger.",
            suggestedNextId = nextAvailableId,
            showEnrollNextButton = true
        )
    }
}
