package pk.edu.nfc.staffregistry

import org.junit.Assert.assertTrue
import org.junit.Test
import pk.edu.nfc.staffregistry.data.local.HistoricalIdEntity
import pk.edu.nfc.staffregistry.data.local.StaffMasterEntity
import pk.edu.nfc.staffregistry.domain.DuplicateNameMatcher

class DuplicateNameMatcherTest {

    @Test
    fun typingAsadAliSurfacesBoth190And503() {
        val master = listOf(
            StaffMasterEntity(190, 90, "Mr. Asad Ali", "Lab Tech", "ME", "Official Master", "Yes", "Yes", "Yes", "Synced All 3", "", 0L),
            StaffMasterEntity(503, 260, "Asad Ali", "Staff", "Sports Complex", "Official Master", "Missing", "Missing", "Missing", "Missing on Machine(s)", "", 0L)
        )
        val hist = listOf(
            HistoricalIdEntity(190, "Mr. Asad Ali", "ME", "Lab Tech", "Official Active (Synced All 3)", "Asad Ali", "Asad Ali", "Asad Ali", "Asad Ali", 15, "User", ""),
            HistoricalIdEntity(503, "Asad Ali", "Sports Complex", "Staff", "Official — Missing on Machine(s)", "MISSING", "MISSING", "MISSING", "Asad Ali", 12, "User", "")
        )

        val matches = DuplicateNameMatcher.findMatches("Asad Ali", master, hist)
        val ids = matches.map { it.personalNo }.toSet()
        assertTrue(190 in ids)
        assertTrue(503 in ids)
    }

    @Test
    fun fuzzySpellingCatchesAshanVsAashan() {
        val hist = listOf(
            HistoricalIdEntity(518, "Aashan Nasir", "CS", "Staff", "Official — Missing on Machine(s)", "MISSING", "MISSING", "MISSING", "Aashan Nasir", 12, "User", "")
        )
        val matches = DuplicateNameMatcher.findMatches("Ashan Nasir", emptyList(), hist)
        assertTrue(matches.any { it.personalNo == 518 })
    }
}
