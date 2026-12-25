package pk.edu.nfc.staffregistry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pk.edu.nfc.staffregistry.data.RegistryConstants
import pk.edu.nfc.staffregistry.data.local.BlockedConflictEntity
import pk.edu.nfc.staffregistry.data.local.HistoricalIdEntity
import pk.edu.nfc.staffregistry.data.local.NewEnrollmentEntity
import pk.edu.nfc.staffregistry.data.local.StaffMasterEntity
import pk.edu.nfc.staffregistry.domain.LookupVerdictCode
import pk.edu.nfc.staffregistry.domain.QuickLookupEngine
import pk.edu.nfc.staffregistry.domain.RegistryBusinessRules

class IdRulesEngineTest {

    private fun sampleStaff(
        id: Int,
        name: String = "Staff $id",
        empStatus: String = RegistryConstants.EMP_ACTIVE,
        adminRevoked: Boolean = false
    ) = StaffMasterEntity(
        personalNo = id,
        srNo = 1,
        staffName = name,
        designation = "Lecturer",
        department = "CS",
        rosterTier = "Official Master",
        onAf4c = "Yes",
        onCkpg = "Yes",
        onJym = "Yes",
        machineSyncStatus = RegistryConstants.SYNC_ALL_3,
        notes = "",
        updatedAt = 0L,
        employmentStatus = empStatus,
        exitDate = if (empStatus == RegistryConstants.EMP_LEFT) "2026-12-20" else "",
        adminRevoked = adminRevoked
    )

    private fun sampleSlot(id: Int, name: String = "") = NewEnrollmentEntity(
        personalNo = id,
        fullStaffName = name,
        designation = "",
        department = "CS",
        joiningDate = "2026-12-25",
        onAf4c = "Pending",
        onCkpg = "Pending",
        onJym = "Pending",
        addedToMaster = false,
        machineDisplayName = name.take(22),
        overallSyncStatus = if (name.isBlank()) RegistryConstants.ENROLL_STATUS_RESERVED else RegistryConstants.ENROLL_STATUS_PENDING,
        remarks = "",
        updatedAt = 0L
    )

    @Test
    fun leftIds179And316ReturnLockedDepartedVerdictAndSuggest525Plus() {
        val master = listOf(
            sampleStaff(179, "Mr. Abo-Ul-Aala", RegistryConstants.EMP_LEFT),
            sampleStaff(316, "Mr. Fiaz Waheed", RegistryConstants.EMP_LEFT),
            sampleStaff(146, "Mr. Zia ul Haq", RegistryConstants.EMP_ACTIVE)
        )
        val slots = (525..600).map { sampleSlot(it, "") }
        val nextId = RegistryBusinessRules.computeNextAvailableId(master, slots)
        assertEquals(525, nextId)

        val verdict179 = QuickLookupEngine.lookupById(179, master, emptyList(), slots, emptyList(), nextId)
        assertEquals(LookupVerdictCode.LOCKED_DEPARTED_DO_NOT_REUSE, verdict179.code)
        assertEquals(525, verdict179.suggestedNextId)
        assertTrue(verdict179.showEnrollNextButton)

        val verdict316 = QuickLookupEngine.lookupById(316, master, emptyList(), slots, emptyList(), nextId)
        assertEquals(LookupVerdictCode.LOCKED_DEPARTED_DO_NOT_REUSE, verdict316.code)
        assertEquals(525, verdict316.suggestedNextId)
        assertTrue(verdict316.showEnrollNextButton)

        // ID 146 must remain Active Official
        val verdict146 = QuickLookupEngine.lookupById(146, master, emptyList(), slots, emptyList(), nextId)
        assertEquals(LookupVerdictCode.ACTIVE_OFFICIAL, verdict146.code)
    }

    @Test
    fun adminRevocationWarningTriggersForIds316And18AndClearsWhenResolved() {
        val master = listOf(
            sampleStaff(270, "Mr. Waqas Irshad", RegistryConstants.EMP_ACTIVE),
            sampleStaff(316, "Mr. Fiaz Waheed", RegistryConstants.EMP_LEFT, adminRevoked = false)
        )
        val hist = listOf(
            HistoricalIdEntity(270, "Mr. Waqas Irshad", "CS", "Lab Assistant", "Official Active (Synced All 3)", "Waqas Irshad", "Waqas Irshad", "Waqas Irshad", "", 13, "AF4C, CKPG, JYM", "", "Active", ""),
            HistoricalIdEntity(316, "Mr. Fiaz Waheed", "CS", "Lecturer", "Inactive / Former — Do Not Reuse", "Fiaz Waheed", "Fiaz Waheed", "Fiaz Waheed", "", 12, "AF4C, CKPG", "", "Left / Inactive", ""),
            HistoricalIdEntity(18, "Ammar Rafiq", "Former / Unassigned", "Former / Original Owner", "OVERWRITTEN Conflict — Fix First", "ismailcs", "Ammar Rafiq", "Ammar Rafiq", "", 0, "CKPG", "Revoke Admin", "Left (Former Owner)", "")
        )
        val conflicts = listOf(
            BlockedConflictEntity(18, "Overwritten Shared ID (CRITICAL)", "ismailcs", 449, "Mr. Muhammad Ismail", "CS", "Revoke Admin", isResolved = false, resolvedAt = null, priority = RegistryConstants.PRIORITY_P2_LEFT, originalOwnerStatus = "Left (Former Owner)")
        )

        val alerts = RegistryBusinessRules.findUnrevokedDepartedAdmins(master, hist, conflicts)
        val alertIds = alerts.map { it.personalNo }.toSet()
        assertEquals(setOf(18, 316), alertIds)

        // Once 316 adminRevoked = true and conflict 18 isResolved = true, alerts clear completely
        val clearedMaster = listOf(
            sampleStaff(270, "Mr. Waqas Irshad", RegistryConstants.EMP_ACTIVE),
            sampleStaff(316, "Mr. Fiaz Waheed", RegistryConstants.EMP_LEFT, adminRevoked = true)
        )
        val resolvedConflicts = listOf(conflicts.first().copy(isResolved = true))
        val remaining = RegistryBusinessRules.findUnrevokedDepartedAdmins(clearedMaster, hist, resolvedConflicts)
        assertTrue(remaining.isEmpty())
    }

    @Test
    fun legacyIdsUpTo524AreBlockedAndMachineLabelStaysWithin22Chars() {
        assertTrue(RegistryBusinessRules.isLegacyBlockedId(1))
        assertTrue(RegistryBusinessRules.isLegacyBlockedId(524))
        assertFalse(RegistryBusinessRules.isLegacyBlockedId(525))
        val disambiguated = RegistryBusinessRules.suggestDisambiguatedMachineLabel("Asad Ali", "Sports Complex")
        assertTrue(disambiguated.length <= 22)
        assertTrue(disambiguated.contains("(SC)"))
    }
}
