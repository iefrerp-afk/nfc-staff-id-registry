package pk.edu.nfc.staffregistry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.edu.nfc.staffregistry.data.RegistryConstants
import pk.edu.nfc.staffregistry.data.export.CsvExporter
import pk.edu.nfc.staffregistry.data.export.MinimalXlsxCodec
import pk.edu.nfc.staffregistry.data.local.BlockedConflictEntity
import pk.edu.nfc.staffregistry.data.local.HistoricalIdEntity
import pk.edu.nfc.staffregistry.data.local.NewEnrollmentEntity
import pk.edu.nfc.staffregistry.data.local.StaffMasterEntity
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class MinimalXlsxCodecTest {

    @Test
    fun roundTripWriteAndReadV22SevenSheetXlsx() {
        val staff = listOf(
            StaffMasterEntity(146, 1, "Mr. Zia ul Haq", "Superintendent", "Library", "Official Master", "Yes", "Yes", "Yes", "Synced All 3", "", 0L, RegistryConstants.EMP_ACTIVE, ""),
            StaffMasterEntity(316, 2, "Mr. Fiaz Waheed", "Lecturer", "CS", "Official Master", "Yes", "Yes", "Yes", "Synced All 3", "Departed", 0L, RegistryConstants.EMP_LEFT, "2026-12-22")
        )
        val hist = listOf(
            HistoricalIdEntity(146, "Mr. Zia ul Haq", "Library", "Superintendent", "Official Active (Synced All 3)", "Zia-ul-Haq", "Zia-ul-Haq", "Zia-ul-Haq", "", 11, "User", "", "Active", ""),
            HistoricalIdEntity(316, "Mr. Fiaz Waheed", "CS", "Lecturer", "Inactive / Former — Do Not Reuse", "Fiaz Waheed", "Fiaz Waheed", "Fiaz Waheed", "", 12, "AF4C, CKPG", "", "Left / Inactive", "2026-12-22")
        )
        val slots = listOf(
            NewEnrollmentEntity(525, "", "", "", "", "Pending", "Pending", "Pending", false, "", "Reserved Slot", "", 0L)
        )
        val conflicts = listOf(
            BlockedConflictEntity(11, "Overwritten Shared ID (CRITICAL)", "javed iqbal driver", 186, "Mr. Javaid Iqbal", "P&A", "Fix on AF4C", false, null, RegistryConstants.PRIORITY_P1, "Active (Both Staff Active)")
        )

        val baos = ByteArrayOutputStream()
        MinimalXlsxCodec.writeWorkbook(baos, staff, hist, slots, conflicts)
        val bytes = baos.toByteArray()
        assertTrue(bytes.size > 1000)

        // Verify all 7 worksheet XML files exist inside the OOXML archive
        val entries = mutableSetOf<String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                entries.add(e.name)
                zis.closeEntry()
                e = zis.nextEntry
            }
        }
        for (i in 1..7) {
            assertTrue("Missing sheet$i.xml", "xl/worksheets/sheet$i.xml" in entries)
        }

        val parsedRows = MinimalXlsxCodec.readStaffMasterSheetRows(ByteArrayInputStream(bytes)).getOrThrow()
        assertEquals(3, parsedRows.size)
        val importPreview = CsvExporter.parseStaffMasterTable(parsedRows, emptyMap(), "v2.2.xlsx").getOrThrow()
        assertEquals(2, importPreview.rowsToAdd.size)
        assertEquals(RegistryConstants.EMP_ACTIVE, importPreview.rowsToAdd[0].employmentStatus)
        assertEquals(RegistryConstants.EMP_LEFT, importPreview.rowsToAdd[1].employmentStatus)
        assertEquals("2026-12-22", importPreview.rowsToAdd[1].exitDate)
    }
}
