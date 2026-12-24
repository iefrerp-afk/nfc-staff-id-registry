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

data class QuickLookupVerdict(
    val personalNo: Int?,
    val tone: LookupVerdictTone,
    val headline: String,
    val subtitle: String,
    val detail: String,
    val redirectOfficialId: Int? = null,
    val staffInMaster: Boolean = false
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

        if (conflict != null && !conflict.isResolved) {
            val isVerify = conflict.category.contains("Verify", ignoreCase = true)
            if (isVerify) {
                return QuickLookupVerdict(
                    personalNo = id,
                    tone = LookupVerdictTone.AMBER_DO_NOT_REUSE,
                    headline = "VERIFY OWNER — ID $id",
                    subtitle = "${conflict.currentNameOnAf4c} vs ${conflict.officialStaffName}",
                    detail = conflict.ruleAction,
                    redirectOfficialId = null,
                    staffInMaster = master != null
                )
            }
            val officialTarget = conflict.correctOfficialId
            return QuickLookupVerdict(
                personalNo = id,
                tone = LookupVerdictTone.RED_BLOCKED,
                headline = if (officialTarget != null) "BLOCKED — Use Official ID $officialTarget" else "BLOCKED — Do Not Use ID $id",
                subtitle = "${conflict.category}: ${conflict.officialStaffName} (${conflict.department})",
                detail = conflict.ruleAction,
                redirectOfficialId = officialTarget,
                staffInMaster = master != null
            )
        }

        if (master != null) {
            val missing = buildList {
                if (master.onAf4c != "Yes") add("AF4C")
                if (master.onCkpg != "Yes") add("CKPG")
                if (master.onJym != "Yes") add("JYM")
            }
            return QuickLookupVerdict(
                personalNo = id,
                tone = if (missing.isEmpty()) LookupVerdictTone.GREEN_ACTIVE else LookupVerdictTone.AMBER_DO_NOT_REUSE,
                headline = if (missing.isEmpty()) "Active Official ID — Keep Synced" else "Active Official ID — Missing on ${missing.joinToString(", ")}",
                subtitle = "${master.staffName} • ${master.department} (${master.designation})",
                detail = if (missing.isEmpty()) {
                    "Enrolled across AF4C, CKPG & JYM (${master.rosterTier}). Do NOT assign this ID to anyone else."
                } else {
                    "Enroll exact ID $id on ${missing.joinToString(", ")}. ${master.notes}".trim()
                },
                redirectOfficialId = null,
                staffInMaster = true
            )
        }

        if (hist != null) {
            return when {
                hist.registryStatus.startsWith("DUPLICATE") || hist.registryStatus.startsWith("OVERWRITTEN") -> QuickLookupVerdict(
                    personalNo = id,
                    tone = LookupVerdictTone.RED_BLOCKED,
                    headline = "BLOCKED — ${hist.registryStatus}",
                    subtitle = "${hist.recommendedCleanName} (${hist.department})",
                    detail = hist.guidance
                )
                else -> QuickLookupVerdict(
                    personalNo = id,
                    tone = LookupVerdictTone.AMBER_DO_NOT_REUSE,
                    headline = "Inactive / Former / Reserved — Do Not Reuse",
                    subtitle = "${hist.recommendedCleanName} • ${hist.registryStatus}",
                    detail = "${hist.guidance}. Assign ID $nextAvailableId+ for any new hire."
                )
            }
        }

        if (id <= RegistryConstants.MAX_LEGACY_ID) {
            return QuickLookupVerdict(
                personalNo = id,
                tone = LookupVerdictTone.AMBER_DO_NOT_REUSE,
                headline = "Legacy Range (1–524) — Do Not Reuse",
                subtitle = "Unassigned legacy slot $id",
                detail = "IDs 1–524 are permanently frozen to prevent historical biometric collisions. Assign ID $nextAvailableId instead."
            )
        }

        if (newHire != null && newHire.fullStaffName.isNotBlank()) {
            return QuickLookupVerdict(
                personalNo = id,
                tone = LookupVerdictTone.GREEN_ACTIVE,
                headline = "Assigned New Hire (525+)",
                subtitle = "${newHire.fullStaffName} • ${newHire.department} (${newHire.overallSyncStatus})",
                detail = "AF4C=${newHire.onAf4c}, CKPG=${newHire.onCkpg}, JYM=${newHire.onJym}. Machine label: ${newHire.machineDisplayName}"
            )
        }

        return QuickLookupVerdict(
            personalNo = id,
            tone = LookupVerdictTone.BLUE_AVAILABLE_FUTURE,
            headline = "Available Future Slot ($id)",
            subtitle = if (id == nextAvailableId) "Recommended next sequential ID" else "Open 525+ slot (Next sequential is $nextAvailableId)",
            detail = "Safe to assign to a new hire once you verify their name is not already in the 451 Historical Ledger."
        )
    }
}
