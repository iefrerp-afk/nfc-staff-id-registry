package pk.edu.nfc.staffregistry.domain

import pk.edu.nfc.staffregistry.data.RegistryConstants
import pk.edu.nfc.staffregistry.data.local.BlockedConflictEntity
import pk.edu.nfc.staffregistry.data.local.HistoricalIdEntity
import pk.edu.nfc.staffregistry.data.local.NewEnrollmentEntity
import pk.edu.nfc.staffregistry.data.local.StaffMasterEntity

data class UnrevokedAdminAlert(
    val personalNo: Int,
    val name: String,
    val adminMachines: String,
    val employmentStatus: String,
    val isFormerOverwrittenOwner: Boolean,
    val guidance: String
)

object RegistryBusinessRules {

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

    fun inferConflictPriority(conflictId: Int): String = when (conflictId) {
        in RegistryConstants.P1_URGENT_OVERWRITE_IDS -> RegistryConstants.PRIORITY_P1
        in RegistryConstants.FORMER_OWNER_LEFT_IDS -> RegistryConstants.PRIORITY_P2_LEFT
        in RegistryConstants.P2_VERIFY_IDS -> RegistryConstants.PRIORITY_P2_VERIFY
        else -> RegistryConstants.PRIORITY_P3
    }

    fun inferOriginalOwnerStatus(conflictId: Int): String = when (conflictId) {
        in RegistryConstants.P1_URGENT_OVERWRITE_IDS -> "Active (Both Staff Active)"
        in RegistryConstants.FORMER_OWNER_LEFT_IDS -> "Left (Former Owner)"
        in RegistryConstants.P2_VERIFY_IDS -> "Verify (Former vs New)"
        else -> "Vacated / Duplicate Low Slot"
    }

    fun prioritySortRank(priority: String): Int = when {
        priority.startsWith("P1") -> 1
        priority.startsWith("P2 — Former") -> 2
        priority.startsWith("P2") -> 3
        else -> 4
    }

    /**
     * Detects any departed staff member (e.g. ID 316 Mr. Fiaz Waheed, ID 18 Ammar Rafiq)
     * who still holds an unrevoked biometric terminal Admin privilege.
     */
    fun findUnrevokedDepartedAdmins(
        staffMaster: List<StaffMasterEntity>,
        historicalIds: List<HistoricalIdEntity>,
        blockedConflicts: List<BlockedConflictEntity>
    ): List<UnrevokedAdminAlert> {
        val alerts = mutableListOf<UnrevokedAdminAlert>()
        val masterById = staffMaster.associateBy { it.personalNo }
        val histById = historicalIds.associateBy { it.personalNo }
        val conflictById = blockedConflicts.associateBy { it.id }
        val seenIds = mutableSetOf<Int>()

        // 1. Departed staff inside staff_master (e.g. ID 316)
        staffMaster.forEach { s ->
            if (RegistryConstants.isDepartedEmploymentStatus(s.employmentStatus) && !s.adminRevoked) {
                val role = histById[s.personalNo]?.adminRole?.takeIf { it.isNotBlank() && it != "User" }
                    ?: RegistryConstants.NOTABLE_ADMINS[s.personalNo]?.roleLabel
                if (role != null) {
                    seenIds.add(s.personalNo)
                    alerts.add(
                        UnrevokedAdminAlert(
                            personalNo = s.personalNo,
                            name = s.staffName,
                            adminMachines = role,
                            employmentStatus = s.employmentStatus,
                            isFormerOverwrittenOwner = false,
                            guidance = RegistryConstants.NOTABLE_ADMINS[s.personalNo]?.reviewWarning
                                ?: "Revoke Admin on $role, wipe FP/Face/PIN on all 3 terminals, and rotate device Comm Key."
                        )
                    )
                }
            }
        }

        // 2. Former owners in historical ledger / conflicts NOT in staff_master (e.g. ID 18 Ammar Rafiq on CKPG)
        historicalIds.forEach { h ->
            if (h.personalNo in seenIds || h.personalNo in masterById) return@forEach
            val role = h.adminRole.takeIf { it.isNotBlank() && it != "User" } ?: return@forEach
            val isDeparted = RegistryConstants.isDepartedEmploymentStatus(h.employmentStatus)
            val conflictResolved = conflictById[h.personalNo]?.isResolved == true
            if (isDeparted && !conflictResolved) {
                seenIds.add(h.personalNo)
                alerts.add(
                    UnrevokedAdminAlert(
                        personalNo = h.personalNo,
                        name = h.recommendedCleanName,
                        adminMachines = role,
                        employmentStatus = h.employmentStatus,
                        isFormerOverwrittenOwner = h.personalNo in RegistryConstants.FORMER_OWNER_LEFT_IDS,
                        guidance = RegistryConstants.NOTABLE_ADMINS[h.personalNo]?.reviewWarning
                            ?: h.guidance
                    )
                )
            }
        }

        return alerts.sortedBy { it.personalNo }
    }

    fun isOffboardingIncomplete(staff: StaffMasterEntity, adminRole: String?): Boolean {
        if (!RegistryConstants.isDepartedEmploymentStatus(staff.employmentStatus)) return false
        val allWiped = staff.biometricsWipedAf4c && staff.biometricsWipedCkpg && staff.biometricsWipedJym
        val needsAdminRevoke = !adminRole.isNullOrBlank() && adminRole != "User"
        return !allWiped || (needsAdminRevoke && !staff.adminRevoked)
    }

    /**
     * Syncs a HistoricalIdEntity's machine name markers, employmentStatus, exitDate, and registryStatus
     * to stay consistent whenever StaffMasterEntity changes.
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

        val isDeparted = RegistryConstants.isDepartedEmploymentStatus(master.employmentStatus)

        val resolvedHistEmpStatus = when {
            isDeparted -> "Left / Inactive"
            master.machineSyncStatus == RegistryConstants.SYNC_FIX_OVERWRITE -> "Active (ID Overwritten)"
            master.machineSyncStatus == RegistryConstants.SYNC_VERIFY_OWNER -> "Verify (Former vs New)"
            else -> RegistryConstants.EMP_ACTIVE
        }

        val resolvedRegistryStatus = when {
            isDeparted -> "Inactive / Former — Do Not Reuse"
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
            isDeparted -> "Departed (${master.employmentStatus}${if (master.exitDate.isNotBlank()) " on ${master.exitDate}" else ""}). Wipe FP/Face/PIN on all 3 machines; lock ID ${master.personalNo} forever (assign 525+ for new hires)."
            missingList.isNotEmpty() -> "Create & enroll ID ${master.personalNo} (${master.staffName}) on: ${missingList.joinToString(", ")}"
            existing != null && existing.guidance.isNotBlank() && resolvedRegistryStatus == existing.registryStatus -> existing.guidance
            else -> "Keep ID synced across all 3 machines"
        }

        return HistoricalIdEntity(
            personalNo = master.personalNo,
            recommendedCleanName = master.staffName,
            department = master.department,
            designation = master.designation,
            registryStatus = resolvedRegistryStatus,
            af4cName = updatedMachineName(master.onAf4c, existing?.af4cName),
            ckpgName = updatedMachineName(master.onCkpg, existing?.ckpgName),
            jymName = updatedMachineName(master.onJym, existing?.jymName),
            octNovPdfName = existing?.octNovPdfName ?: "",
            octNovDays = existing?.octNovDays ?: 0,
            adminRole = existing?.adminRole ?: (RegistryConstants.NOTABLE_ADMINS[master.personalNo]?.roleLabel ?: "User"),
            guidance = updatedGuidance,
            employmentStatus = resolvedHistEmpStatus,
            exitDate = master.exitDate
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
            appendLine("Employment Status: ${staff.employmentStatus}" + if (staff.exitDate.isNotBlank()) " (Exit: ${staff.exitDate})" else "")
            appendLine("Tier: ${staff.rosterTier}")
            appendLine("Terminals: AF4C=${staff.onAf4c} | CKPG=${staff.onCkpg} | JYM=${staff.onJym}")
            appendLine("Sync Status: ${staff.machineSyncStatus}")
            if (!adminRole.isNullOrBlank() && adminRole != "User") {
                appendLine("Admin Role: $adminRole" + if (staff.adminRevoked) " (Revoked)" else "")
            }
            if (staff.notes.isNotBlank()) {
                appendLine("Notes: ${staff.notes}")
            }
        }.trim()
    }

    private val REGEX_ASSOC_PROF = Regex("""\bassoc(?:iate|\.)?\s*prof""")
    private val REGEX_ASST_PROF = Regex("""\b(?:assistant|asistant|assitant|asstt\.?|asst\.?)\s*prof""")
    private val REGEX_ASST_LECT = Regex("""\b(?:assistant|asistant|assitant|asstt\.?|asst\.?)\s*lect""")
    private val REGEX_ASST_MGR = Regex("""\b(?:assistant|asistant|assitant|asstt\.?|asst\.?)\s*manager""")

    /**
     * Numeric seniority rank (lower = more senior).
     * Mirrors NFC Web Portal & Desktop Manager v5.1 hierarchy, handling spelling
     * variations such as "Asistant Professor", "Asstt. Prof.", and "Assoc. Prof.".
     */
    fun getDesignationRank(designation: String): Int {
        val d = designation.trim().lowercase().replace(Regex("""\s+"""), " ")
        if (d.isEmpty()) return 95

        if (listOf("director", "principal", "vice chancellor", "vc", "dean", "registrar").any { it in d }) {
            if ("ps to" in d || "pa to" in d || "p.a." in d) return 28
            if ("attendant" in d || "peon" in d) return 80
            return 5
        }

        if (REGEX_ASSOC_PROF.containsMatchIn(d)) return 12
        if (REGEX_ASST_PROF.containsMatchIn(d)) return 15
        if ("professor" in d || d == "prof" || d.startsWith("prof.")) return 10
        if (REGEX_ASST_LECT.containsMatchIn(d)) return 22
        if ("lecturer" in d) return 20
        if ("sr.instructor" in d || "sr. instructor" in d || "senior instructor" in d) return 23
        if ("instructor" in d) return 24
        if ("lab. engineer" in d || "lab engineer" in d) return 25
        if ("lab. demonstrator" in d || "lab demonstrator" in d || "lab.demonstrator" in d) return 26

        if ("deputy manager" in d || "dy. manager" in d || "dy manager" in d) return 16
        if (REGEX_ASST_MGR.containsMatchIn(d)) return 18
        if ("manager" in d) return 14
        if ("librarian" in d) return 18
        if ("warden" in d) return 19

        if ("superintendent" in d) return 30
        if ("ps to" in d || "pa to" in d || "p.a. to" in d) return 32
        if ("lab. supervisor" in d || "lab supervisor" in d) return 35
        if ("supervisor" in d) return 36
        if ("network operator" in d) return 38
        if ("sr. computer operator" in d || "senior computer operator" in d) return 40
        if ("computer operator" in d) return 42
        if ("khateeb" in d && "naib" !in d) return 44
        if ("naib khateeb" in d) return 46

        if ("sr. assistant" in d || "senior assistant" in d) return 48
        if ("sr. lab" in d || "senior lab" in d) return 50
        if ("jr. lab" in d || "junior lab" in d) return 58
        if ("lab. assistant" in d || "lab assistant" in d || "lab.assistant" in d || "lab. asstt" in d) return 54
        if ("jr. assistant" in d || "jr.assistant" in d || "junior assistant" in d) return 56
        if ("office assistant" in d || "clerk/assistant" in d || d.startsWith("assistant")) return 52
        if ("jr.clerk" in d || "jr. clerk" in d || "junior clerk" in d) return 62
        if ("clerk" in d || "typist" in d) return 60

        if ("telephone technician" in d || "technician" in d) return 64
        if ("electrician" in d && "helper" !in d) return 66
        if ("plumber" in d && "helper" !in d) return 68
        if ("welder" in d || "carpenter" in d) return 68
        if ("sr. driver" in d || "senior driver" in d) return 70
        if ("driver" in d) return 72

        if ("lab. attendant" in d || "lab attendant" in d) return 76
        if ("attendant" in d || "peon" in d) return 78
        if ("cook" in d) return 80
        if ("helper" in d) return 82
        if ("mali" in d) return 84
        if ("sweeper" in d || "sweepress" in d) return 86

        if ("other active" in d || "oct-nov" in d || "verify" in d) return 92
        return 88
    }

}
