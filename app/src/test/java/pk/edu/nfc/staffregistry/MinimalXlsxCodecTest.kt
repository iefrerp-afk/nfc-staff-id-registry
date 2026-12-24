package pk.edu.nfc.staffregistry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.edu.nfc.staffregistry.data.export.CsvExporter
import pk.edu.nfc.staffregistry.data.export.MinimalXlsxCodec
import pk.edu.nfc.staffregistry.data.local.BlockedConflictEntity
import pk.edu.nfc.staffregistry.data.local.HistoricalIdEntity
import pk.edu.nfc.staffregistry.data.local.NewEnrollmentEntity
import pk.edu.nfc.staffregistry.data.local.StaffMasterEntity
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class MinimalXlsxCodecTest {

    @Test
    fun roundTripWriteAndReadStaffMasterXlsx() {
        val staff = listOf(
            StaffMasterEntity(4, 1, "Dr. Syed Amjad Ahmad", "Professor", "ME", "Official Master", "Yes", "Yes", "Yes", "Synced All 3", "", 0L),
            StaffMasterEntity(503, 2, "Asad Ali", "Staff", "Sports Complex", "Official Master", "Missing", "Missing", "Missing", "Missing on Machine(s)", "Label Asad Ali (Sports)", 0L)
        )
        val hist = listOf(
            HistoricalIdEntity(4, "Dr. Syed Amjad Ahmad", "ME", "Professor", "Official Active (Synced All 3)", "Dr. Syed Amjad Ahmad", "Dr. Syed Amjad Ahmad", "Dr. Syed Amjad Ahmad", "", 9, "User", "Keep synced")
        )
        val slots = listOf(
            NewEnrollmentEntity(525, "", "", "", "", "Pending", "Pending", "Pending", false, "", "Reserved Slot", "", 0L)
        )
        val conflicts = listOf(
            BlockedConflictEntity(11, "Overwritten Shared ID (CRITICAL)", "javed iqbal driver", 186, "Mr. Javaid Iqbal", "P&A", "Fix on AF4C", false, null)
        )

        val baos = ByteArrayOutputStream()
        MinimalXlsxCodec.writeWorkbook(baos, staff, hist, slots, conflicts)
        val bytes = baos.toByteArray()
        assertTrue(bytes.size > 500)

        val parsedRows = MinimalXlsxCodec.readStaffMasterSheetRows(ByteArrayInputStream(bytes)).getOrThrow()
        assertEquals(3, parsedRows.size) // 1 header + 2 staff rows
        assertEquals("Personal No.", parsedRows[0][1])
        assertEquals("4", parsedRows[1][1])
        assertEquals("Dr. Syed Amjad Ahmad", parsedRows[1][2])
        assertEquals("503", parsedRows[2][1])
        assertEquals("Asad Ali", parsedRows[2][2])

        val importPreview = CsvExporter.parseStaffMasterTable(parsedRows, emptyMap(), "test.xlsx").getOrThrow()
        assertEquals(2, importPreview.rowsToAdd.size)
        assertEquals(0, importPreview.rowsToUpdate.size)
    }
}
