package pk.edu.nfc.staffregistry.data.export

import org.w3c.dom.Element
import pk.edu.nfc.staffregistry.data.RegistryConstants
import pk.edu.nfc.staffregistry.data.local.BlockedConflictEntity
import pk.edu.nfc.staffregistry.data.local.HistoricalIdEntity
import pk.edu.nfc.staffregistry.data.local.NewEnrollmentEntity
import pk.edu.nfc.staffregistry.data.local.StaffMasterEntity
import pk.edu.nfc.staffregistry.domain.RegistryBusinessRules
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Pure-Kotlin, zero-AWT, dex-safe OOXML (.xlsx) writer & reader.
 * Exports all 7 sheets matching Complete_Master_Staff_Enrollment_Registry_v2.2.xlsx
 * (compatible with Windows Desktop App v3.3) and reads Staff_Master sheets cleanly.
 */
object MinimalXlsxCodec {

    private data class SheetSpec(
        val name: String,
        val rows: List<List<Any?>>,
        val headerRowIndices: Set<Int> = setOf(0)
    )

    fun writeWorkbook(
        output: OutputStream,
        staffMaster: List<StaffMasterEntity>,
        historicalIds: List<HistoricalIdEntity>,
        newEnrollments: List<NewEnrollmentEntity>,
        blockedConflicts: List<BlockedConflictEntity>
    ) {
        val sortedMaster = staffMaster.sortedBy { it.personalNo }
        val activeMaster = sortedMaster.filter { it.employmentStatus == RegistryConstants.EMP_ACTIVE }
        val recentLeft = sortedMaster.filter { RegistryConstants.isDepartedEmploymentStatus(it.employmentStatus) }
        val sortedHist = historicalIds.sortedBy { it.personalNo }
        val sortedNew = newEnrollments.sortedBy { it.personalNo }
        val sortedConflicts = blockedConflicts.sortedWith(
            compareBy<BlockedConflictEntity> { RegistryBusinessRules.prioritySortRank(it.priority) }.thenBy { it.id }
        )

        val nextId = RegistryBusinessRules.computeNextAvailableId(sortedMaster, sortedNew)
        val syncedActiveCount = activeMaster.count { it.machineSyncStatus == RegistryConstants.SYNC_ALL_3 }
        val missingActiveCount = activeMaster.count { it.onAf4c != "Yes" || it.onCkpg != "Yes" || it.onJym != "Yes" }
        val filledNewCount = sortedNew.count { it.fullStaffName.isNotBlank() }

        // Sheet 1: Staff_Master (13 columns)
        val sheet1Rows = buildList<List<Any?>> {
            add(listOf("Sr. No.", "Personal No.", "Staff Name", "Designation", "Department", "Employment Status", "Exit Date", "Roster Tier", "AF4C (Main)", "CKPG", "JYM", "Machine Sync Status", "Notes"))
            sortedMaster.forEachIndexed { idx, s ->
                add(listOf(idx + 1, s.personalNo, s.staffName, s.designation, s.department, s.employmentStatus, s.exitDate, s.rosterTier, s.onAf4c, s.onCkpg, s.onJym, s.machineSyncStatus, s.notes))
            }
        }

        // Sheet 2: Final_Active_Staff (270 Active Staff — 13 columns)
        val sheet2Rows = buildList<List<Any?>> {
            add(listOf("Sr. No.", "Personal No.", "Staff Name", "Designation", "Department", "Employment Status", "Exit Date", "Roster Tier", "AF4C (Main)", "CKPG", "JYM", "Machine Sync Status", "Notes"))
            activeMaster.forEachIndexed { idx, s ->
                add(listOf(idx + 1, s.personalNo, s.staffName, s.designation, s.department, s.employmentStatus, s.exitDate, s.rosterTier, s.onAf4c, s.onCkpg, s.onJym, s.machineSyncStatus, s.notes))
            }
        }

        // Sheet 3: Left_and_Inactive_Staff (119 Offboarding / Departed records)
        val histById = sortedHist.associateBy { it.personalNo }
        val conflictById = sortedConflicts.associateBy { it.id }
        val seenLeft = mutableSetOf<Int>()
        val sheet3Rows = buildList<List<Any?>> {
            add(listOf("Offboarding Group", "Personal No.", "Staff Name", "Department", "Designation", "Employment Status", "Exit Date", "Admin Role", "AF4C Wiped", "CKPG Wiped", "JYM Wiped", "Admin Revoked", "Action / Guidance"))
            recentLeft.sortedByDescending { it.personalNo }.forEach { s ->
                seenLeft.add(s.personalNo)
                val role = histById[s.personalNo]?.adminRole ?: (RegistryConstants.NOTABLE_ADMINS[s.personalNo]?.roleLabel ?: "User")
                add(listOf("Confirmed Left (Recent)", s.personalNo, s.staffName, s.department, s.designation, s.employmentStatus, s.exitDate, role, if (s.biometricsWipedAf4c) "Yes" else "Pending", if (s.biometricsWipedCkpg) "Yes" else "Pending", if (s.biometricsWipedJym) "Yes" else "Pending", if (role == "User") "N/A" else if (s.adminRevoked) "Yes" else "PENDING", s.notes))
            }
            sortedHist.filter { it.employmentStatus == "Left (Former Owner)" && it.personalNo !in seenLeft }.forEach { h ->
                seenLeft.add(h.personalNo)
                val res = conflictById[h.personalNo]?.isResolved == true
                add(listOf("Former Owner Left (Overwritten)", h.personalNo, h.recommendedCleanName, h.department, h.designation, h.employmentStatus, h.exitDate, h.adminRole, if (res) "Yes" else "Pending", if (res) "Yes" else "Pending", if (res) "Yes" else "Pending", if (h.adminRole == "User") "N/A" else if (res) "Yes" else "PENDING", h.guidance))
            }
            sortedHist.filter { it.employmentStatus == "Left / Inactive" && it.personalNo !in seenLeft }.forEach { h ->
                add(listOf("Historical Left / Inactive", h.personalNo, h.recommendedCleanName, h.department, h.designation, h.employmentStatus, h.exitDate, h.adminRole, "Locked", "Locked", "Locked", "N/A", h.guidance))
            }
        }

        // Sheet 4: Complete_All_451_IDs (14 columns)
        val sheet4Rows = buildList<List<Any?>> {
            add(listOf("Personal No.", "Recommended Clean Name", "Department", "Designation", "Employment Status", "Exit Date", "Registry Status", "AF4C211960443 (Main)", "CKPG224760097", "JYM6243800108", "Oct-Nov PDF Name", "Oct-Nov Days", "Admin Role", "Enrollment / Action Guidance"))
            sortedHist.forEach { h ->
                add(listOf(h.personalNo, h.recommendedCleanName, h.department, h.designation, h.employmentStatus, h.exitDate, h.registryStatus, h.af4cName, h.ckpgName, h.jymName, h.octNovPdfName, h.octNovDays, h.adminRole, h.guidance))
            }
        }

        // Sheet 5: New_Staff_Enrollment_525Plus (12 columns)
        val sheet5Rows = buildList<List<Any?>> {
            add(listOf("Assigned Personal No.", "Full Staff Name", "Designation", "Department", "Joining / Enroll Date", "Enrolled on AF4C?", "Enrolled on CKPG?", "Enrolled on JYM?", "Added to Staff_Master?", "Overall Sync Status", "Machine Display Name (<=22 chars)", "Remarks"))
            sortedNew.forEach { n ->
                add(listOf(n.personalNo, n.fullStaffName, n.designation, n.department, n.joiningDate, n.onAf4c, n.onCkpg, n.onJym, if (n.addedToMaster) "Yes" else "No", n.overallSyncStatus, n.machineDisplayName, n.remarks))
            }
        }

        // Sheet 6: Do_Not_Use_and_Missing_IDs (9-col Part A + 8-col Part B)
        val missingList = activeMaster.filter {
            it.personalNo in RegistryConstants.ORIGINAL_MISSING_IDS || it.onAf4c != "Yes" || it.onCkpg != "Yes" || it.onJym != "Yes"
        }
        val partBHeaderIdx = sortedConflicts.size + 4
        val sheet6Rows = buildList<List<Any?>> {
            add(listOf("PART A — BLOCKED, DUPLICATE & OVERWRITTEN IDs (${sortedConflicts.size} IDs — PRIORITY ORDER)"))
            add(listOf("ID", "Priority", "Category", "Original Owner Status", "Current Name on AF4C", "Correct Official ID", "Official Staff Name", "Department", "Rule / Action", "Resolved"))
            sortedConflicts.forEach { c ->
                add(listOf(c.id, c.priority, c.category, c.originalOwnerStatus, c.currentNameOnAf4c, c.correctOfficialId ?: "-", c.officialStaffName, c.department, c.ruleAction, if (c.isResolved) "Yes" else "No"))
            }
            add(emptyList())
            add(listOf("PART B — OFFICIAL / ACTIVE STAFF MISSING FROM 1 OR MORE MACHINES (${missingList.size} IDs)"))
            add(listOf("Official ID", "Staff Name", "Department", "Designation", "On AF4C?", "On CKPG?", "On JYM?", "Machine Label Suggestion"))
            missingList.forEach { m ->
                val suggestion = RegistryConstants.MACHINE_LABEL_SUGGESTIONS[m.personalNo]
                    ?: RegistryBusinessRules.deriveMachineDisplayName(m.staffName)
                add(listOf(m.personalNo, m.staffName, m.department, m.designation, if (m.onAf4c == "Yes") "Yes" else "NO", if (m.onCkpg == "Yes") "Yes" else "NO", if (m.onJym == "Yes") "Yes" else "NO", suggestion))
            }
        }

        // Sheet 7: Dashboard_Summary
        val sheet7Rows = buildList<List<Any?>> {
            add(listOf("CAMPUS BIOMETRIC STAFF ENROLLMENT REGISTRY v2.2 — MASTER DASHBOARD"))
            add(listOf("Exported from NFC Staff ID Registry v2.0 (Offline Android App) | Next New Staff ID: $nextId"))
            add(emptyList())
            add(listOf("Metric", "Count", "Notes"))
            add(listOf("Active Staff (Final_Active_Staff)", activeMaster.size, "Active master roster"))
            add(listOf("Synced Across All 3 Machines (Active)", syncedActiveCount, "AF4C211960443, CKPG224760097 & JYM6243800108"))
            add(listOf("Missing on 1 or More Machines", missingActiveCount, "Requires terminal enrollment"))
            add(listOf("P1 Urgent Overwrites (Both Active)", sortedConflicts.count { it.priority.startsWith("P1") }, "IDs 11 & 155"))
            add(listOf("Recent Left / Offboarding", recentLeft.size, "IDs 179 & 316 (wipe FP/Face/PIN & revoke Admin)"))
            add(listOf("Total Left & Inactive Staff", sheet3Rows.size - 1, "Departed / Locked IDs — never reuse"))
            add(listOf("Total Unique Historical IDs", sortedHist.size, "Legacy IDs 1..524"))
            add(listOf("New Hires Enrolled (ID 525+)", filledNewCount, "Filled entries in Sheet 5"))
            add(listOf("Next Available New Staff ID", nextId, "Assign sequentially on all 3 terminals"))
            add(emptyList())
            add(listOf("Department", "Active Staff", "Synced All 3", "Needs Action"))
            val byDept = activeMaster.groupBy { it.department }
            RegistryConstants.DEPARTMENTS.forEach { dept ->
                val list = byDept[dept].orEmpty()
                val synced = list.count { it.machineSyncStatus == RegistryConstants.SYNC_ALL_3 }
                add(listOf(dept, list.size, synced, list.size - synced))
            }
            add(listOf("TOTAL ACTIVE STAFF", activeMaster.size, syncedActiveCount, activeMaster.size - syncedActiveCount))
            add(emptyList())
            add(listOf("STANDARD ENROLLMENT & OFFBOARDING SOP", "Instructions"))
            RegistryConstants.STANDARD_ENROLLMENT_AND_OFFBOARDING_SOP.forEach { (step, desc) ->
                add(listOf(step, desc))
            }
        }

        val sheets = listOf(
            SheetSpec("Staff_Master", sheet1Rows, setOf(0)),
            SheetSpec("Final_Active_Staff", sheet2Rows, setOf(0)),
            SheetSpec("Left_and_Inactive_Staff", sheet3Rows, setOf(0)),
            SheetSpec("Complete_All_451_IDs", sheet4Rows, setOf(0)),
            SheetSpec("New_Staff_Enrollment_525Plus", sheet5Rows, setOf(0)),
            SheetSpec("Do_Not_Use_and_Missing_IDs", sheet6Rows, setOf(0, 1, partBHeaderIdx, partBHeaderIdx + 1)),
            SheetSpec("Dashboard_Summary", sheet7Rows, setOf(0, 3, 14, 36))
        )

        ZipOutputStream(output).use { zos ->
            putXml(zos, "[Content_Types].xml", buildContentTypesXml(sheets.size))
            putXml(zos, "_rels/.rels", buildRootRelsXml())
            putXml(zos, "xl/workbook.xml", buildWorkbookXml(sheets))
            putXml(zos, "xl/_rels/workbook.xml.rels", buildWorkbookRelsXml(sheets.size))
            putXml(zos, "xl/styles.xml", buildStylesXml())
            sheets.forEachIndexed { idx, spec ->
                putXml(zos, "xl/worksheets/sheet${idx + 1}.xml", buildSheetXml(spec))
            }
        }
    }

    fun readStaffMasterSheetRows(input: InputStream): Result<List<List<String>>> = runCatching {
        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(input).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    entries[entry.name] = zis.readBytes()
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val sharedStrings = entries["xl/sharedStrings.xml"]?.let { parseSharedStrings(it) } ?: emptyList()
        val targetSheetPath = resolveTargetSheetPath(entries, preferredName = "Staff_Master")
            ?: entries.keys.filter { it.startsWith("xl/worksheets/sheet") && it.endsWith(".xml") }.sorted().firstOrNull()
            ?: error("No worksheet found inside .xlsx archive.")

        val sheetBytes = entries[targetSheetPath] ?: error("Worksheet XML missing: $targetSheetPath")
        parseWorksheetRows(sheetBytes, sharedStrings)
    }

    private fun putXml(zos: ZipOutputStream, path: String, content: String) {
        zos.putNextEntry(ZipEntry(path))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun xmlEscape(text: String): String {
        val sb = StringBuilder(text.length + 8)
        for (ch in text) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> if (ch.code >= 0x20 || ch == '\n' || ch == '\r' || ch == '\t') sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun colLetter(colIndex0: Int): String {
        var n = colIndex0 + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append(('A'.code + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
    }

    private fun colRefToIndex(cellRef: String): Int {
        var idx = 0
        for (ch in cellRef) {
            if (ch in 'A'..'Z') {
                idx = idx * 26 + (ch - 'A' + 1)
            } else if (ch in 'a'..'z') {
                idx = idx * 26 + (ch - 'a' + 1)
            } else {
                break
            }
        }
        return (idx - 1).coerceAtLeast(0)
    }

    private fun buildContentTypesXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        for (i in 1..sheetCount) {
            append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        }
        append("</Types>")
    }

    private fun buildRootRelsXml(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
            """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""" +
            """</Relationships>"""

    private fun buildWorkbookXml(sheets: List<SheetSpec>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("<sheets>")
        sheets.forEachIndexed { idx, spec ->
            append("""<sheet name="${xmlEscape(spec.name.take(31))}" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>""")
        }
        append("</sheets></workbook>")
    }

    private fun buildWorkbookRelsXml(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (i in 1..sheetCount) {
            append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
        }
        append("""<Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("</Relationships>")
    }

    private fun buildStylesXml(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""" +
            """<fonts count="2">""" +
            """<font><sz val="11"/><name val="Calibri"/></font>""" +
            """<font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>""" +
            """</fonts>""" +
            """<fills count="3">""" +
            """<fill><patternFill patternType="none"/></fill>""" +
            """<fill><patternFill patternType="gray125"/></fill>""" +
            """<fill><patternFill patternType="solid"><fgColor rgb="FF1B365D"/><bgColor indexed="64"/></patternFill></fill>""" +
            """</fills>""" +
            """<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>""" +
            """<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>""" +
            """<cellXfs count="2">""" +
            """<xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>""" +
            """<xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>""" +
            """</cellXfs>""" +
            """</styleSheet>"""

    private fun buildSheetXml(spec: SheetSpec): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        spec.rows.forEachIndexed { rIdx, cols ->
            val rowNum = rIdx + 1
            val styleIdx = if (rIdx in spec.headerRowIndices) 1 else 0
            append("""<row r="$rowNum">""")
            cols.forEachIndexed { cIdx, rawVal ->
                if (rawVal != null) {
                    val ref = "${colLetter(cIdx)}$rowNum"
                    when (rawVal) {
                        is Int, is Long, is Double, is Float -> {
                            append("""<c r="$ref" s="$styleIdx" t="n"><v>$rawVal</v></c>""")
                        }
                        else -> {
                            val str = rawVal.toString()
                            if (str.isNotEmpty()) {
                                append("""<c r="$ref" s="$styleIdx" t="inlineStr"><is><t>${xmlEscape(str)}</t></is></c>""")
                            }
                        }
                    }
                }
            }
            append("</row>")
        }
        append("</sheetData></worksheet>")
    }

    private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(ByteArrayInputStream(xmlBytes))
        val siNodes = doc.getElementsByTagName("si")
        val list = ArrayList<String>(siNodes.length)
        for (i in 0 until siNodes.length) {
            val el = siNodes.item(i) as? Element ?: continue
            val tNodes = el.getElementsByTagName("t")
            val sb = StringBuilder()
            for (j in 0 until tNodes.length) {
                sb.append(tNodes.item(j).textContent.orEmpty())
            }
            list.add(sb.toString())
        }
        return list
    }

    private fun resolveTargetSheetPath(entries: Map<String, ByteArray>, preferredName: String): String? {
        val wbBytes = entries["xl/workbook.xml"] ?: return null
        val relsBytes = entries["xl/_rels/workbook.xml.rels"] ?: return null

        val wbDoc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(ByteArrayInputStream(wbBytes))
        val sheetNodes = wbDoc.getElementsByTagName("sheet")
        var matchedRelId: String? = null
        var firstRelId: String? = null
        for (i in 0 until sheetNodes.length) {
            val el = sheetNodes.item(i) as? Element ?: continue
            val name = el.getAttribute("name")
            val rid = el.getAttribute("r:id").ifBlank { el.getAttributeNS("http://schemas.openxmlformats.org/officeDocument/2006/relationships", "id") }
            if (firstRelId == null && rid.isNotBlank()) firstRelId = rid
            if (name.equals(preferredName, ignoreCase = true) && rid.isNotBlank()) {
                matchedRelId = rid
                break
            }
        }
        val targetRelId = matchedRelId ?: firstRelId ?: return null

        val relsDoc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(ByteArrayInputStream(relsBytes))
        val relNodes = relsDoc.getElementsByTagName("Relationship")
        for (i in 0 until relNodes.length) {
            val el = relNodes.item(i) as? Element ?: continue
            if (el.getAttribute("Id") == targetRelId) {
                val target = el.getAttribute("Target").removePrefix("/")
                return if (target.startsWith("xl/")) target else "xl/$target"
            }
        }
        return null
    }

    private fun parseWorksheetRows(sheetBytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(ByteArrayInputStream(sheetBytes))
        val rowNodes = doc.getElementsByTagName("row")
        val rows = mutableListOf<List<String>>()
        for (r in 0 until rowNodes.length) {
            val rowEl = rowNodes.item(r) as? Element ?: continue
            val cellNodes = rowEl.getElementsByTagName("c")
            val cellsByCol = mutableMapOf<Int, String>()
            var maxCol = -1
            for (c in 0 until cellNodes.length) {
                val cellEl = cellNodes.item(c) as? Element ?: continue
                val ref = cellEl.getAttribute("r")
                val colIdx = if (ref.isNotBlank()) colRefToIndex(ref) else (maxCol + 1)
                val type = cellEl.getAttribute("t")
                val value = when (type) {
                    "s" -> {
                        val vText = cellEl.getElementsByTagName("v").item(0)?.textContent?.trim()
                        val idx = vText?.toIntOrNull()
                        if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else ""
                    }
                    "inlineStr" -> {
                        val tNodes = cellEl.getElementsByTagName("t")
                        buildString {
                            for (k in 0 until tNodes.length) append(tNodes.item(k).textContent.orEmpty())
                        }
                    }
                    else -> {
                        cellEl.getElementsByTagName("v").item(0)?.textContent?.trim().orEmpty()
                    }
                }
                cellsByCol[colIdx] = value
                if (colIdx > maxCol) maxCol = colIdx
            }
            if (maxCol >= 0) {
                val rowList = (0..maxCol).map { cellsByCol[it].orEmpty() }
                if (rowList.any { it.isNotBlank() }) {
                    rows.add(rowList)
                }
            }
        }
        return rows
    }
}
