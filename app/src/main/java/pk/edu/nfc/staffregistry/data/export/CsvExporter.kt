package pk.edu.nfc.staffregistry.data.export

import pk.edu.nfc.staffregistry.data.RegistryConstants
import pk.edu.nfc.staffregistry.data.local.BlockedConflictEntity
import pk.edu.nfc.staffregistry.data.local.HistoricalIdEntity
import pk.edu.nfc.staffregistry.data.local.NewEnrollmentEntity
import pk.edu.nfc.staffregistry.data.local.StaffMasterEntity
import pk.edu.nfc.staffregistry.domain.RegistryBusinessRules

enum class CsvExportType(val defaultFileName: String, val label: String) {
    STAFF_MASTER("Staff_Master.csv", "Staff Master (All 272 — 13 cols)"),
    FINAL_ACTIVE_STAFF("Final_Active_Staff.csv", "Final Active Staff (270 Active)"),
    LEFT_AND_INACTIVE("Left_and_Inactive_Staff.csv", "Left & Inactive Staff (119 Offboarding)"),
    ALL_451_IDS("Complete_All_451_IDs.csv", "Complete 451 Historical IDs (14 cols)"),
    NEW_ENROLLMENTS("New_Staff_Enrollment_525Plus.csv", "New Staff Enrollment (525+)"),
    CONFLICTS_AND_MISSING("Conflicts_and_Missing.csv", "Conflicts (P1–P3) & Missing IDs")
}

data class ImportedStaffRow(
    val personalNo: Int,
    val staffName: String,
    val designation: String,
    val department: String,
    val employmentStatus: String,
    val exitDate: String,
    val rosterTier: String,
    val onAf4c: String,
    val onCkpg: String,
    val onJym: String,
    val machineSyncStatus: String,
    val notes: String
)

data class StaffImportPreview(
    val sourceName: String,
    val rowsToAdd: List<ImportedStaffRow>,
    val rowsToUpdate: List<ImportedStaffRow>,
    val skippedCount: Int
)

object CsvExporter {

    private fun escape(value: String): String {
        val clean = value.replace("\"", "\"\"")
        return if (clean.contains(',') || clean.contains('"') || clean.contains('\n') || clean.contains('\r')) {
            "\"$clean\""
        } else {
            clean
        }
    }

    private fun row(vararg cols: Any?): String {
        return cols.joinToString(",") { escape(it?.toString().orEmpty()) }
    }

    fun exportStaffMaster(list: List<StaffMasterEntity>): String = buildString {
        appendLine(row("Sr. No.", "Personal No.", "Staff Name", "Designation", "Department", "Employment Status", "Exit Date", "Roster Tier", "AF4C (Main)", "CKPG", "JYM", "Machine Sync Status", "Notes"))
        list.sortedBy { it.personalNo }.forEachIndexed { idx, s ->
            appendLine(
                row(
                    idx + 1,
                    s.personalNo,
                    s.staffName,
                    s.designation,
                    s.department,
                    s.employmentStatus,
                    s.exitDate,
                    s.rosterTier,
                    s.onAf4c,
                    s.onCkpg,
                    s.onJym,
                    s.machineSyncStatus,
                    s.notes
                )
            )
        }
    }

    fun exportFinalActiveStaff(list: List<StaffMasterEntity>): String {
        return exportStaffMaster(list.filter { it.employmentStatus == RegistryConstants.EMP_ACTIVE })
    }

    fun exportLeftAndInactiveStaff(
        staffMaster: List<StaffMasterEntity>,
        historicalIds: List<HistoricalIdEntity>,
        conflicts: List<BlockedConflictEntity>
    ): String = buildString {
        appendLine(row("Group", "Personal No.", "Staff Name", "Department", "Designation", "Employment Status", "Exit Date", "Admin Role", "AF4C Wiped", "CKPG Wiped", "JYM Wiped", "Admin Revoked", "Action / Guidance"))
        val histById = historicalIds.associateBy { it.personalNo }
        val conflictById = conflicts.associateBy { it.id }

        // Group 1: Confirmed Recent Left / Terminated in Staff Master
        val recentLeft = staffMaster
            .filter { RegistryConstants.isDepartedEmploymentStatus(it.employmentStatus) }
            .sortedByDescending { it.personalNo }
        val seenIds = mutableSetOf<Int>()
        recentLeft.forEach { s ->
            seenIds.add(s.personalNo)
            val role = histById[s.personalNo]?.adminRole ?: (RegistryConstants.NOTABLE_ADMINS[s.personalNo]?.roleLabel ?: "User")
            appendLine(
                row(
                    "Confirmed Left (Recent)",
                    s.personalNo,
                    s.staffName,
                    s.department,
                    s.designation,
                    s.employmentStatus,
                    s.exitDate,
                    role,
                    if (s.biometricsWipedAf4c) "Yes" else "Pending",
                    if (s.biometricsWipedCkpg) "Yes" else "Pending",
                    if (s.biometricsWipedJym) "Yes" else "Pending",
                    if (role == "User") "N/A" else if (s.adminRevoked) "Yes" else "PENDING",
                    s.notes
                )
            )
        }

        // Group 2: Former Owner Left (ID Overwritten on AF4C)
        historicalIds
            .filter { it.employmentStatus == "Left (Former Owner)" && it.personalNo !in seenIds }
            .sortedBy { it.personalNo }
            .forEach { h ->
                seenIds.add(h.personalNo)
                val resolved = conflictById[h.personalNo]?.isResolved == true
                appendLine(
                    row(
                        "Former Owner Left (Overwritten)",
                        h.personalNo,
                        h.recommendedCleanName,
                        h.department,
                        h.designation,
                        h.employmentStatus,
                        h.exitDate,
                        h.adminRole,
                        if (resolved) "Yes" else "Pending",
                        if (resolved) "Yes" else "Pending",
                        if (resolved) "Yes" else "Pending",
                        if (h.adminRole == "User") "N/A" else if (resolved) "Yes" else "PENDING",
                        h.guidance
                    )
                )
            }

        // Group 3: Historical Left / Inactive (0 punches)
        historicalIds
            .filter { it.employmentStatus == "Left / Inactive" && it.personalNo !in seenIds }
            .sortedBy { it.personalNo }
            .forEach { h ->
                appendLine(
                    row(
                        "Historical Left / Inactive",
                        h.personalNo,
                        h.recommendedCleanName,
                        h.department,
                        h.designation,
                        h.employmentStatus,
                        h.exitDate,
                        h.adminRole,
                        "Locked",
                        "Locked",
                        "Locked",
                        "N/A",
                        h.guidance
                    )
                )
            }
    }

    fun exportHistoricalIds(list: List<HistoricalIdEntity>): String = buildString {
        appendLine(row("Personal No.", "Recommended Clean Name", "Department", "Designation", "Employment Status", "Exit Date", "Registry Status", "AF4C211960443 (Main)", "CKPG224760097", "JYM6243800108", "Oct-Nov PDF Name", "Oct-Nov Days", "Admin Role", "Enrollment / Action Guidance"))
        list.sortedBy { it.personalNo }.forEach { h ->
            appendLine(
                row(
                    h.personalNo,
                    h.recommendedCleanName,
                    h.department,
                    h.designation,
                    h.employmentStatus,
                    h.exitDate,
                    h.registryStatus,
                    h.af4cName,
                    h.ckpgName,
                    h.jymName,
                    h.octNovPdfName,
                    h.octNovDays,
                    h.adminRole,
                    h.guidance
                )
            )
        }
    }

    fun exportNewEnrollments(list: List<NewEnrollmentEntity>): String = buildString {
        appendLine(row("Assigned Personal No.", "Full Staff Name", "Designation", "Department", "Joining / Enroll Date", "Enrolled on AF4C?", "Enrolled on CKPG?", "Enrolled on JYM?", "Added to Staff_Master?", "Overall Sync Status", "Machine Display Name (<=22 chars)", "Remarks"))
        list.sortedBy { it.personalNo }.forEach { n ->
            appendLine(
                row(
                    n.personalNo,
                    n.fullStaffName,
                    n.designation,
                    n.department,
                    n.joiningDate,
                    n.onAf4c,
                    n.onCkpg,
                    n.onJym,
                    if (n.addedToMaster) "Yes" else "No",
                    n.overallSyncStatus,
                    n.machineDisplayName,
                    n.remarks
                )
            )
        }
    }

    fun exportConflictsAndMissing(
        conflicts: List<BlockedConflictEntity>,
        staffMaster: List<StaffMasterEntity>
    ): String = buildString {
        appendLine(row("PART A — BLOCKED, DUPLICATE & OVERWRITTEN IDs (PRIORITY ORDER)"))
        appendLine(row("ID", "Priority", "Category", "Original Owner Status", "Current Name on AF4C", "Correct Official ID", "Official Staff Name", "Department", "Rule / Action", "Resolved"))
        conflicts
            .sortedWith(compareBy<BlockedConflictEntity> { RegistryBusinessRules.prioritySortRank(it.priority) }.thenBy { it.id })
            .forEach { c ->
                appendLine(
                    row(
                        c.id,
                        c.priority,
                        c.category,
                        c.originalOwnerStatus,
                        c.currentNameOnAf4c,
                        c.correctOfficialId?.toString() ?: "-",
                        c.officialStaffName,
                        c.department,
                        c.ruleAction,
                        if (c.isResolved) "Yes" else "No"
                    )
                )
            }
        appendLine()
        appendLine(row("PART B — OFFICIAL / ACTIVE STAFF MISSING FROM 1 OR MORE MACHINES"))
        appendLine(row("Official ID", "Staff Name", "Department", "Designation", "On AF4C?", "On CKPG?", "On JYM?", "Machine Label Suggestion"))
        val missingRows = staffMaster
            .filter {
                it.employmentStatus == RegistryConstants.EMP_ACTIVE &&
                    (it.personalNo in RegistryConstants.ORIGINAL_MISSING_IDS || it.onAf4c != "Yes" || it.onCkpg != "Yes" || it.onJym != "Yes")
            }
            .sortedBy { it.personalNo }
        missingRows.forEach { m ->
            val label = RegistryConstants.MACHINE_LABEL_SUGGESTIONS[m.personalNo]
                ?: RegistryBusinessRules.deriveMachineDisplayName(m.staffName)
            appendLine(
                row(
                    m.personalNo,
                    m.staffName,
                    m.department,
                    m.designation,
                    if (m.onAf4c == "Yes") "Yes" else "NO",
                    if (m.onCkpg == "Yes") "Yes" else "NO",
                    if (m.onJym == "Yes") "Yes" else "NO",
                    label
                )
            )
        }
    }

    fun parseCsvRows(rawCsv: String): List<List<String>> {
        val result = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0
        val text = rawCsv.removePrefix("\uFEFF")

        while (i < text.length) {
            val ch = text[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < text.length && text[i + 1] == '"') {
                            currentField.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        currentField.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == ',' -> {
                    currentRow.add(currentField.toString().trim())
                    currentField.clear()
                }
                ch == '\r' -> Unit
                ch == '\n' -> {
                    currentRow.add(currentField.toString().trim())
                    currentField.clear()
                    if (currentRow.any { it.isNotEmpty() }) {
                        result.add(currentRow.toList())
                    }
                    currentRow.clear()
                }
                else -> currentField.append(ch)
            }
            i++
        }
        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString().trim())
            if (currentRow.any { it.isNotEmpty() }) {
                result.add(currentRow.toList())
            }
        }
        return result
    }

    fun parseStaffMasterTable(
        rows: List<List<String>>,
        existingById: Map<Int, StaffMasterEntity>,
        sourceName: String
    ): Result<StaffImportPreview> = runCatching {
        if (rows.size < 2) error("File contains no data rows.")
        val header = rows.first().map { it.lowercase().trim() }

        fun findCol(vararg candidates: String): Int {
            return header.indexOfFirst { h -> candidates.any { c -> h.contains(c) } }
        }

        val colId = findCol("personal no", "personal_no", "official id", "id")
        val colName = findCol("staff name", "full staff name", "name")
        if (colId < 0 || colName < 0) {
            error("Could not find 'Personal No.' and 'Staff Name' columns in header.")
        }
        val colDesig = findCol("designation")
        val colDept = findCol("department", "dept")
        val colEmpStatus = findCol("employment status")
        val colExitDate = findCol("exit date")
        val colTier = findCol("roster tier", "tier")
        val colAf4c = findCol("af4c")
        val colCkpg = findCol("ckpg")
        val colJym = findCol("jym")
        val colSync = findCol("sync status", "machine sync")
        val colNotes = findCol("notes", "remarks")

        fun normalizeFlag(raw: String?): String {
            val v = raw?.trim()?.lowercase().orEmpty()
            return if (v in setOf("yes", "y", "true", "1")) "Yes" else "Missing"
        }

        val toAdd = mutableListOf<ImportedStaffRow>()
        val toUpdate = mutableListOf<ImportedStaffRow>()
        var skipped = 0

        for (r in 1 until rows.size) {
            val cols = rows[r]
            val pno = cols.getOrNull(colId)?.trim()?.toDoubleOrNull()?.toInt()
            val name = cols.getOrNull(colName)?.trim().orEmpty()
            if (pno == null || pno <= 0 || name.isBlank()) {
                skipped++
                continue
            }
            val existing = existingById[pno]
            val af4c = if (colAf4c >= 0) normalizeFlag(cols.getOrNull(colAf4c)) else (existing?.onAf4c ?: "Missing")
            val ckpg = if (colCkpg >= 0) normalizeFlag(cols.getOrNull(colCkpg)) else (existing?.onCkpg ?: "Missing")
            val jym = if (colJym >= 0) normalizeFlag(cols.getOrNull(colJym)) else (existing?.onJym ?: "Missing")
            val rawSync = if (colSync >= 0) cols.getOrNull(colSync)?.trim().orEmpty() else ""
            val syncStatus = if (rawSync.isNotBlank()) {
                rawSync
            } else {
                RegistryBusinessRules.recomputeMachineSyncStatus(af4c, ckpg, jym, existing?.machineSyncStatus ?: "")
            }

            val empStatus = if (colEmpStatus >= 0) {
                cols.getOrNull(colEmpStatus)?.trim().takeIf { !it.isNullOrBlank() } ?: (existing?.employmentStatus ?: RegistryConstants.EMP_ACTIVE)
            } else {
                existing?.employmentStatus ?: RegistryConstants.EMP_ACTIVE
            }
            val exitDate = if (colExitDate >= 0) {
                cols.getOrNull(colExitDate)?.trim().orEmpty()
            } else {
                existing?.exitDate ?: ""
            }

            val parsed = ImportedStaffRow(
                personalNo = pno,
                staffName = name,
                designation = cols.getOrNull(colDesig)?.trim().takeIf { !it.isNullOrBlank() } ?: (existing?.designation ?: "Staff"),
                department = cols.getOrNull(colDept)?.trim().takeIf { !it.isNullOrBlank() } ?: (existing?.department ?: "Other / Verify"),
                employmentStatus = empStatus,
                exitDate = exitDate,
                rosterTier = cols.getOrNull(colTier)?.trim().takeIf { !it.isNullOrBlank() } ?: (existing?.rosterTier ?: "Official Master"),
                onAf4c = af4c,
                onCkpg = ckpg,
                onJym = jym,
                machineSyncStatus = syncStatus,
                notes = if (colNotes >= 0) cols.getOrNull(colNotes)?.trim().orEmpty() else (existing?.notes ?: "")
            )

            if (existing == null) {
                toAdd.add(parsed)
            } else {
                val changed = existing.staffName != parsed.staffName ||
                    existing.designation != parsed.designation ||
                    existing.department != parsed.department ||
                    existing.employmentStatus != parsed.employmentStatus ||
                    existing.exitDate != parsed.exitDate ||
                    existing.rosterTier != parsed.rosterTier ||
                    existing.onAf4c != parsed.onAf4c ||
                    existing.onCkpg != parsed.onCkpg ||
                    existing.onJym != parsed.onJym ||
                    existing.machineSyncStatus != parsed.machineSyncStatus ||
                    existing.notes != parsed.notes
                if (changed) toUpdate.add(parsed) else skipped++
            }
        }

        StaffImportPreview(
            sourceName = sourceName,
            rowsToAdd = toAdd,
            rowsToUpdate = toUpdate,
            skippedCount = skipped
        )
    }
}
